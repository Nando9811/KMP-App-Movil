
package com.mhealt.app.monitoring.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import com.mhealt.app.monitoring.usage.UsagePermissionManager
import java.util.Calendar

/**
 * Resultado de [ScreenFrequencyService.getDailyScreenActivations].
 *
 * @property activationCount veces que la pantalla pasó a estar activa.
 * @property hasRecords `true` si hubo al menos una activación.
 * @since 0.2.0
 */
data class DailyScreenFrequencyData(
    val activationCount: Int,
    val hasRecords: Boolean
)

/**
 * Consulta los eventos de activación de pantalla registrados
 * por Android y calcula cuántas veces se activó durante el día.
 *
 * @since 0.2.0
 */
class ScreenFrequencyService {

    /**
     * Cuenta cuántas veces se activó la pantalla en un día.
     *
     * En Android 8 (API 26 y 27) no existe ese evento: devuelve 0 activaciones sin registros.
     *
     * @param context contexto para leer las estadísticas de uso.
     * @param dateMillis cualquier momento del día a consultar; por defecto, ahora (hoy).
     * @return las activaciones del día, o `null` si no hay permiso de acceso a datos de uso.
     */
    fun getDailyScreenActivations(
        context: Context,
        dateMillis: Long = System.currentTimeMillis()
    ): DailyScreenFrequencyData? {
        if (!UsagePermissionManager.hasUsageStatsPermission(context)) return null
        // Los días terminados no cambian: se leen de Android una sola vez (0.13.0).
        val (startOfDay, endOfDay) = dayBoundsOf(dateMillis)
        return cache.getOrCompute(startOfDay, endOfDay) { compute(context, dateMillis) }
    }

    private fun compute(
        context: Context,
        dateMillis: Long
    ): DailyScreenFrequencyData? {

        // Verificar el permiso de acceso a estadísticas de uso.
        if (!UsagePermissionManager.hasUsageStatsPermission(context)) {
            return null
        }

        // SCREEN_INTERACTIVE está disponible desde Android 9 (API 28).
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return DailyScreenFrequencyData(
                activationCount = 0,
                hasRecords = false
            )
        }

        // Calcular el inicio y final del día consultado.
        val calendar = Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val startOfDay = calendar.timeInMillis

        calendar.add(Calendar.DAY_OF_YEAR, 1)

        val endOfDay = calendar.timeInMillis

        // Limitar la consulta al momento actual.
        val queryEnd = minOf(
            endOfDay,
            System.currentTimeMillis()
        )

        if (queryEnd <= startOfDay) {
            return DailyScreenFrequencyData(
                activationCount = 0,
                hasRecords = false
            )
        }

        val manager = context.getSystemService(
            Context.USAGE_STATS_SERVICE
        ) as UsageStatsManager

        return try {

            val events = manager.queryEvents(
                startOfDay,
                queryEnd
            )

            val event = UsageEvents.Event()

            var activationCount = 0
            var hasRecords = false

            // Recorrer los eventos registrados por Android.
            while (events.hasNextEvent()) {

                events.getNextEvent(event)

                // Contar cada transición a pantalla interactiva.
                if (
                    event.eventType ==
                    UsageEvents.Event.SCREEN_INTERACTIVE
                ) {
                    activationCount++
                    hasRecords = true
                }
            }

            DailyScreenFrequencyData(
                activationCount = activationCount,
                hasRecords = hasRecords
            )

        } catch (exception: SecurityException) {
            null
        }
    }
}

/** Resultados ya calculados, compartidos por todas las instancias de [ScreenFrequencyService]. */
private val cache = DayResultCache<DailyScreenFrequencyData>()
