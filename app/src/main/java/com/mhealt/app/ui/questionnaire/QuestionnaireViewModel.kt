package com.mhealt.app.ui.questionnaire

import com.mhealt.app.data.local.preferences.ProfileSetupPreference
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.BadgeRepositoryImpl
import com.mhealt.app.data.repository.LimitSuggestionRepositoryImpl
import com.mhealt.app.data.repository.QuestionnaireRepositoryImpl
import com.mhealt.app.domain.model.nmpq.Demographics
import com.mhealt.app.domain.model.nmpq.LimitSuggestion
import com.mhealt.app.domain.model.nmpq.NmpqCatalog
import com.mhealt.app.domain.model.nmpq.NmpqDimension
import com.mhealt.app.domain.model.nmpq.NmpqScore
import com.mhealt.app.domain.model.nmpq.QuestionnaireType
import com.mhealt.app.domain.model.nmpq.SubmitQuestionnaireResult
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.domain.usecase.SubmitQuestionnaireUseCase
import com.mhealt.app.domain.usecase.SuggestDailyLimitUseCase
import com.mhealt.app.data.device.DeviceDailyUsageSource
import com.mhealt.app.data.local.preferences.GoalPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * Estado del cuestionario NMP-Q.
 *
 * @property isCheckingStatus `true` mientras se revisa si falta algún cuestionario.
 * @property showFinalPrompt `true` si hay que avisar que el cuestionario final ya está disponible.
 * @property answers respuestas de los 20 ítems; `null` en los que faltan.
 * @property ageText edad escrita, solo dígitos (máximo 2).
 * @property sex opción de sexo elegida, o `null`.
 * @property program programa académico escrito; opcional.
 * @property isSubmitting `true` mientras se guarda.
 * @property isDone `true` cuando ya se guardó y se muestra el agradecimiento.
 * @property errorMessage mensaje de error para mostrar, o `null`.
 * @property currentLimitMinutes límite diario actual, para compararlo con la sugerencia.
 * @property savingSuggestion `true` mientras se guarda la decisión sobre la sugerencia.
 * @since 0.10.0
 */
data class QuestionnaireUiState(
    val isCheckingStatus: Boolean = true,
    /** Cuestionario que se está respondiendo; `null` si se muestra la app. */
    val activeType: QuestionnaireType? = null,
    val showFinalPrompt: Boolean = false,
    /**
     * Paso actual: 0 = presentación (y datos generales en el inicial); 1 a 4 = bloques del NMP-Q.
     */
    val step: Int = 0,
    val answers: List<Int?> = List(NmpqCatalog.totalQuestions) { null },
    val ageText: String = "",
    val sex: String? = null,
    val program: String = "",
    /** `true` si la edad y el programa ya vienen de los datos iniciales (0.13.0) y no se vuelven a preguntar. */
    val demographicsFromSetup: Boolean = false,
    /** `true` si el sexo ya viene de Mis datos y no se vuelve a preguntar. */
    val sexFromSetup: Boolean = false,
    val isSubmitting: Boolean = false,
    val isDone: Boolean = false,
    val errorMessage: String? = null,
    /** Límite sugerido; solo después del inicial y si hay datos de uso. */
    val suggestion: LimitSuggestion? = null,
    val currentLimitMinutes: Int = GoalPreference.DEFAULT_GOAL_MINUTES,
    val savingSuggestion: Boolean = false
) {
    /** Cantidad de pasos: presentación más un paso por bloque. */
    val totalSteps: Int
        get() = 1 + NmpqDimension.entries.size

    /** Bloque del paso actual, o `null` en la presentación. */
    val currentDimension: NmpqDimension?
        get() = if (step == 0) null else NmpqDimension.entries[step - 1]

    /** `true` en el último bloque; al continuar se envía. */
    val isLastStep: Boolean
        get() = step == totalSteps - 1

    /** Cantidad de ítems ya respondidos. */
    val answeredCount: Int
        get() = answers.count { it != null }

    private val demographicsValid: Boolean
        get() = ageText.toIntOrNull()?.let { it in Demographics.MIN_AGE..Demographics.MAX_AGE } == true &&
                sex != null

    /**
     * `true` si el paso actual está completo: datos generales válidos en la presentación del inicial, o todos los ítems del bloque respondidos.
     */
    val canContinue: Boolean
        get() {
            val dimension = currentDimension
                ?: return activeType != QuestionnaireType.INITIAL || demographicsValid
            return NmpqCatalog.questionsOf(dimension).all { answers[it.number - 1] != null }
        }
}

/**
 * Estado del cuestionario NMP-Q.
 * - Al entrar revisa si falta el inicial (obligatorio) o si ya se habilitó el final (día 14).
 * - Lleva las respuestas por pasos: presentación (y datos generales en el inicial)
 *   y luego un paso por cada bloque del NMP-Q.
 * - Al terminar el inicial sugiere un límite diario según el uso real y el nivel
 *   orientativo (el nivel nunca se muestra).
 *
 * @since 0.10.0
 */
class QuestionnaireViewModel(application: Application) : AndroidViewModel(application) {

    private val getCurrentUserUseCase = GetCurrentUserUseCase(AuthRepositoryImpl())
    // Con contexto: sin internet guarda las respuestas en el celular (0.13.0).
    private val questionnaireRepository = QuestionnaireRepositoryImpl(application)
    private val submitQuestionnaireUseCase = SubmitQuestionnaireUseCase(
        questionnaireRepository = questionnaireRepository,
        badgeRepository = BadgeRepositoryImpl()
    )
    private val suggestDailyLimitUseCase = SuggestDailyLimitUseCase(DeviceDailyUsageSource(application))
    private val limitSuggestionRepository = LimitSuggestionRepositoryImpl()
    private val goalPreference = GoalPreference(application)

    private val _uiState = MutableStateFlow(QuestionnaireUiState())
    /** Estado actual del cuestionario. */
    val uiState: StateFlow<QuestionnaireUiState> = _uiState.asStateFlow()

    init {
        checkStatus()
    }

    // Decide si hay que mostrar el inicial o avisar del final.
    private fun checkStatus() {
        val uid = getCurrentUserUseCase()?.uid
        if (uid == null) {
            _uiState.update { it.copy(isCheckingStatus = false) }
            return
        }

        viewModelScope.launch {
            try {
                val status = withContext(Dispatchers.IO) { questionnaireRepository.getStatus(uid) }
                // La edad y el programa ya se pidieron en los datos iniciales.
                val setup = ProfileSetupPreference.get(getApplication(), uid)
                _uiState.update {
                    it.copy(
                        ageText = setup?.age?.toString() ?: it.ageText,
                        program = setup?.program ?: it.program,
                        sex = setup?.sex?.takeIf { s -> s in Demographics.SEX_OPTIONS } ?: it.sex,
                        demographicsFromSetup = setup != null,
                        sexFromSetup = setup?.sex in Demographics.SEX_OPTIONS,
                        isCheckingStatus = false,
                        activeType = if (!status.initialCompleted) QuestionnaireType.INITIAL else null,
                        showFinalPrompt = status.initialCompleted && status.isFinalAvailable()
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                // Sin conexión y sin nada guardado en el celular: no se deja pasar
                // sin el inicial (0.13.0). Si se responde ahora, se sube al haber
                // internet; si ya estaba en la base de datos local, esa copia se descarta.
                val setup = ProfileSetupPreference.get(getApplication(), uid)
                _uiState.update {
                    it.copy(
                        ageText = setup?.age?.toString() ?: it.ageText,
                        program = setup?.program ?: it.program,
                        sex = setup?.sex?.takeIf { s -> s in Demographics.SEX_OPTIONS } ?: it.sex,
                        demographicsFromSetup = setup != null,
                        sexFromSetup = setup?.sex in Demographics.SEX_OPTIONS,
                        isCheckingStatus = false,
                        activeType = QuestionnaireType.INITIAL
                    )
                }
            }
        }
    }

    /** Empieza el cuestionario final desde el aviso o desde Perfil. */
    fun startFinal() {
        _uiState.update {
            QuestionnaireUiState(isCheckingStatus = false, activeType = QuestionnaireType.FINAL)
        }
    }

    /**
     * Oculta el aviso del cuestionario final; se vuelve a mostrar la próxima vez que se abra la app.
     */
    fun postponeFinal() {
        _uiState.update { it.copy(showFinalPrompt = false) }
    }

    /**
     * Guarda la respuesta de un ítem.
     *
     * @param questionNumber número del ítem, de 1 a 20.
     * @param value respuesta de 1 a 7.
     */
    fun setAnswer(questionNumber: Int, value: Int) {
        _uiState.update { state ->
            state.copy(
                answers = state.answers.toMutableList().apply { this[questionNumber - 1] = value },
                errorMessage = null
            )
        }
    }

    /**
     * Actualiza la edad; solo conserva dígitos, máximo 2.
     *
     * @param text texto escrito por el usuario.
     */
    fun setAge(text: String) {
        _uiState.update { it.copy(ageText = text.filter(Char::isDigit).take(2), errorMessage = null) }
    }

    /**
     * Actualiza la opción de sexo.
     *
     * @param sex una de [com.mhealt.app.domain.model.nmpq.Demographics.SEX_OPTIONS].
     */
    fun setSex(sex: String) {
        _uiState.update { it.copy(sex = sex, errorMessage = null) }
    }

    /**
     * Actualiza el programa académico, recortado a 60 caracteres.
     *
     * @param text texto escrito por el usuario.
     */
    fun setProgram(text: String) {
        _uiState.update { it.copy(program = text.take(PROGRAM_MAX_LENGTH)) }
    }

    /**
     * Avanza al siguiente paso; en el último, envía el cuestionario. No hace nada si el paso no está completo.
     */
    fun next() {
        val state = _uiState.value
        if (!state.canContinue) return
        if (state.isLastStep) submit() else _uiState.update { it.copy(step = it.step + 1) }
    }

    /** Vuelve al paso anterior. */
    fun back() {
        _uiState.update { if (it.step > 0) it.copy(step = it.step - 1, errorMessage = null) else it }
    }

    private fun submit() {
        val uid = getCurrentUserUseCase()?.uid ?: return
        val state = _uiState.value
        val type = state.activeType ?: return
        if (state.isSubmitting) return

        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

        val answers = state.answers.map { it ?: 0 }
        val demographics = if (type == QuestionnaireType.INITIAL) {
            Demographics(
                age = state.ageText.toIntOrNull() ?: 0,
                sex = state.sex.orEmpty(),
                program = state.program
            )
        } else {
            null
        }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                submitQuestionnaireUseCase(
                    uid = uid,
                    type = type,
                    answers = answers,
                    demographics = demographics
                )
            }

            // Tras guardar el inicial, se calcula la sugerencia de límite.
            val suggestion = if (result == SubmitQuestionnaireResult.Saved && type == QuestionnaireType.INITIAL) {
                calculateSuggestion(answers)
            } else {
                null
            }

            _uiState.update {
                when (result) {
                    // Si ya existía (por ejemplo, desde otro celular), también se da por terminado.
                    SubmitQuestionnaireResult.Saved,
                    SubmitQuestionnaireResult.AlreadyDone -> it.copy(
                        isSubmitting = false,
                        isDone = true,
                        suggestion = suggestion,
                        currentLimitMinutes = goalPreference.getDailyGoalMinutes()
                    )

                    is SubmitQuestionnaireResult.Invalid -> it.copy(
                        isSubmitting = false,
                        errorMessage = result.reason
                    )

                    SubmitQuestionnaireResult.Error -> it.copy(
                        isSubmitting = false,
                        errorMessage = "No se pudo guardar. Inténtalo de nuevo; tus respuestas siguen aquí."
                    )
                }
            }
        }
    }

    // La sugerencia nunca debe impedir terminar el cuestionario.
    private suspend fun calculateSuggestion(answers: List<Int>): LimitSuggestion? = try {
        val level = NmpqScore.from(answers).level
        withContext(Dispatchers.IO) { suggestDailyLimitUseCase(level) }
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        null
    }

    /**
     * *Usar sugerencia*: pide el límite sugerido como límite diario (rige desde mañana), registra la decisión y vuelve a la app.
     */
    fun acceptSuggestion() {
        val suggestion = _uiState.value.suggestion ?: return finish()
        goalPreference.scheduleDailyGoalMinutes(suggestion.suggestedMinutes)
        saveDecision(suggestion, suggestion.suggestedMinutes, accepted = true)
    }

    /**
     * *Mantener mi límite actual*: registra la decisión sin cambiar el límite y vuelve a la app.
     */
    fun keepCurrentLimit() {
        val suggestion = _uiState.value.suggestion ?: return finish()
        saveDecision(suggestion, goalPreference.getDailyGoalMinutes(), accepted = false)
    }

    // Guarda en la base de datos local qué decidió el usuario y vuelve a la app.
    private fun saveDecision(suggestion: LimitSuggestion, chosenMinutes: Int, accepted: Boolean) {
        val uid = getCurrentUserUseCase()?.uid ?: return finish()
        _uiState.update { it.copy(savingSuggestion = true) }

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    limitSuggestionRepository.save(uid, suggestion, chosenMinutes, accepted)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                // El límite ya quedó en el celular; el registro en la base de datos local no debe bloquear.
            }
            finish()
        }
    }

    /** Cierra el cuestionario y vuelve a la app. */
    fun finish() {
        _uiState.update { QuestionnaireUiState(isCheckingStatus = false) }
    }

    private companion object {
        const val PROGRAM_MAX_LENGTH = 60
    }
}