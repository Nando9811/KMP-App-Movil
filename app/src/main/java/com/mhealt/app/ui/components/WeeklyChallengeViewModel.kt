package com.mhealt.app.ui.components

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.BadgeRepositoryImpl
import com.mhealt.app.data.repository.UserProfileRepositoryImpl
import com.mhealt.app.data.repository.WeeklyChallengeRepositoryImpl
import com.mhealt.app.domain.model.WeekProgress
import com.mhealt.app.domain.model.WeeklyChallengeResult
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.domain.usecase.WeeklyChallengeUseCase
import com.mhealt.app.data.device.DeviceDailyUsageSource
import com.mhealt.app.data.local.preferences.GoalPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * Estado de la tarjeta del reto semanal.
 *
 * @property currentWeek avance de la semana en curso, o `null` mientras carga.
 * @property currentLimitMinutes límite diario actual, en minutos.
 * @since 0.11.0
 */
data class WeeklyChallengeUiState(
    val currentWeek: WeekProgress? = null,
    val currentLimitMinutes: Int = GoalPreference.DEFAULT_GOAL_MINUTES,
    /** Propuesta de nuevo límite que espera respuesta, o `null`. */
    val pendingProposal: WeeklyChallengeResult? = null,
    /** `true` si eligió *Más tarde*: no se vuelve a preguntar mientras la app siga abierta. */
    val proposalPostponed: Boolean = false,
    /** `true` mientras se guarda la respuesta a la propuesta. */
    val savingDecision: Boolean = false,
    /** Mensaje corto para mostrar una vez (snackbar), o `null`. */
    val message: String? = null
) {
    /** `true` si hay que mostrar la propuesta de nuevo límite. */
    val showProposal: Boolean
        get() = pendingProposal != null && !proposalPostponed
}

/**
 * Estado de la tarjeta del reto semanal en Inicio.
 * Evalúa la semana anterior al abrir Inicio y, si se superó el reto,
 * pregunta si se baja el límite diario un 5 %.
 *
 * @since 0.11.0
 */
class WeeklyChallengeViewModel(application: Application) : AndroidViewModel(application) {

    private val getCurrentUserUseCase = GetCurrentUserUseCase(AuthRepositoryImpl())
    private val challengeRepository = WeeklyChallengeRepositoryImpl()
    private val weeklyChallengeUseCase = WeeklyChallengeUseCase(
        challengeRepository = challengeRepository,
        badgeRepository = BadgeRepositoryImpl(),
        userProfileRepository = UserProfileRepositoryImpl(),
        dailyUsageSource = DeviceDailyUsageSource(application)
    )
    private val goalPreference = GoalPreference(application)

    private val _uiState = MutableStateFlow(WeeklyChallengeUiState())
    /** Estado actual de la tarjeta del reto. */
    val uiState: StateFlow<WeeklyChallengeUiState> = _uiState.asStateFlow()

    /**
     * Calcula la semana en curso y evalúa la semana anterior.
     *
     * Si la semana anterior no se superó, deja un mensaje de ánimo. Sin conexión no hace nada; se reintenta al volver a Inicio.
     */
    fun refresh() {
        val uid = getCurrentUserUseCase()?.uid ?: return
        viewModelScope.launch {
            try {
                // La propuesta parte del límite que regirá mañana (puede haber un cambio pendiente).
                val limit = withContext(Dispatchers.IO) {
                    goalPreference.limitFor(LocalDate.now().plusDays(1))
                }
                val state = withContext(Dispatchers.IO) {
                    weeklyChallengeUseCase(uid, limit, goalPreference::limitFor)
                }
                val evaluated = state.justEvaluated

                _uiState.update {
                    it.copy(
                        currentWeek = state.currentWeek,
                        currentLimitMinutes = limit,
                        pendingProposal = state.pendingProposal,
                        // Si no superó la semana pasada, se avisa con un mensaje corto.
                        message = if (evaluated != null && !evaluated.passed) {
                            "La semana pasada cumpliste tu límite ${evaluated.daysMet} de " +
                                    "${evaluated.requiredDays} días. ¡Esta semana vamos de nuevo! 💪"
                        } else {
                            it.message
                        }
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                // Sin conexión: se vuelve a intentar la próxima vez que se abra Inicio.
            }
        }
    }

    /**
     * *Aceptar*: pide el límite propuesto como límite diario y registra la decisión en la base de datos local.
     *
     * El límite nuevo empieza a regir mañana (desde la 0.13.0). Desde la 0.13.0 primero se guarda la decisión en la base de datos local y solo si se guardó se pide el cambio en el celular; si falla, no cambia nada y la propuesta sigue pendiente.
     */
    fun acceptProposal() {
        val proposal = _uiState.value.pendingProposal ?: return
        val newLimit = proposal.proposedLimitMinutes ?: return
        saveDecision(proposal, accepted = true, chosenMinutes = newLimit) {
            goalPreference.scheduleDailyGoalMinutes(newLimit)
        }
    }

    /** *Mantener mi límite*: registra que no aceptó la propuesta. */
    fun keepLimit() {
        val proposal = _uiState.value.pendingProposal ?: return
        saveDecision(proposal, accepted = false, chosenMinutes = _uiState.value.currentLimitMinutes)
    }

    /** *Más tarde*: oculta la propuesta hasta que se vuelva a abrir la app. */
    fun postponeProposal() {
        _uiState.update { it.copy(proposalPostponed = true) }
    }

    private fun saveDecision(
        proposal: WeeklyChallengeResult,
        accepted: Boolean,
        chosenMinutes: Int,
        onSaved: () -> Unit = {}
    ) {
        val uid = getCurrentUserUseCase()?.uid ?: return
        // Evita guardar dos veces si se toca el botón de nuevo.
        if (_uiState.value.savingDecision) return
        _uiState.update { it.copy(savingDecision = true) }

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    challengeRepository.saveDecision(uid, proposal.weekId, accepted, chosenMinutes)
                }
                onSaved()
                _uiState.update {
                    it.copy(
                        savingDecision = false,
                        pendingProposal = null,
                        currentLimitMinutes = chosenMinutes,
                        message = if (accepted) "¡Listo! Desde mañana tu límite será ${formatMinutes(chosenMinutes)}. Hoy sigue el actual."
                        else "Mantienes tu límite. ¡Sigue así!"
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        savingDecision = false,
                        message = "No se pudo guardar tu decisión. Inténtalo de nuevo."
                    )
                }
            }
        }
    }

    /**
     * La pantalla avisa que ya mostró [WeeklyChallengeUiState.message]; se borra para no repetirlo.
     */
    fun messageShown() {
        _uiState.update { it.copy(message = null) }
    }

    private fun formatMinutes(minutes: Int): String {
        val hours = minutes / 60
        val rest = minutes % 60
        return when {
            hours == 0 -> "$rest min"
            rest == 0 -> "$hours h"
            else -> "$hours h $rest min"
        }
    }
}