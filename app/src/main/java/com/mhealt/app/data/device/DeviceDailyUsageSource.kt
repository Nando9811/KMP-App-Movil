package com.mhealt.app.data.device

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import com.mhealt.app.domain.model.DailyUsageSummary
import com.mhealt.app.domain.repository.DailyUsageSource
import com.mhealt.app.monitoring.service.AppUsageService
import com.mhealt.app.monitoring.service.ScreenFrequencyService
import com.mhealt.app.monitoring.service.UsageStatsService
import com.mhealt.app.monitoring.usage.UsagePermissionManager
import java.time.Instant
import java.time.ZoneId
import java.util.Calendar

/**
 * Construye el resumen diario de uso a partir de las estadísticas
 * de Android, reutilizando los servicios de monitoreo existentes.
 * Solo calcula totales; de las aplicaciones únicamente registra Equilibria
 * (minutos de uso y veces que se abrió).
 *
 * @since 0.8.0
 */
class DeviceDailyUsageSource(
    private val context: Context
) : DailyUsageSource {

    private val usageStatsService = UsageStatsService()
    private val screenFrequencyService = ScreenFrequencyService()
    private val appUsageService = AppUsageService()

    override fun getTotalMinutes(dayOffset: Int): Int? {
        val usage = usageStatsService.getDailyUsage(context, middayOf(dayOffset)) ?: return null
        return if (usage.hasRecords) toMinutes(usage.totalUsageMillis) else null
    }

    override fun getSummary(dayOffset: Int): DailyUsageSummary? {
        if (!UsagePermissionManager.hasUsageStatsPermission(context)) return null

        val dateMillis = middayOf(dayOffset)

        val usage = usageStatsService.getDailyUsage(context, dateMillis) ?: return null

        // Sin registros no es lo mismo que 0 minutos: ese día no se guarda.
        if (!usage.hasRecords) return null

        val frequency = screenFrequencyService.getDailyScreenActivations(context, dateMillis)
        val apps = appUsageService.getDailyAppUsage(context, dateMillis)

        val equilibria = apps?.applications
            ?.firstOrNull { it.packageName == context.packageName }

        val periods = apps?.periods.orEmpty()
        val minutesByPeriod = PERIOD_KEYS.mapIndexed { index, key ->
            key to toMinutes(periods.getOrNull(index)?.usageMillis ?: 0L)
        }.toMap()

        return DailyUsageSummary(
            date = dateKey(dateMillis),
            totalMinutes = toMinutes(usage.totalUsageMillis),
            screenActivations = frequency?.activationCount ?: 0,
            minutesByPeriod = minutesByPeriod,
            equilibriaMinutes = toMinutes(equilibria?.usageMillis ?: 0L),
            equilibriaOpens = countEquilibriaOpens(dateMillis)
        )
    }

    // Cuenta las veces que Equilibria pasó al frente desde otra app
    // o con la pantalla apagada. Cambiar de pantalla dentro de la app no cuenta.
    private fun countEquilibriaOpens(dateMillis: Long): Int {
        val (startOfDay, endOfDay) = dayBounds(dateMillis)
        val queryEnd = minOf(endOfDay, System.currentTimeMillis())
        if (queryEnd <= startOfDay) return 0

        val manager = context.getSystemService(
            Context.USAGE_STATS_SERVICE
        ) as UsageStatsManager

        return try {
            val events = manager.queryEvents(startOfDay, queryEnd)
            val event = UsageEvents.Event()
            val ownPackage = context.packageName

            var lastForegroundPackage: String? = null
            var opens = 0

            while (events.hasNextEvent()) {
                events.getNextEvent(event)

                // Pantalla apagada: la próxima vez que se vea Equilibria es una apertura.
                if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    event.eventType == UsageEvents.Event.SCREEN_NON_INTERACTIVE
                ) {
                    lastForegroundPackage = null
                    continue
                }

                val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }

                val packageName = event.packageName ?: continue

                // Ventanas del sistema (selector de Google, permisos) no cuentan
                // como salir de la app.
                if (!isResumed || packageName in IGNORED_PACKAGES) continue

                if (packageName == ownPackage && lastForegroundPackage != ownPackage) {
                    opens++
                }
                lastForegroundPackage = packageName
            }

            opens
        } catch (exception: SecurityException) {
            0
        }
    }

    private companion object {
        // Mismo orden que AppUsageService.PERIOD_NAMES.
        val PERIOD_KEYS = listOf("madrugada", "manana", "tarde", "noche")

        val IGNORED_PACKAGES = setOf(
            "com.google.android.gms",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller"
        )

        fun toMinutes(millis: Long): Int = (millis / 60_000L).toInt()

        // Mediodía del día consultado, para evitar problemas con cambios de hora.
        fun middayOf(dayOffset: Int): Long =
            Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -dayOffset)
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

        fun dayBounds(dateMillis: Long): Pair<Long, Long> {
            val calendar = Calendar.getInstance().apply {
                timeInMillis = dateMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = calendar.timeInMillis
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            return start to calendar.timeInMillis
        }

        // "2026-11-30"
        fun dateKey(dateMillis: Long): String =
            Instant.ofEpochMilli(dateMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()
    }
}
