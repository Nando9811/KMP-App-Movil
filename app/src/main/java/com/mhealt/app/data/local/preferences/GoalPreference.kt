package com.mhealt.app.data.local.preferences

import com.mhealt.app.data.local.study.StudyLog
import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate

/**
 * Guarda y recupera el límite diario de uso en minutos.
 *
 * Desde la 0.13.0 un cambio de límite no rige el mismo día: queda
 * *pendiente* y empieza al día siguiente, para que nadie suba el límite a
 * última hora y así "cumpla" el de hoy. Solo el primer límite (el que se
 * elige al configurar la cuenta) rige de inmediato.
 *
 * Desde la 0.13.0 también guarda el historial de límites ([limitFor]), para
 * que cada día pasado se evalúe con el límite que tenía ese día y no con el
 * de hoy, y cada cuenta tiene su propio límite ([AccountPreferences]).
 *
 * Conserva la compatibilidad con los límites guardados antes en horas.
 *
 * @since 0.3.0
 */
class GoalPreference(context: Context) {

    private val appContext = context.applicationContext

    // Un límite por cuenta (0.13.0).
    private val preferences = AccountPreferences.get(context, "mhealt_goal_preferences")

    /** Valores por defecto y rango permitido del límite diario. */
    companion object {
        private const val KEY_DAILY_GOAL_MINUTES = "daily_goal_minutes"
        private const val KEY_DAILY_GOAL_HOURS = "daily_goal_hours"
        private const val KEY_PENDING_MINUTES = "pending_goal_minutes"
        private const val KEY_PENDING_FROM_DAY = "pending_goal_from_epoch_day"
        // "díaEpoch:minutos" separados por comas, del más antiguo al más reciente.
        private const val KEY_HISTORY = "goal_history"
        private const val MAX_HISTORY = 120

        /** Límite por defecto, en horas. */
        const val DEFAULT_GOAL_HOURS = 4
        /** Límite por defecto, en minutos (4 horas). */
        const val DEFAULT_GOAL_MINUTES = DEFAULT_GOAL_HOURS * 60

        /** Límite mínimo permitido, en minutos. */
        const val MIN_GOAL_MINUTES = 1
        /** Límite máximo permitido, en minutos (24 horas). */
        const val MAX_GOAL_MINUTES = 1440
    }

    /**
     * Límite que rige hoy, en minutos.
     *
     * Si había un cambio pendiente y ya llegó su día, lo aplica y lo guarda
     * como límite actual. Si solo existe el valor antiguo en horas, lo
     * convierte a minutos.
     *
     * @return el límite, o [DEFAULT_GOAL_MINUTES] si nunca se configuró.
     */
    fun getDailyGoalMinutes(): Int {
        applyPendingIfDue()

        if (preferences.contains(KEY_DAILY_GOAL_MINUTES)) {
            return preferences.getInt(KEY_DAILY_GOAL_MINUTES, DEFAULT_GOAL_MINUTES)
        }

        val previousGoalHours = preferences.getInt(KEY_DAILY_GOAL_HOURS, DEFAULT_GOAL_HOURS)
        val migratedGoalMinutes = previousGoalHours * 60
        preferences.edit { putInt(KEY_DAILY_GOAL_MINUTES, migratedGoalMinutes) }
        return migratedGoalMinutes
    }

    /**
     * Cambio de límite que todavía no rige.
     *
     * @return el límite nuevo y el día en que empieza, o `null` si no hay ninguno.
     * @since 0.13.0
     */
    fun getPendingGoal(): PendingGoal? {
        applyPendingIfDue()
        if (!preferences.contains(KEY_PENDING_MINUTES)) return null
        return PendingGoal(
            minutes = preferences.getInt(KEY_PENDING_MINUTES, DEFAULT_GOAL_MINUTES),
            startsOn = LocalDate.ofEpochDay(preferences.getLong(KEY_PENDING_FROM_DAY, 0L))
        )
    }

    /**
     * Pide un cambio de límite, que empieza a regir mañana.
     *
     * Hoy se sigue evaluando con el límite actual. Si el valor es igual al
     * límite de hoy, se borra cualquier cambio pendiente. Solo se guarda en
     * el celular: no se envía a la base de datos local.
     *
     * @param minutes límite entre [MIN_GOAL_MINUTES] y [MAX_GOAL_MINUTES].
     * @param today día actual (se puede cambiar en pruebas).
     * @return el cambio pendiente, `null` si el valor es igual al de hoy, o
     *   [GoalChange.Invalid] si está fuera de rango.
     * @since 0.13.0
     */
    fun scheduleDailyGoalMinutes(minutes: Int, today: LocalDate = LocalDate.now()): GoalChange {
        if (minutes !in MIN_GOAL_MINUTES..MAX_GOAL_MINUTES) return GoalChange.Invalid

        if (minutes == getDailyGoalMinutes()) {
            clearPending()
            return GoalChange.Unchanged
        }

        val startsOn = today.plusDays(1)
        preferences.edit {
            putInt(KEY_PENDING_MINUTES, minutes)
            putLong(KEY_PENDING_FROM_DAY, startsOn.toEpochDay())
        }
        // Analítica de uso: cambio de límite con su hora (0.13.0).
        StudyLog.checkSettings(appContext)
        return GoalChange.Scheduled(PendingGoal(minutes, startsOn))
    }

    /**
     * Fija el primer límite, que rige desde hoy.
     *
     * Solo para la configuración inicial de la cuenta; para cualquier otro
     * cambio usa [scheduleDailyGoalMinutes].
     *
     * @param minutes límite entre [MIN_GOAL_MINUTES] y [MAX_GOAL_MINUTES].
     * @return `false` si el valor está fuera de rango y no se guardó.
     * @since 0.13.0
     */
    fun setInitialDailyGoalMinutes(minutes: Int): Boolean {
        if (minutes !in MIN_GOAL_MINUTES..MAX_GOAL_MINUTES) return false
        preferences.edit {
            putInt(KEY_DAILY_GOAL_MINUTES, minutes)
            remove(KEY_PENDING_MINUTES)
            remove(KEY_PENDING_FROM_DAY)
            // Es el primer límite: rige también para los días anteriores de la cuenta.
            putString(KEY_HISTORY, encode(listOf(0L to minutes)))
        }
        // Analítica de uso: cambio de configuración con su hora (0.13.0).
        StudyLog.checkSettings(appContext)
        return true
    }

    /**
     * Límite con el que se evalúa un día.
     *
     * Para días pasados es el que regía ese día; para mañana en adelante
     * tiene en cuenta el cambio pendiente. Si el límite nunca cambió desde la
     * 0.13.0, todos los días usan el límite actual.
     *
     * @param date día a evaluar.
     * @return el límite de ese día, en minutos.
     * @since 0.13.0
     */
    fun limitFor(date: LocalDate): Int {
        val current = getDailyGoalMinutes()
        val epochDay = date.toEpochDay()

        getPendingGoal()?.let { pending ->
            if (!date.isBefore(pending.startsOn)) return pending.minutes
        }

        val history = history()
        return history.lastOrNull { it.first <= epochDay }?.second
            ?: history.firstOrNull()?.second
            ?: current
    }

    // Historial guardado; si no hay, el límite actual rige desde siempre.
    private fun history(): List<Pair<Long, Int>> {
        val saved = decode(preferences.getString(KEY_HISTORY, null))
        if (saved.isNotEmpty()) return saved
        val seed = listOf(0L to currentMinutes())
        preferences.edit { putString(KEY_HISTORY, encode(seed)) }
        return seed
    }

    // Si el cambio pendiente ya empezó, pasa a ser el límite actual.
    private fun applyPendingIfDue(today: LocalDate = LocalDate.now()) {
        if (!preferences.contains(KEY_PENDING_MINUTES)) return
        val from = preferences.getLong(KEY_PENDING_FROM_DAY, Long.MAX_VALUE)
        if (today.toEpochDay() >= from) {
            val minutes = preferences.getInt(KEY_PENDING_MINUTES, DEFAULT_GOAL_MINUTES)
            // Antes de cambiarlo, el límite anterior queda en el historial.
            val previous = decode(preferences.getString(KEY_HISTORY, null))
                .ifEmpty { listOf(0L to currentMinutes()) }
            val history = (previous.filter { it.first < from } + (from to minutes))
                .takeLast(MAX_HISTORY)
            preferences.edit {
                putInt(KEY_DAILY_GOAL_MINUTES, minutes)
                putString(KEY_HISTORY, encode(history))
                remove(KEY_PENDING_MINUTES)
                remove(KEY_PENDING_FROM_DAY)
            }
        }
    }

    // Límite guardado sin aplicar cambios pendientes.
    private fun currentMinutes(): Int =
        if (preferences.contains(KEY_DAILY_GOAL_MINUTES)) {
            preferences.getInt(KEY_DAILY_GOAL_MINUTES, DEFAULT_GOAL_MINUTES)
        } else {
            preferences.getInt(KEY_DAILY_GOAL_HOURS, DEFAULT_GOAL_HOURS) * 60
        }

    private fun encode(history: List<Pair<Long, Int>>): String =
        history.joinToString(",") { "${it.first}:${it.second}" }

    private fun decode(value: String?): List<Pair<Long, Int>> =
        value.orEmpty().split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            val day = parts.getOrNull(0)?.toLongOrNull()
            val minutes = parts.getOrNull(1)?.toIntOrNull()
            if (day != null && minutes != null) day to minutes else null
        }.sortedBy { it.first }

    private fun clearPending() {
        preferences.edit {
            remove(KEY_PENDING_MINUTES)
            remove(KEY_PENDING_FROM_DAY)
        }
    }
}

/**
 * Límite que ya se pidió pero todavía no rige.
 *
 * @property minutes límite nuevo, en minutos.
 * @property startsOn primer día en que se evalúa con este límite.
 * @since 0.13.0
 */
data class PendingGoal(val minutes: Int, val startsOn: LocalDate)

/**
 * Resultado de pedir un cambio de límite con
 * [GoalPreference.scheduleDailyGoalMinutes].
 *
 * @since 0.13.0
 */
sealed interface GoalChange {
    /** El cambio quedó pendiente y empieza en [pending] `.startsOn`. */
    data class Scheduled(val pending: PendingGoal) : GoalChange
    /** El valor es igual al límite de hoy; no queda nada pendiente. */
    data object Unchanged : GoalChange
    /** El valor está fuera de rango y no se guardó. */
    data object Invalid : GoalChange
}
