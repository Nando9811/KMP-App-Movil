package com.mhealt.app.ui.progress

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.BadgeRepositoryImpl
import com.mhealt.app.data.repository.DailyUsageRepositoryImpl
import com.mhealt.app.domain.model.DayStats
import com.mhealt.app.domain.model.PeriodSummary
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.domain.usecase.GetUsageHistoryUseCase
import com.mhealt.app.domain.usecase.SummarizePeriodUseCase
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
 * Vista del resumen: por día o por semana.
 *
 * @since 0.9.0
 */
enum class SummaryMode { DAY, WEEK }

/**
 * Estado de Progreso > Resumen.
 *
 * @property isLoading `true` mientras se cargan los datos.
 * @property loadError `true` si no se pudieron cargar.
 * @property limitMinutes límite diario con el que se comparan los días.
 * @property mode vista elegida: día o semana.
 * @since 0.9.0
 */
data class SummaryUiState(
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    /** Días cargados, del más antiguo al más reciente (hoy al final). */
    val days: List<DayStats> = emptyList(),
    val limitMinutes: Int = GoalPreference.DEFAULT_GOAL_MINUTES,
    val mode: SummaryMode = SummaryMode.DAY,
    /** Día elegido en la vista por día: 0 = hoy, 1 = ayer. */
    val dayOffset: Int = 0,
    /** Semana elegida en la vista por semana: 0 = últimos 7 días, 1 = los 7 anteriores. */
    val weekOffset: Int = 0
) {
    /** Día elegido, o `null` si no hay datos de ese día. */
    val selectedDay: DayStats?
        get() = days.getOrNull(days.lastIndex - dayOffset)

    /**
     * Los 7 días del bloque elegido, del más antiguo al más reciente.
     *
     * Las semanas son bloques de 7 días que terminan hoy, no semanas de lunes a domingo.
     */
    val weekDays: List<DayStats>
        get() {
            val end = days.size - weekOffset * DAYS_PER_WEEK
            val start = (end - DAYS_PER_WEEK).coerceAtLeast(0)
            return if (end <= 0) emptyList() else days.subList(start, end)
        }

    /** Resumen del día o de la semana elegida. */
    val summary: PeriodSummary
        get() = SummarizePeriodUseCase.summarize(
            if (mode == SummaryMode.DAY) listOfNotNull(selectedDay) else weekDays,
            limitMinutes
        )

    /** `true` si hay datos más antiguos para retroceder. */
    val canGoBack: Boolean
        get() = when (mode) {
            SummaryMode.DAY -> dayOffset < days.lastIndex
            SummaryMode.WEEK -> (weekOffset + 1) * DAYS_PER_WEEK < days.size
        }

    /** `true` si se puede avanzar hacia hoy. */
    val canGoForward: Boolean
        get() = if (mode == SummaryMode.DAY) dayOffset > 0 else weekOffset > 0

    /** Constantes de [SummaryUiState]. */
    companion object {
        /** Días de cada bloque semanal. */
        const val DAYS_PER_WEEK = 7
    }
}

/**
 * Estado de Progreso > Resumen.
 * Carga las últimas 4 semanas una sola vez y permite moverse por días o semanas
 * sin volver a consultar la base de datos local.
 *
 * @since 0.9.0
 */
class SummaryViewModel(application: Application) : AndroidViewModel(application) {

    private val getCurrentUserUseCase = GetCurrentUserUseCase(AuthRepositoryImpl())
    private val getUsageHistoryUseCase = GetUsageHistoryUseCase(
        dailyUsageRepository = DailyUsageRepositoryImpl(),
        badgeRepository = BadgeRepositoryImpl(),
        dailyUsageSource = DeviceDailyUsageSource(application)
    )
    private val goalPreference = GoalPreference(application)

    private val _uiState = MutableStateFlow(SummaryUiState())
    /** Estado actual del resumen. */
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()

    /** Carga las últimas 4 semanas de uso, actividades y puntos, y el límite actual. */
    fun refresh() {
        val uid = getCurrentUserUseCase()?.uid ?: return

        viewModelScope.launch {
            try {
                val (days, limit) = withContext(Dispatchers.IO) {
                    // Cada día con el límite que regía ese día (0.13.0).
                    getUsageHistoryUseCase(uid).map { it.copy(limitMinutes = goalPreference.limitFor(it.date)) } to
                            goalPreference.getDailyGoalMinutes()
                }
                _uiState.update {
                    it.copy(isLoading = false, loadError = false, days = days, limitMinutes = limit)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update { it.copy(isLoading = false, loadError = true) }
            }
        }
    }

    /**
     * Cambia entre la vista por día y por semana.
     *
     * @param mode vista elegida.
     */
    fun selectMode(mode: SummaryMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    /** Flecha izquierda: un día o una semana hacia atrás. */
    fun previous() {
        _uiState.update { state ->
            if (!state.canGoBack) state
            else if (state.mode == SummaryMode.DAY) state.copy(dayOffset = state.dayOffset + 1)
            else state.copy(weekOffset = state.weekOffset + 1)
        }
    }

    /** Flecha derecha: un día o una semana hacia hoy. */
    fun next() {
        _uiState.update { state ->
            if (!state.canGoForward) state
            else if (state.mode == SummaryMode.DAY) state.copy(dayOffset = state.dayOffset - 1)
            else state.copy(weekOffset = state.weekOffset - 1)
        }
    }
}