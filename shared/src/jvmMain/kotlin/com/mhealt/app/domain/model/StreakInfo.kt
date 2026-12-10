package com.mhealt.app.domain.model

import java.time.LocalDate

/**
 * Estado de la racha sin celular.
 *
 * @since 0.8.0
 */
data class StreakInfo(
    /** Días seguidos con actividad (sin contar hoy si todavía no hay actividad). */
    val current: Int = 0,
    /** Mejor racha de toda la historia (nunca baja). */
    val best: Int = 0,
    /** true si hoy ya hay al menos una actividad. */
    val activeToday: Boolean = false,
    /** true si esta semana ya se usó el protector (1 día fallado perdonado). */
    val protectorUsedThisWeek: Boolean = false,
    /** Días con actividad que cuenta para la racha (0.13.0, para el calendario). */
    val activeDays: Set<LocalDate> = emptySet(),
    /** Días sin actividad que cubrió el protector (0.13.0). */
    val protectedDays: Set<LocalDate> = emptySet(),
    /** Primer día con actividad, o `null` si todavía no hay ninguno (0.13.0). */
    val firstDay: LocalDate? = null
) {
    /**
     * Cómo quedó [day] en la racha, para el calendario (0.13.0).
     *
     * @param day día a consultar.
     * @param today día de hoy.
     */
    fun statusOf(day: LocalDate, today: LocalDate): StreakDayStatus = when {
        day.isAfter(today) -> StreakDayStatus.FUTURE
        day in activeDays -> StreakDayStatus.DONE
        day == today -> StreakDayStatus.PENDING
        day in protectedDays -> StreakDayStatus.PROTECTED
        firstDay == null || day.isBefore(firstDay) -> StreakDayStatus.NO_DATA
        else -> StreakDayStatus.MISSED
    }
}

/**
 * Estado de un día en el calendario de la racha (0.13.0).
 *
 * @since 0.13.0
 */
enum class StreakDayStatus {
    /** Hubo al menos una actividad: la racha se cumplió. */
    DONE,
    /** No hubo actividad, pero el protector de la semana lo perdonó. */
    PROTECTED,
    /** No hubo actividad: la racha no se cumplió. */
    MISSED,
    /** Hoy, todavía sin actividad. */
    PENDING,
    /** Antes de la primera actividad. */
    NO_DATA,
    /** Día que aún no llega. */
    FUTURE
}