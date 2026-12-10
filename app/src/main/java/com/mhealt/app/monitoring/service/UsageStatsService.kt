
package com.mhealt.app.monitoring.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import com.mhealt.app.monitoring.usage.UsagePermissionManager
import java.util.Calendar

/**
 * Resultado de [UsageStatsService.getDailyUsage].
 *
 * @property totalUsageMillis tiempo de uso efectivo del día, en milisegundos.
 * @property hasRecords `true` si Android tiene actividad de apps ese día. Desde la 0.13.0 no cuentan los eventos de las 24 horas anteriores que se leen para saber qué app estaba abierta al empezar el día: sin actividad del día es "sin datos", no "0 minutos".
 * @since 0.2.0
 */
data class DailyUsageData(
    val totalUsageMillis: Long,
    val hasRecords: Boolean
)

/**
 * Calcula el tiempo efectivo de uso del smartphone,
 * sumando los intervalos en los que existen aplicaciones en primer plano,
 * sin duplicar tiempos por aplicaciones simultáneas.
 *
 * @since 0.2.0
 */
class UsageStatsService {

    /**
     * Calcula el tiempo de uso efectivo del celular en un día.
     *
     * Suma los intervalos en que hay al menos una app en primer plano, sin duplicar apps simultáneas, y corta al apagar la pantalla. Para hoy, cuenta hasta el momento de la consulta.
     *
     * @param context contexto para leer las estadísticas de uso.
     * @param dateMillis cualquier momento del día a consultar; por defecto, ahora (hoy).
     * @return el uso del día, o `null` si no hay permiso de acceso a datos de uso.
     */
    fun getDailyUsage(
        context: Context,
        dateMillis: Long = System.currentTimeMillis()
    ): DailyUsageData? {
        if (!UsagePermissionManager.hasUsageStatsPermission(context)) return null
        // Los días terminados no cambian: se leen de Android una sola vez (0.13.0).
        val (startOfDay, endOfDay) = dayBoundsOf(dateMillis)
        return cache.getOrCompute(startOfDay, endOfDay) { compute(context, dateMillis) }
    }

    private fun compute(
        context: Context,
        dateMillis: Long
    ): DailyUsageData? {

        if (!UsagePermissionManager.hasUsageStatsPermission(context)) {
            return null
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
            return DailyUsageData(0L, false)
        }

        // Consultar también eventos anteriores para identificar
        // aplicaciones que ya estaban activas al comenzar el día.
        val queryStart = maxOf(
            0L,
            startOfDay - 24 * 60 * 60 * 1000L
        )

        val manager = context.getSystemService(
            Context.USAGE_STATS_SERVICE
        ) as UsageStatsManager

        return try {

            val events = manager.queryEvents(queryStart, queryEnd)
            val event = UsageEvents.Event()

            // Aplicaciones que actualmente tienen actividad en primer plano.
            val activeApps = mutableSetOf<String>()

            var sessionStartTime: Long? = null
            var totalUsage = 0L
            var hasRecords = false

            // Finaliza una sesión y acumula únicamente el intervalo del día.
            fun closeSession(timestamp: Long) {
                val start = sessionStartTime ?: return

                val effectiveStart = maxOf(start, startOfDay)
                val effectiveEnd = minOf(timestamp, queryEnd)

                if (effectiveEnd > effectiveStart) {
                    totalUsage += effectiveEnd - effectiveStart
                }

                sessionStartTime = null
            }

            while (events.hasNextEvent()) {

                events.getNextEvent(event)

                val timestamp = event.timeStamp

                if (timestamp > queryEnd) continue

                val packageName = event.packageName

                val isResumed = if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ) {
                    event.eventType ==
                            UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    event.eventType ==
                            UsageEvents.Event.MOVE_TO_FOREGROUND
                }

                val isPaused = if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ) {
                    event.eventType ==
                            UsageEvents.Event.ACTIVITY_PAUSED
                } else {
                    event.eventType ==
                            UsageEvents.Event.MOVE_TO_BACKGROUND
                }

                // Una aplicación pasa a primer plano.
                if (isResumed && packageName != null) {

                    if (timestamp >= startOfDay) hasRecords = true

                    if (activeApps.isEmpty()) {
                        sessionStartTime = maxOf(timestamp, startOfDay)
                    }

                    activeApps.add(packageName)
                }

                // Una aplicación deja de estar en primer plano.
                if (isPaused && packageName != null) {

                    if (activeApps.remove(packageName)) {

                        if (timestamp >= startOfDay) hasRecords = true

                        // Solo finalizar cuando no quedan aplicaciones activas.
                        if (activeApps.isEmpty()) {
                            closeSession(timestamp)
                        }
                    }
                }

                // La pantalla se apaga: finalizar el tiempo efectivo.
                if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    event.eventType ==
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE
                ) {
                    if (activeApps.isNotEmpty()) {
                        closeSession(timestamp)
                        activeApps.clear()
                    }
                }
            }

            // Si el usuario continúa utilizando una aplicación,
            // acumular el tiempo hasta el momento de la consulta.
            if (activeApps.isNotEmpty()) {
                closeSession(queryEnd)
            }

            DailyUsageData(
                totalUsageMillis = totalUsage,
                // Una app que ya estaba abierta a medianoche también es actividad del día.
                hasRecords = hasRecords || totalUsage > 0
            )

        } catch (exception: SecurityException) {
            null
        }
    }
}

/** Resultados ya calculados, compartidos por todas las instancias de [UsageStatsService]. */
private val cache = DayResultCache<DailyUsageData>()
