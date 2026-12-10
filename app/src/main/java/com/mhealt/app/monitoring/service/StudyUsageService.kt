package com.mhealt.app.monitoring.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import com.mhealt.app.monitoring.usage.UsagePermissionManager

/**
 * Mediciones de uso para la analítica de uso (0.13.0).
 *
 * - [minutesByCategory]: minutos del día por tipo de aplicación (redes sociales, mensajería,
 *   video, juegos…), sin nombres de aplicaciones.
 * - [otherAppsMinutes]: minutos de uso de otras apps (no Equilibria) entre dos momentos; sirve
 *   para saber qué pasó en los 15 minutos después de un aviso.
 *
 * @since 0.13.0
 */
object StudyUsageService {

    /** Categorías que se suben, en orden. */
    val CATEGORIES = listOf(
        "redes_sociales", "mensajeria", "video", "musica_audio", "juegos", "navegador",
        "fotos", "noticias", "mapas", "productividad", "equilibria", "otras"
    )

    // Apps comunes cuya categoría de Android no dice lo que son (o no la declaran).
    private val KNOWN = mapOf(
        "com.whatsapp" to "mensajeria",
        "com.whatsapp.w4b" to "mensajeria",
        "org.telegram.messenger" to "mensajeria",
        "com.facebook.orca" to "mensajeria",
        "com.google.android.apps.messaging" to "mensajeria",
        "com.samsung.android.messaging" to "mensajeria",
        "org.thoughtcrime.securesms" to "mensajeria",
        "jp.naver.line.android" to "mensajeria",
        "com.viber.voip" to "mensajeria",
        "com.discord" to "mensajeria",
        "com.google.android.gm" to "mensajeria",
        "com.instagram.android" to "redes_sociales",
        "com.facebook.katana" to "redes_sociales",
        "com.facebook.lite" to "redes_sociales",
        "com.zhiliaoapp.musically" to "redes_sociales",
        "com.ss.android.ugc.trill" to "redes_sociales",
        "com.twitter.android" to "redes_sociales",
        "com.snapchat.android" to "redes_sociales",
        "com.reddit.frontpage" to "redes_sociales",
        "com.pinterest" to "redes_sociales",
        "com.linkedin.android" to "redes_sociales",
        "com.instagram.barcelona" to "redes_sociales",
        "com.google.android.youtube" to "video",
        "com.netflix.mediaclient" to "video",
        "com.disney.disneyplus" to "video",
        "com.amazon.avod.thirdpartyclient" to "video",
        "tv.twitch.android.app" to "video",
        "com.spotify.music" to "musica_audio",
        "com.google.android.apps.youtube.music" to "musica_audio",
        "com.android.chrome" to "navegador",
        "org.mozilla.firefox" to "navegador",
        "com.opera.browser" to "navegador",
        "com.brave.browser" to "navegador",
        "com.microsoft.emmx" to "navegador",
        "com.sec.android.app.sbrowser" to "navegador"
    )

    /**
     * Tipo de una aplicación.
     *
     * @param context contexto de la app.
     * @param packageName paquete de la aplicación.
     * @return una de [CATEGORIES].
     */
    fun categoryOf(context: Context, packageName: String): String {
        if (packageName == context.packageName) return "equilibria"
        KNOWN[packageName]?.let { return it }
        val info = runCatching { context.packageManager.getApplicationInfo(packageName, 0) }.getOrNull()
            ?: return "otras"
        return when (info.category) {
            ApplicationInfo.CATEGORY_SOCIAL -> "redes_sociales"
            ApplicationInfo.CATEGORY_VIDEO -> "video"
            ApplicationInfo.CATEGORY_AUDIO -> "musica_audio"
            ApplicationInfo.CATEGORY_GAME -> "juegos"
            ApplicationInfo.CATEGORY_IMAGE -> "fotos"
            ApplicationInfo.CATEGORY_NEWS -> "noticias"
            ApplicationInfo.CATEGORY_MAPS -> "mapas"
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> "productividad"
            else -> if (info.flags and ApplicationInfo.FLAG_IS_GAME != 0) "juegos" else "otras"
        }
    }

    /**
     * Minutos de un día por tipo de aplicación.
     *
     * @param context contexto de la app.
     * @param dateMillis cualquier momento del día.
     * @return minutos por categoría (solo las que tienen uso), o `null` sin permiso de uso.
     */
    fun minutesByCategory(context: Context, dateMillis: Long): Map<String, Long>? {
        val usage = AppUsageService().getDailyAppUsage(context, dateMillis) ?: return null
        val totals = mutableMapOf<String, Long>()
        usage.applications.forEach { app ->
            val category = categoryOf(context, app.packageName)
            totals[category] = (totals[category] ?: 0L) + app.usageMillis
        }
        return totals
            .mapValues { (_, millis) -> millis / 60_000L }
            .filterValues { it > 0 }
            .toSortedMap(compareBy { CATEGORIES.indexOf(it) })
    }

    /**
     * Minutos de uso de otras apps (no Equilibria) entre [start] y [end].
     *
     * Cuenta el tiempo con una app en primer plano y la pantalla encendida, como el resto de la
     * app.
     *
     * @return los minutos, con un decimal; `null` sin permiso de uso.
     */
    fun otherAppsMinutes(context: Context, start: Long, end: Long): Double? {
        if (!UsagePermissionManager.hasUsageStatsPermission(context)) return null
        if (end <= start) return 0.0
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val ownPackage = context.packageName
        val events = runCatching { manager.queryEvents(start - LOOKBACK_MILLIS, end) }.getOrNull() ?: return null
        val event = UsageEvents.Event()
        var currentApp: String? = null
        var since = 0L
        var total = 0L

        fun close(at: Long) {
            val app = currentApp ?: return
            val from = maxOf(since, start)
            val to = minOf(at, end)
            if (app != ownPackage && to > from) total += to - from
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val time = event.timeStamp
            if (time > end) break
            val type = event.eventType
            val resumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                type == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                type == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            val paused = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                type == UsageEvents.Event.ACTIVITY_PAUSED
            } else {
                @Suppress("DEPRECATION")
                type == UsageEvents.Event.MOVE_TO_BACKGROUND
            }
            val screenOff = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    type == UsageEvents.Event.SCREEN_NON_INTERACTIVE
            when {
                resumed -> {
                    close(time)
                    currentApp = event.packageName
                    since = time
                }
                (paused && event.packageName == currentApp) || screenOff -> {
                    close(time)
                    currentApp = null
                }
            }
        }
        close(end)
        return Math.round(total / 6_000.0) / 10.0
    }

    // Se lee una hora antes para saber qué app estaba abierta al empezar.
    private const val LOOKBACK_MILLIS = 60L * 60L * 1000L
}
