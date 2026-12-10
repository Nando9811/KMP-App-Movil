package com.mhealt.app.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import kotlin.math.ceil

/**
 * Estado de un día dentro del reto semanal.
 *
 * @since 0.11.0
 */
enum class ChallengeDayStatus {
    /** El día tuvo bono de límite (uso dentro del límite). */
    MET,
    /** El día ya terminó y no tuvo bono. */
    MISSED,
    /** Hoy o días futuros: todavía no se sabe. */
    PENDING,
    /** Antes de crear la cuenta: no cuenta para el reto. */
    NOT_COUNTED
}

/**
 * Avance de una semana (lunes a domingo) en el reto semanal.
 *
 * La meta es cumplir el límite diario al menos 5 de 7 días. Si la cuenta se creó a
 * mitad de semana, la meta es proporcional a los días disponibles.
 *
 * @property weekStart Lunes de la semana.
 * @property days Los 7 días de la semana con su estado.
 */
data class WeekProgress(
    val weekStart: LocalDate,
    val days: List<Pair<LocalDate, ChallengeDayStatus>>
) {
    /** Días en que se cumplió el límite. */
    val daysMet: Int
        get() = days.count { it.second == ChallengeDayStatus.MET }

    /** Días que cuentan para el reto (desde la creación de la cuenta). */
    val availableDays: Int
        get() = days.count { it.second != ChallengeDayStatus.NOT_COUNTED }

    /** 5 de cada 7 días disponibles, redondeando hacia arriba (mínimo 1). */
    val requiredDays: Int
        get() = if (availableDays == 0) 0
        else ceil(availableDays * REQUIRED_RATIO).toInt().coerceAtLeast(1)

    /** true si se cumplió el límite al menos [requiredDays] días. */
    val passed: Boolean
        get() = availableDays > 0 && daysMet >= requiredDays

    /** Identificador de la semana, por ejemplo `2026-W49`. */
    val weekId: String
        get() = weekIdOf(weekStart)

    /** Constantes y funciones de apoyo de [WeekProgress]. */
    companion object {
        private const val REQUIRED_RATIO = 5.0 / 7.0

        /** Devuelve el lunes de la semana a la que pertenece [date]. */
        fun weekStartOf(date: LocalDate): LocalDate =
            date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        /** Devuelve el identificador ISO de la semana, por ejemplo `2026-W49`. */
        fun weekIdOf(weekStart: LocalDate): String =
            "%d-W%02d".format(
                weekStart.get(IsoFields.WEEK_BASED_YEAR),
                weekStart.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
            )
    }
}

/**
 * Resultado guardado de una semana ya terminada.
 *
 * Se guarda una sola vez en `users/{uid}/weeklyChallenges/{weekId}`.
 *
 * @property weekId Semana, por ejemplo `2026-W49`.
 * @property weekStart Lunes de la semana en formato `yyyy-MM-dd`.
 * @property daysMet Días en que se cumplió el límite.
 * @property requiredDays Días que había que cumplir.
 * @property availableDays Días que contaban (desde la creación de la cuenta).
 * @property passed true si se superó el reto.
 */
data class WeeklyChallengeResult(
    val weekId: String,
    val weekStart: String,
    val daysMet: Int,
    val requiredDays: Int,
    val availableDays: Int,
    val passed: Boolean,
    /** Límite que tenía el usuario al evaluar la semana. */
    val limitMinutes: Int,
    /** Nuevo límite propuesto (null si no superó el reto o ya está en el tope). */
    val proposedLimitMinutes: Int?,
    /** null = aún no decide · true = aceptó · false = mantuvo su límite. */
    val accepted: Boolean? = null
) {
    /** true si se superó el reto, hay un límite propuesto y el usuario aún no decide. */
    val hasPendingProposal: Boolean
        get() = passed && proposedLimitMinutes != null && accepted == null
}