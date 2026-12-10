
package com.mhealt.app.monitoring.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import com.mhealt.app.monitoring.usage.UsagePermissionManager
import java.util.Calendar

/**
 * Uso de una aplicación en el día.
 *
 * @property packageName paquete de la app, por ejemplo `com.whatsapp`.
 * @property appName nombre visible de la app; si no se puede leer, el paquete.
 * @property usageMillis tiempo en primer plano, en milisegundos.
 * @property mainPeriodName franja en la que más se usó (por ejemplo, `Noche`), o `null` si no se sabe.
 * @since 0.2.0
 */
data class AppUsageItem(
    val packageName: String,
    val appName: String,
    val usageMillis: Long,
    /** Franja en la que más se usó la app (por ejemplo, `Noche`). */
    val mainPeriodName: String? = null
)

/**
 * Uso total del celular en una franja del día.
 *
 * @property periodName nombre de la franja, uno de [AppUsageService.PERIOD_NAMES].
 * @property usageMillis tiempo de uso en esa franja, en milisegundos.
 * @since 0.2.0
 */
data class UsagePeriodItem(
    val periodName: String,
    val usageMillis: Long
)

/**
 * Resultado de [AppUsageService.getDailyAppUsage].
 *
 * @property applications apps usadas, de la más usada a la menos usada.
 * @property periods uso por franja, siempre las cuatro en orden.
 * @property hasRecords `true` si hay al menos una app con uso ese día.
 * @since 0.2.0
 */
data class AppUsageData(
    val applications: List<AppUsageItem>,
    val periods: List<UsagePeriodItem>,
    val hasRecords: Boolean
)

/**
 * Calcula el tiempo de uso por aplicación y por franja horaria,
 * utilizando intervalos de primer plano sin duplicar tiempos simultáneos
 * y siguiendo el criterio de medición de UsageStatsService.
 *
 * @since 0.2.0
 */
class AppUsageService {

    /**
     * Calcula el uso por aplicación y por franja de un día.
     *
     * Si Android registra dos apps en primer plano a la vez, el tiempo se asigna solo a la última que se abrió, para no contarlo dos veces. Al apagar la pantalla se cierra el intervalo.
     *
     * @param context contexto para leer las estadísticas de uso.
     * @param dateMillis cualquier momento del día a consultar; por defecto, ahora (hoy).
     * @return el uso del día, o `null` si no hay permiso de acceso a datos de uso.
     */
    fun getDailyAppUsage(
        context: Context,
        dateMillis: Long = System.currentTimeMillis()
    ): AppUsageData? {
        if (!UsagePermissionManager.hasUsageStatsPermission(context)) return null
        // Los días terminados no cambian: se leen de Android una sola vez (0.13.0).
        val (startOfDay, endOfDay) = dayBoundsOf(dateMillis)
        return cache.getOrCompute(startOfDay, endOfDay) { compute(context, dateMillis) }
    }

    private fun compute(
        context: Context,
        dateMillis: Long
    ): AppUsageData? {

        if (!UsagePermissionManager.hasUsageStatsPermission(context)) {
            return null
        }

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

        val queryEnd = minOf(
            endOfDay,
            System.currentTimeMillis()
        )

        if (queryEnd <= startOfDay) {
            return AppUsageData(
                applications = emptyList(),
                periods = emptyList(),
                hasRecords = false
            )
        }

        val queryStart = maxOf(
            0L,
            startOfDay - 24L * 60L * 60L * 1000L
        )

        val manager = context.getSystemService(
            Context.USAGE_STATS_SERVICE
        ) as UsageStatsManager

        return try {

            val events = manager.queryEvents(queryStart, queryEnd)
            val event = UsageEvents.Event()

            // Aplicaciones que tienen actividades en primer plano.
            val activeApps = linkedSetOf<String>()

            // La última aplicación reanudada recibe el tiempo exclusivo
            // cuando Android registra actividades simultáneas.
            var currentApp: String? = null

            var lastEventTime: Long? = null
            var sessionStartTime: Long? = null

            val appUsage = mutableMapOf<String, Long>()
            val periodUsage = mutableMapOf<Int, Long>()

            // Tiempo de cada aplicación separado por franja horaria.
            val appPeriodUsage = mutableMapOf<String, LongArray>()

            fun registerInterval(
                originalStart: Long,
                originalEnd: Long,
                packageName: String
            ) {
                var currentTime = maxOf(
                    originalStart,
                    startOfDay
                )

                val intervalEnd = minOf(
                    originalEnd,
                    queryEnd
                )

                if (intervalEnd <= currentTime) return

                while (currentTime < intervalEnd) {

                    val hourCalendar = Calendar.getInstance().apply {
                        timeInMillis = currentTime
                    }

                    val hour = hourCalendar.get(Calendar.HOUR_OF_DAY)

                    val periodIndex = when (hour) {
                        in 0..5 -> 0
                        in 6..11 -> 1
                        in 12..17 -> 2
                        else -> 3
                    }

                    hourCalendar.add(Calendar.HOUR_OF_DAY, 1)

                    val nextHour = hourCalendar.timeInMillis

                    val segmentEnd = minOf(
                        nextHour,
                        intervalEnd
                    )

                    val duration = segmentEnd - currentTime

                    appUsage[packageName] =
                        (appUsage[packageName] ?: 0L) + duration

                    periodUsage[periodIndex] =
                        (periodUsage[periodIndex] ?: 0L) + duration

                    appPeriodUsage.getOrPut(packageName) {
                        LongArray(PERIOD_NAMES.size)
                    }[periodIndex] += duration

                    currentTime = segmentEnd
                }
            }

            // Acumula el intervalo transcurrido antes de procesar
            // el siguiente evento, siempre que haya una app activa.
            fun accumulateUntil(timestamp: Long) {
                val previousTime = lastEventTime ?: return

                if (activeApps.isNotEmpty()) {
                    val app = currentApp

                    if (app != null) {
                        registerInterval(
                            previousTime,
                            timestamp,
                            app
                        )
                    }
                }

                lastEventTime = timestamp
            }

            while (events.hasNextEvent()) {

                events.getNextEvent(event)

                val timestamp = event.timeStamp

                if (timestamp > queryEnd) continue

                val eventType = event.eventType
                val packageName = event.packageName

                val isResumed = if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ) {
                    eventType == UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }

                val isPaused = if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ) {
                    eventType == UsageEvents.Event.ACTIVITY_PAUSED
                } else {
                    eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
                }

                // La pantalla apagada finaliza el intervalo activo.
                if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    eventType == UsageEvents.Event.SCREEN_NON_INTERACTIVE
                ) {
                    accumulateUntil(timestamp)

                    activeApps.clear()
                    currentApp = null
                    sessionStartTime = null
                    lastEventTime = null

                    continue
                }

                if (isResumed && packageName != null) {

                    accumulateUntil(timestamp)

                    if (activeApps.isEmpty()) {
                        sessionStartTime = maxOf(
                            timestamp,
                            startOfDay
                        )
                    }

                    activeApps.add(packageName)
                    currentApp = packageName

                    if (lastEventTime == null) {
                        lastEventTime = timestamp
                    }
                }

                if (isPaused && packageName != null) {

                    accumulateUntil(timestamp)

                    activeApps.remove(packageName)

                    if (currentApp == packageName) {
                        currentApp = activeApps.lastOrNull()
                    }

                    if (activeApps.isEmpty()) {
                        sessionStartTime = null
                        currentApp = null
                        lastEventTime = null
                    }
                }
            }

            // Cerrar el intervalo que continúa activo hasta el final.
            if (activeApps.isNotEmpty()) {
                accumulateUntil(queryEnd)
            }

            val packageManager = context.packageManager

            val applications = appUsage.mapNotNull { (packageName, duration) ->

                if (duration <= 0L) {
                    return@mapNotNull null
                }

                val appName = try {
                    val appInfo = packageManager.getApplicationInfo(
                        packageName,
                        0
                    )

                    packageManager.getApplicationLabel(appInfo).toString()

                } catch (exception: Exception) {
                    packageName
                }

                val mainPeriodIndex = appPeriodUsage[packageName]
                    ?.withIndex()
                    ?.maxByOrNull { it.value }
                    ?.index

                AppUsageItem(
                    packageName = packageName,
                    appName = appName,
                    usageMillis = duration,
                    mainPeriodName = mainPeriodIndex?.let { PERIOD_NAMES[it] }
                )

            }.sortedByDescending {
                it.usageMillis
            }

            val periods = PERIOD_NAMES.mapIndexed { index, name ->
                UsagePeriodItem(
                    periodName = name,
                    usageMillis = periodUsage[index] ?: 0L
                )
            }

            AppUsageData(
                applications = applications,
                periods = periods,
                hasRecords = applications.isNotEmpty()
            )

        } catch (exception: SecurityException) {
            null
        }
    }

    /** Constantes de [AppUsageService]. */
    companion object {
        /**
         * Nombres de las franjas: Madrugada (0–6 h), Mañana (6–12 h), Tarde (12–18 h) y Noche (18–24 h).
         */
        val PERIOD_NAMES = listOf("Madrugada", "Mañana", "Tarde", "Noche")
    }
}

/** Resultados ya calculados, compartidos por todas las instancias de [AppUsageService]. */
private val cache = DayResultCache<AppUsageData>()
