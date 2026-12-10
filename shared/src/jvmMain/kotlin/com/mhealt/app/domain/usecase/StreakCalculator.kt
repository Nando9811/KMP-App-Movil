package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.StreakInfo
import java.time.LocalDate
import java.time.temporal.IsoFields

/**
 * Calcula la racha a partir de los días con actividad.
 * Reglas:
 * - Un día cuenta si tuvo al menos una actividad (tarea, pausa, tarea personal
 *   o límite cumplido).
 * - Hoy no rompe la racha mientras el día no termine.
 * - Protector: se perdona 1 día fallado por semana (lunes a domingo).
 * - Un segundo día fallado en la misma semana reinicia la racha actual.
 * - La mejor racha se conserva siempre.
 *
 * @since 0.8.0
 */
object StreakCalculator {

    /**
     * Calcula la racha recorriendo los días desde la primera actividad hasta hoy.
     *
     * Un día sin actividad se perdona una vez por semana (lunes a domingo) con el protector; el segundo día fallado de la misma semana reinicia la racha. Hoy sin actividad no rompe la racha.
     *
     * @param activeDays días con al menos una actividad que cuenta.
     * @param today día de referencia; se ignoran días posteriores.
     * @return racha actual, mejor racha, estado del protector y los días para el calendario.
     */
    fun calculate(activeDays: Set<LocalDate>, today: LocalDate): StreakInfo {
        val firstDay = activeDays.filter { !it.isAfter(today) }.minOrNull()
            ?: return StreakInfo()

        val weeksWithProtectorUsed = mutableSetOf<Int>()
        val protectedDays = mutableSetOf<LocalDate>()
        var current = 0
        var best = 0
        var day = firstDay

        while (!day.isAfter(today)) {
            when {
                day in activeDays -> {
                    current++
                    best = maxOf(best, current)
                }
                // Hoy todavía puede tener actividad: no rompe la racha.
                day == today -> Unit
                // Sin racha activa no hay nada que proteger.
                current == 0 -> Unit
                // Primer día fallado de la semana: lo cubre el protector.
                weekKey(day) !in weeksWithProtectorUsed -> {
                    weeksWithProtectorUsed += weekKey(day)
                    protectedDays += day
                }
                // Segundo día fallado en la misma semana: se reinicia.
                else -> current = 0
            }
            day = day.plusDays(1)
        }

        return StreakInfo(
            current = current,
            best = best,
            activeToday = today in activeDays,
            protectorUsedThisWeek = weekKey(today) in weeksWithProtectorUsed,
            activeDays = activeDays.filter { !it.isAfter(today) }.toSet(),
            protectedDays = protectedDays,
            firstDay = firstDay
        )
    }

    /** Semana ISO (lunes a domingo), ej. 2026 semana 49 -> 202649. */
    private fun weekKey(day: LocalDate): Int =
        day.get(IsoFields.WEEK_BASED_YEAR) * 100 + day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
}