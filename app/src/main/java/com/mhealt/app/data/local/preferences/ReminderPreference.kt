
package com.mhealt.app.data.local.preferences

import com.mhealt.app.data.local.study.StudyLog
import android.content.Context
import androidx.core.content.edit

/**
 * Hora de un recordatorio diario.
 *
 * @property hour hora, de 0 a 23.
 * @property minute minuto, de 0 a 59.
 * @since 0.13.0
 */
data class ReminderTime(val hour: Int, val minute: Int) {
    /** Texto `HH:mm` (24 h). */
    val label: String get() = "%02d:%02d".format(hour, minute)

    /** Minutos desde la medianoche; sirve para ordenar. */
    val minuteOfDay: Int get() = hour * 60 + minute
}

/**
 * Guarda y recupera las preferencias de los recordatorios diarios:
 * si están activados y sus horas (hasta [MAX_REMINDERS] desde 0.13.0).
 *
 * Las horas se guardan como `"8:0,13:30"`. Si la cuenta solo tenía la hora antigua
 * (`reminder_hour` y `reminder_minute`), esa se usa como el primer recordatorio.
 *
 * @since 0.4.0
 */
class ReminderPreference(context: Context) {

    private val appContext = context.applicationContext

    // Una configuración por cuenta (0.13.0).
    private val preferences = AccountPreferences.get(context, "mhealt_reminder_preferences")

    /** Valores por defecto del recordatorio diario. */
    companion object {
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private const val KEY_REMINDER_TIMES = "reminder_times"

        /** El recordatorio empieza desactivado. */
        const val DEFAULT_REMINDER_ENABLED = false
        /** Hora por defecto del recordatorio (8 a. m.). */
        const val DEFAULT_REMINDER_HOUR = 8
        /** Minuto por defecto del recordatorio. */
        const val DEFAULT_REMINDER_MINUTE = 0

        /**
         * Máximo de recordatorios por día.
         *
         * @since 0.13.0
         */
        const val MAX_REMINDERS = 3
    }

    /** `true` si los recordatorios diarios están activados. */
    fun isReminderEnabled(): Boolean =
        preferences.getBoolean(KEY_REMINDER_ENABLED, DEFAULT_REMINDER_ENABLED)

    /**
     * Horas de los recordatorios, ordenadas y sin repetir (entre 1 y [MAX_REMINDERS]).
     *
     * @since 0.13.0
     */
    fun getReminderTimes(): List<ReminderTime> {
        val saved = preferences.getString(KEY_REMINDER_TIMES, null)
            ?.split(',')
            ?.mapNotNull { item ->
                val parts = item.split(':')
                val hour = parts.getOrNull(0)?.toIntOrNull()
                val minute = parts.getOrNull(1)?.toIntOrNull()
                if (hour in 0..23 && minute in 0..59) ReminderTime(hour!!, minute!!) else null
            }
            .orEmpty()
        if (saved.isNotEmpty()) return saved.distinct().sortedBy { it.minuteOfDay }.take(MAX_REMINDERS)

        return listOf(
            ReminderTime(
                preferences.getInt(KEY_REMINDER_HOUR, DEFAULT_REMINDER_HOUR),
                preferences.getInt(KEY_REMINDER_MINUTE, DEFAULT_REMINDER_MINUTE)
            )
        )
    }

    /**
     * Guarda la configuración de los recordatorios.
     *
     * No reprograma los avisos: eso lo hace [com.mhealt.app.notifications.DailyReminderScheduler].
     *
     * @param enabled activa o desactiva los recordatorios.
     * @param times horas elegidas; se ordenan y se quitan las repetidas.
     * @return `false` si no hay horas, hay más de [MAX_REMINDERS] o alguna no es válida.
     * @since 0.13.0
     */
    fun saveReminderSettings(enabled: Boolean, times: List<ReminderTime>): Boolean {
        val clean = times.distinct().sortedBy { it.minuteOfDay }
        if (clean.isEmpty() || clean.size > MAX_REMINDERS) return false
        if (clean.any { it.hour !in 0..23 || it.minute !in 0..59 }) return false

        preferences.edit {
            putBoolean(KEY_REMINDER_ENABLED, enabled)
            putString(KEY_REMINDER_TIMES, clean.joinToString(",") { "${it.hour}:${it.minute}" })
            // La primera hora también queda en las claves antiguas.
            putInt(KEY_REMINDER_HOUR, clean.first().hour)
            putInt(KEY_REMINDER_MINUTE, clean.first().minute)
        }
        // Analítica de uso: cambio de configuración con su hora (0.13.0).
        StudyLog.checkSettings(appContext)
        return true
    }
}
