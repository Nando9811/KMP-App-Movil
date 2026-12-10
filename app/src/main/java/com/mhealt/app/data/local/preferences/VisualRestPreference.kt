
package com.mhealt.app.data.local.preferences

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Guarda en el celular el seguimiento del descanso visual: uso acumulado
 * al último descanso completado y al último aviso. Se reinicia cada día.
 *
 * @since 0.4.0
 */
object VisualRestPreference {

    private const val PREFS_NAME = "mhealt_visual_rest_preferences"

    private const val KEY_TRACKING_DATE = "tracking_date"
    private const val KEY_LAST_BREAK_USAGE = "last_break_usage"
    private const val KEY_LAST_NOTIFICATION_USAGE = "last_notification_usage"
    private const val KEY_INITIALIZED = "initialized"

    private const val REST_INTERVAL_MILLIS = 20 * 60 * 1000L

    // Seguimiento por cuenta (0.13.0): otra cuenta empieza su propio conteo.
    private fun getPreferences(context: Context) =
        AccountPreferences.get(context, PREFS_NAME)

    private fun getCurrentDate(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            .format(Date())
    }

    /**
     * Empieza el seguimiento, o lo reinicia si cambió el día.
     *
     * @param context contexto de la app.
     * @param currentUsageMillis uso acumulado de hoy, en milisegundos.
     */
    fun initialize(context: Context, currentUsageMillis: Long) {
        val preferences = getPreferences(context)
        val currentDate = getCurrentDate()

        val savedDate = preferences.getString(KEY_TRACKING_DATE, null)
        val initialized = preferences.getBoolean(KEY_INITIALIZED, false)

        if (!initialized || savedDate != currentDate) {
            preferences.edit()
                .putString(KEY_TRACKING_DATE, currentDate)
                .putLong(KEY_LAST_BREAK_USAGE, currentUsageMillis)
                .putLong(KEY_LAST_NOTIFICATION_USAGE, currentUsageMillis)
                .putBoolean(KEY_INITIALIZED, true)
                .apply()
        }
    }

    /**
     * Indica si toca avisar del descanso visual.
     *
     * Toca cuando pasaron 20 minutos de uso desde el último descanso y también desde el último aviso, para no repetirlo.
     *
     * @param context contexto de la app.
     * @param currentUsageMillis uso acumulado de hoy, en milisegundos.
     * @return `false` si el seguimiento no se ha iniciado.
     */
    fun shouldNotify(context: Context, currentUsageMillis: Long): Boolean {
        val preferences = getPreferences(context)

        if (!preferences.getBoolean(KEY_INITIALIZED, false)) {
            return false
        }

        val lastBreakUsage = preferences.getLong(KEY_LAST_BREAK_USAGE, 0L)

        return currentUsageMillis - lastBreakUsage >= REST_INTERVAL_MILLIS &&
                shouldNotifyAgain(context, currentUsageMillis)
    }

    /**
     * Evita repetir notificaciones dentro del mismo intervalo.
     * Si el usuario no realiza el descanso, podrá recibir
     * otro aviso después de 20 minutos adicionales de uso.
     */
    private fun shouldNotifyAgain(
        context: Context,
        currentUsageMillis: Long
    ): Boolean {
        val preferences = getPreferences(context)

        val lastNotificationUsage =
            preferences.getLong(KEY_LAST_NOTIFICATION_USAGE, 0L)

        return currentUsageMillis - lastNotificationUsage >= REST_INTERVAL_MILLIS
    }

    /**
     * Registra que se envió un aviso; el siguiente llegará tras 20 minutos más de uso.
     *
     * @param context contexto de la app.
     * @param currentUsageMillis uso acumulado de hoy, en milisegundos.
     */
    fun markNotificationSent(context: Context, currentUsageMillis: Long) {
        getPreferences(context).edit()
            .putLong(KEY_LAST_NOTIFICATION_USAGE, currentUsageMillis)
            .apply()
    }

    /**
     * Registra un descanso completado y reinicia el intervalo de 20 minutos.
     *
     * @param context contexto de la app.
     * @param currentUsageMillis uso acumulado de hoy, en milisegundos.
     */
    fun markBreakCompleted(context: Context, currentUsageMillis: Long) {
        getPreferences(context).edit()
            .putLong(KEY_LAST_BREAK_USAGE, currentUsageMillis)
            .putLong(KEY_LAST_NOTIFICATION_USAGE, currentUsageMillis)
            .apply()
    }

    /**
     * Borra el seguimiento; se usa al desactivar el descanso visual.
     *
     * @param context contexto de la app.
     */
    fun reset(context: Context) {
        getPreferences(context).edit()
            .clear()
            .apply()
    }
}
