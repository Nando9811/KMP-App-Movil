package com.mhealt.app.data.local.preferences

import android.content.Context
import com.mhealt.app.domain.usecase.MindfulnessReminderRules
import java.time.LocalDate

/**
 * Configuración y registro del módulo de mindfulness (0.16.0), por cuenta ([AccountPreferences]).
 *
 * Guarda:
 * - si el recordatorio está activado y cada cuántos minutos sugiere una tarea;
 * - la última tarea sugerida y cuándo, para respetar la frecuencia y no repetirla;
 * - las tareas realizadas hoy (se olvidan al cambiar el día) y el total histórico.
 *
 * @since 0.16.0
 */
class MindfulnessPreference(context: Context) {

    private val preferences = AccountPreferences.get(context, "mhealt_mindfulness_preferences")

    private companion object {
        const val KEY_ENABLED = "reminder_enabled"
        const val KEY_INTERVAL = "interval_minutes"
        const val KEY_LAST_AT = "last_suggested_at"
        const val KEY_LAST_ID = "last_suggested_id"
        const val KEY_DONE_DATE = "done_date"
        const val KEY_DONE_IDS = "done_ids"
        const val KEY_TOTAL_DONE = "total_done"
    }

    /** `true` si el recordatorio está activado. Por defecto, desactivado. */
    fun isReminderEnabled(): Boolean = preferences.getBoolean(KEY_ENABLED, false)

    /**
     * Activa o desactiva el recordatorio. Al activarlo, la primera sugerencia llega
     * cuando pase el intervalo elegido, no de inmediato.
     */
    fun setReminderEnabled(enabled: Boolean) {
        preferences.edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply { if (enabled) putLong(KEY_LAST_AT, System.currentTimeMillis()) }
            .apply()
    }

    /** Cada cuántos minutos sugiere una tarea. Por defecto, 120. */
    fun getIntervalMinutes(): Int =
        preferences.getInt(KEY_INTERVAL, MindfulnessReminderRules.DEFAULT_INTERVAL_MINUTES)
            .takeIf { it in MindfulnessReminderRules.INTERVAL_OPTIONS }
            ?: MindfulnessReminderRules.DEFAULT_INTERVAL_MINUTES

    /** Cambia la frecuencia; ignora valores que no están en [MindfulnessReminderRules.INTERVAL_OPTIONS]. */
    fun setIntervalMinutes(minutes: Int) {
        if (minutes !in MindfulnessReminderRules.INTERVAL_OPTIONS) return
        preferences.edit().putInt(KEY_INTERVAL, minutes).apply()
    }

    /** Cuándo se sugirió la última tarea (o se activó el recordatorio), en milisegundos; 0 si nunca. */
    fun getLastSuggestedAt(): Long = preferences.getLong(KEY_LAST_AT, 0L)

    /** Id de la última tarea sugerida, o `null`. */
    fun getLastSuggestedId(): Int? = preferences.getInt(KEY_LAST_ID, -1).takeIf { it >= 0 }

    /** Registra que se sugirió [taskId] en [atMillis]. */
    fun markSuggested(taskId: Int, atMillis: Long) {
        preferences.edit().putLong(KEY_LAST_AT, atMillis).putInt(KEY_LAST_ID, taskId).apply()
    }

    /** Ids de las tareas realizadas hoy. */
    fun getDoneToday(): Set<Int> {
        if (preferences.getString(KEY_DONE_DATE, null) != LocalDate.now().toString()) return emptySet()
        return preferences.getStringSet(KEY_DONE_IDS, emptySet()).orEmpty()
            .mapNotNull { it.toIntOrNull() }.toSet()
    }

    /** Cuántas tareas de mindfulness ha completado en total. */
    fun getTotalDone(): Int = preferences.getInt(KEY_TOTAL_DONE, 0)

    /** Registra que se completó [taskId] (con todo su tiempo). */
    fun markDone(taskId: Int) {
        val today = getDoneToday() + taskId
        preferences.edit()
            .putString(KEY_DONE_DATE, LocalDate.now().toString())
            .putStringSet(KEY_DONE_IDS, today.map { it.toString() }.toSet())
            .putInt(KEY_TOTAL_DONE, getTotalDone() + 1)
            .apply()
    }
}
