package com.mhealt.app.ui.setup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mhealt.app.data.local.preferences.GoalPreference
import com.mhealt.app.data.local.preferences.ProfileSetupPreference
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.UserProfileRepositoryImpl
import com.mhealt.app.domain.model.ProfileSetup
import com.mhealt.app.domain.model.nmpq.Demographics
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.notifications.DailyGoalWorkScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estado de la pantalla de datos iniciales.
 *
 * @property isChecking `true` mientras se revisa si la cuenta ya llenó sus datos.
 * @property needsSetup `true` si hay que mostrar la pantalla antes de la app.
 * @property isEditing `true` si se abrió desde Perfil para cambiar los datos
 *   (no se muestra el límite: ese se cambia en Objetivos).
 * @property name nombre escrito.
 * @property ageText edad escrita, solo dígitos (máximo 2).
 * @property program programa escrito.
 * @property goalMinutes límite diario elegido, en minutos.
 * @property sex opción de sexo elegida, o `null`.
 * @property isSaving `true` mientras se guarda.
 * @property saved `true` cuando ya se guardó (en modo edición, para volver a Perfil).
 * @property errorMessage mensaje de error para mostrar, o `null`.
 * @since 0.13.0
 */
data class ProfileSetupUiState(
    val isChecking: Boolean = true,
    val needsSetup: Boolean = false,
    val isEditing: Boolean = false,
    val name: String = "",
    val ageText: String = "",
    val program: String = "",
    val goalMinutes: Int = GoalPreference.DEFAULT_GOAL_MINUTES,
    val sex: String? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val errorMessage: String? = null
) {
    /** `true` si los datos escritos son válidos. */
    val isValid: Boolean
        get() = ProfileSetup.validate(name, ageText.toIntOrNull(), program, sex) == null
}

/**
 * Lógica de la pantalla de datos iniciales.
 *
 * - Al iniciar sesión revisa si la cuenta ya llenó sus datos: primero en
 *   el celular y, si no están, en la base de datos local (por si los llenó en otro
 *   celular). Si no los encuentra, pide llenarlos antes de entrar a la app.
 * - Al guardar sube nombre, edad, sexo y programa a la base de datos local y deja en el
 *   celular el límite diario (rige desde hoy, por ser el primero).
 * - Desde Perfil permite cambiar nombre, edad, sexo y programa. El sonido
 *   de los avisos se elige en Perfil → Ajustes de la app.
 *
 * @since 0.13.0
 */
class ProfileSetupViewModel(application: Application) : AndroidViewModel(application) {

    private val getCurrentUserUseCase = GetCurrentUserUseCase(AuthRepositoryImpl())
    private val userProfileRepository = UserProfileRepositoryImpl()
    private val goalPreference = GoalPreference(application)

    private val _uiState = MutableStateFlow(ProfileSetupUiState())
    /** Estado actual de la pantalla. */
    val uiState: StateFlow<ProfileSetupUiState> = _uiState.asStateFlow()

    /**
     * Revisa si la cuenta ya llenó sus datos iniciales. Se llama al entrar
     * a la app con la sesión iniciada.
     */
    fun checkStatus() {
        val user = getCurrentUserUseCase() ?: return _uiState.update { it.copy(isChecking = false) }
        val context = getApplication<Application>()
        if (ProfileSetupPreference.isDone(context, user.uid)) {
            _uiState.update { it.copy(isChecking = false, needsSetup = false) }
            return
        }

        viewModelScope.launch {
            val remote = try {
                withContext(Dispatchers.IO) { userProfileRepository.getSetup(user.uid) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                null // Sin conexión: se pide llenar los datos; guardar sí necesita conexión.
            }

            if (remote != null) {
                ProfileSetupPreference.save(context, user.uid, remote)
                _uiState.update { it.copy(isChecking = false, needsSetup = false) }
            } else {
                _uiState.update {
                    it.copy(
                        isChecking = false,
                        needsSetup = true,
                        // Se propone el primer nombre de la cuenta de Google.
                        // ("ANA" o "ana" -> "Ana").
                        name = user.name?.trim()?.substringBefore(' ').orEmpty()
                            .lowercase().replaceFirstChar { c -> c.titlecase() }
                            .take(ProfileSetup.NAME_MAX_LENGTH),
                        goalMinutes = goalPreference.getDailyGoalMinutes()
                    )
                }
            }
        }
    }

    /** Carga los datos actuales para cambiarlos desde Perfil. */
    fun loadForEditing() {
        val uid = getCurrentUserUseCase()?.uid ?: return
        val context = getApplication<Application>()
        val local = ProfileSetupPreference.get(context, uid)
        _uiState.update {
            ProfileSetupUiState(
                isChecking = false,
                needsSetup = true,
                isEditing = true,
                name = local?.preferredName.orEmpty(),
                ageText = local?.age?.takeIf { age -> age > 0 }?.toString().orEmpty(),
                program = local?.program.orEmpty(),
                sex = local?.sex?.takeIf { it in Demographics.SEX_OPTIONS }
            )
        }
    }

    /** Actualiza el nombre; solo letras y espacios. */
    fun setName(text: String) {
        _uiState.update {
            it.copy(
                name = text.filter { c -> c.isLetter() || c == ' ' }.take(ProfileSetup.NAME_MAX_LENGTH),
                errorMessage = null
            )
        }
    }

    /** Actualiza la edad; solo dígitos, máximo 2. */
    fun setAge(text: String) {
        _uiState.update { it.copy(ageText = text.filter(Char::isDigit).take(2), errorMessage = null) }
    }

    /** Actualiza el programa académico. */
    fun setProgram(text: String) {
        _uiState.update { it.copy(program = text.take(ProfileSetup.PROGRAM_MAX_LENGTH), errorMessage = null) }
    }

    /**
     * Cambia el límite diario elegido en pasos de 30 minutos, entre 30
     * minutos y 24 horas.
     *
     * @param deltaMinutes minutos que se suman (o restan, si es negativo).
     */
    fun changeGoal(deltaMinutes: Int) {
        _uiState.update {
            it.copy(goalMinutes = (it.goalMinutes + deltaMinutes).coerceIn(30, GoalPreference.MAX_GOAL_MINUTES))
        }
    }

    /**
     * Elige la opción de sexo.
     *
     * @param sex una de [Demographics.SEX_OPTIONS].
     */
    fun setSex(sex: String) {
        _uiState.update { it.copy(sex = sex, errorMessage = null) }
    }

    /** Guarda los datos. No hace nada si no son válidos. */
    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        val uid = getCurrentUserUseCase()?.uid ?: return
        val error = ProfileSetup.validate(state.name, state.ageText.toIntOrNull(), state.program, state.sex)
        if (error != null) {
            _uiState.update { it.copy(errorMessage = error) }
            return
        }
        val setup = ProfileSetup(
            preferredName = state.name.trim().replace(Regex("\\s+"), " "),
            age = state.ageText.toInt(),
            program = state.program.trim(),
            sex = state.sex
        )
        val context = getApplication<Application>()
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { userProfileRepository.saveSetup(uid, setup) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = "No se pudo guardar. Inténtalo de nuevo.")
                }
                return@launch
            }

            ProfileSetupPreference.save(context, uid, setup)
            if (!state.isEditing) {
                // El primer límite rige desde hoy; los cambios posteriores, desde el día siguiente.
                goalPreference.setInitialDailyGoalMinutes(state.goalMinutes)
                DailyGoalWorkScheduler.checkNow(context)
            }
            _uiState.update { it.copy(isSaving = false, needsSetup = false, saved = true) }
        }
    }
}
