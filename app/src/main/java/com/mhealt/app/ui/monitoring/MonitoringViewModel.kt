package com.mhealt.app.ui.monitoring

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mhealt.app.monitoring.service.AppUsageData
import com.mhealt.app.monitoring.service.AppUsageService
import com.mhealt.app.monitoring.service.DailyScreenFrequencyData
import com.mhealt.app.monitoring.service.DailyUsageData
import com.mhealt.app.monitoring.service.ScreenFrequencyService
import com.mhealt.app.monitoring.service.UsageStatsService
import com.mhealt.app.monitoring.usage.UsagePermissionManager
import com.mhealt.app.data.local.preferences.GoalPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Calendar
import kotlin.coroutines.cancellation.CancellationException

/**
 * Resumen de un día para el gráfico de la semana.
 *
 * @property dayOffset día: 0 = hoy, 1 = ayer; negativo para los días que aún no llegan.
 * @property usageMillis tiempo de uso, en milisegundos.
 * @property activations encendidos de pantalla.
 * @property hasUsageRecords `true` si Android tiene registros de uso de ese día.
 * @property hasActivationRecords `true` si hubo al menos un encendido registrado.
 * @property limitMinutes límite que regía ese día (0.13.0).
 * @since 0.7.0
 */
data class DaySummary(
    val dayOffset: Int,
    val usageMillis: Long,
    val activations: Int,
    val hasUsageRecords: Boolean,
    val hasActivationRecords: Boolean,
    val limitMinutes: Int = GoalPreference.DEFAULT_GOAL_MINUTES
) {
    /** `true` si el día todavía no llega (resto de la semana actual). */
    val isFuture: Boolean
        get() = dayOffset < 0
}

/**
 * Estado de la pantalla de Monitoreo para el día seleccionado.
 *
 * @property isLoading `true` mientras se consulta el día.
 * @property hasPermission `false` si falta el acceso a datos de uso.
 * @property errorMessage mensaje si Android rechazó la consulta, o `null`.
 * @property dayOffset día seleccionado: 0 = hoy, 1 = ayer.
 * @property dailyLimitMinutes límite que regía el día seleccionado, en minutos.
 * @property usage tiempo de uso del día, o `null` si no se pudo consultar.
 * @property frequency encendidos de pantalla del día, o `null` si no se pudo consultar.
 * @property apps uso por app y por franja del día, o `null` si no se pudo consultar.
 * @property weekDays la semana (lunes a domingo) del día seleccionado. Desde la 0.13.0 no se mueve al tocar otro día de la misma semana.
 * @since 0.7.0
 */
data class MonitoringUiState(
    val isLoading: Boolean = true,
    val hasPermission: Boolean = true,
    val errorMessage: String? = null,
    val dayOffset: Int = 0,
    val dailyLimitMinutes: Int = GoalPreference.DEFAULT_GOAL_MINUTES,
    val usage: DailyUsageData? = null,
    val frequency: DailyScreenFrequencyData? = null,
    val apps: AppUsageData? = null,
    val weekDays: List<DaySummary> = emptyList()
)

/**
 * Coordina el módulo de monitoreo.
 * Mantiene el día seleccionado y, para ese día, consulta el tiempo de uso,
 * las activaciones de pantalla y las aplicaciones por franja horaria.
 * También arma la semana (lunes a domingo) del día seleccionado para los
 * gráficos. Las consultas a Android se hacen fuera del hilo principal y los
 * días terminados se guardan en memoria, así cambiar de día es rápido y no
 * gasta batería.
 *
 * @since 0.7.0
 */
class MonitoringViewModel(application: Application) : AndroidViewModel(application) {

    private val usageStatsService = UsageStatsService()
    private val screenFrequencyService = ScreenFrequencyService()
    private val appUsageService = AppUsageService()
    private val goalPreference = GoalPreference(application)

    private val _uiState = MutableStateFlow(MonitoringUiState())
    /** Estado actual de Monitoreo. */
    val uiState: StateFlow<MonitoringUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    /**
     * Vuelve a consultar el día seleccionado (al abrir la pantalla, al volver de los ajustes o al tocar *Actualizar*).
     */
    fun refresh() {
        load(_uiState.value.dayOffset)
    }

    /** Muestra el día anterior, hasta [MAX_DAY_OFFSET] días atrás. */
    fun previousDay() {
        val offset = _uiState.value.dayOffset
        if (offset < MAX_DAY_OFFSET) load(offset + 1)
    }

    /** Muestra el día siguiente, sin pasar de hoy. */
    fun nextDay() {
        val offset = _uiState.value.dayOffset
        if (offset > 0) load(offset - 1)
    }

    /** Vuelve a hoy (botón *Hoy*). */
    fun goToToday() {
        if (_uiState.value.dayOffset != 0) load(0)
    }

    /**
     * Muestra un día concreto (desde *Consultar otro día* o el gráfico).
     *
     * @param dayOffset días hacia atrás; se ajusta al rango de 0 a [MAX_DAY_OFFSET].
     */
    fun selectDay(dayOffset: Int) {
        load(dayOffset.coerceIn(0, MAX_DAY_OFFSET))
    }

    private fun load(dayOffset: Int) {
        loadJob?.cancel()

        // Si el día es de la misma semana, el gráfico se queda quieto mientras carga.
        _uiState.update {
            it.copy(dayOffset = dayOffset, isLoading = true, errorMessage = null)
        }

        loadJob = viewModelScope.launch {
            val context = getApplication<Application>()

            try {
                val newState = withContext(Dispatchers.IO) {
                    val selectedDate = LocalDate.now().minusDays(dayOffset.toLong())
                    val limitMinutes = goalPreference.limitFor(selectedDate)

                    if (!UsagePermissionManager.hasUsageStatsPermission(context)) {
                        return@withContext MonitoringUiState(
                            isLoading = false,
                            hasPermission = false,
                            dayOffset = dayOffset,
                            dailyLimitMinutes = limitMinutes
                        )
                    }

                    val dateMillis = dateMillisFor(dayOffset)
                    val usage = usageStatsService.getDailyUsage(context, dateMillis)
                    val frequency = screenFrequencyService
                        .getDailyScreenActivations(context, dateMillis)
                    val apps = appUsageService.getDailyAppUsage(context, dateMillis)

                    // Semana de lunes a domingo del día seleccionado. Los días
                    // terminados salen de la memoria (DayResultCache).
                    val weekDays = weekOffsetsFor(dayOffset).map { offset ->
                        val date = LocalDate.now().minusDays(offset.toLong())
                        if (offset < 0) {
                            return@map DaySummary(
                                dayOffset = offset,
                                usageMillis = 0L,
                                activations = 0,
                                hasUsageRecords = false,
                                hasActivationRecords = false,
                                limitMinutes = goalPreference.limitFor(date)
                            )
                        }

                        val dayUsage: DailyUsageData?
                        val dayFrequency: DailyScreenFrequencyData?

                        if (offset == dayOffset) {
                            dayUsage = usage
                            dayFrequency = frequency
                        } else {
                            val millis = dateMillisFor(offset)
                            dayUsage = usageStatsService.getDailyUsage(context, millis)
                            dayFrequency = screenFrequencyService
                                .getDailyScreenActivations(context, millis)
                        }

                        DaySummary(
                            dayOffset = offset,
                            usageMillis = dayUsage?.totalUsageMillis ?: 0L,
                            activations = dayFrequency?.activationCount ?: 0,
                            hasUsageRecords = dayUsage?.hasRecords == true,
                            hasActivationRecords = dayFrequency?.hasRecords == true,
                            limitMinutes = goalPreference.limitFor(date)
                        )
                    }

                    // Los servicios devuelven null si Android rechaza la consulta.
                    val failed = usage == null || frequency == null || apps == null

                    MonitoringUiState(
                        isLoading = false,
                        hasPermission = true,
                        errorMessage = if (failed) {
                            "No pudimos consultar las estadísticas del dispositivo. " +
                                    "No mostramos datos incorrectos."
                        } else {
                            null
                        },
                        dayOffset = dayOffset,
                        dailyLimitMinutes = limitMinutes,
                        usage = usage,
                        frequency = frequency,
                        apps = apps,
                        weekDays = weekDays
                    )
                }

                _uiState.value = newState

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Ocurrió un error al consultar el uso del dispositivo. " +
                                "No mostramos datos incorrectos."
                    )
                }
            }
        }
    }

    /** Constantes y funciones de apoyo de [MonitoringViewModel]. */
    companion object {
        /** Días hacia atrás que se pueden consultar (0 = hoy). */
        const val MAX_DAY_OFFSET = 29

        /**
         * Días de la semana (lunes a domingo) que contiene el día [dayOffset].
         *
         * @return 7 desplazamientos, del lunes al domingo; los días que aún no llegan son negativos.
         * @since 0.13.0
         */
        fun weekOffsetsFor(dayOffset: Int, today: LocalDate = LocalDate.now()): List<Int> {
            val selected = today.minusDays(dayOffset.toLong())
            val monday = selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            return (0L..6L).map { plus ->
                ChronoUnit.DAYS.between(monday.plusDays(plus), today).toInt()
            }
        }

        /**
         * Mediodía del día indicado, en milisegundos.
         *
         * Se usa el mediodía para evitar problemas con los cambios de hora.
         *
         * @param dayOffset días hacia atrás: 0 = hoy.
         */
        fun dateMillisFor(dayOffset: Int): Long =
            Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -dayOffset)
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
    }
}
