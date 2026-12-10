package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.repository.DailyUsageSource
import com.mhealt.app.domain.model.ActivityRecord
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.ChallengeDayStatus
import com.mhealt.app.domain.model.WeekProgress
import com.mhealt.app.domain.model.WeeklyChallengeResult
import com.mhealt.app.domain.repository.BadgeRepository
import com.mhealt.app.domain.repository.UserProfileRepository
import com.mhealt.app.domain.repository.WeeklyChallengeRepository
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Estado del reto semanal para mostrar en Inicio.
 *
 * @since 0.11.0
 */
data class WeeklyChallengeState(
    /** Avance de la semana en curso. */
    val currentWeek: WeekProgress,
    /** Semana recién evaluada en esta revisión (para avisar del resultado). */
    val justEvaluated: WeeklyChallengeResult?,
    /** Propuesta de nuevo límite que espera respuesta. */
    val pendingProposal: WeeklyChallengeResult?
)

/**
 * Reto semanal.
 * - Calcula el avance de la semana actual. Un día cuenta si tiene bono de
 *   límite o si su uso no pasó del límite que regía ese día (0.13.0). Así el
 *   lunes el domingo ya cuenta aunque su bono todavía no se haya guardado.
 * - Evalúa la semana anterior una sola vez; si la superó, da la insignia
 *   "Reto superado" y propone bajar el límite un 5 % (con tope). Si cumplió
 *   los 7 días, también da "Semana perfecta" (0.13.0).
 * - Devuelve la propuesta pendiente, si el usuario aún no decide.
 *
 * @since 0.11.0
 */
class WeeklyChallengeUseCase(
    private val challengeRepository: WeeklyChallengeRepository,
    private val badgeRepository: BadgeRepository,
    private val userProfileRepository: UserProfileRepository,
    private val dailyUsageSource: DailyUsageSource
) {

    /**
     * Calcula la semana en curso y evalúa la semana anterior una sola vez.
     *
     * Un día cuenta como cumplido si tiene bono de límite o si su uso no pasó del límite de ese día. Si la semana anterior se superó, guarda la insignia *Reto superado* y propone un límite menor.
     *
     * @param uid ID del usuario en Firebase.
     * @param limitMinutes límite diario actual, en minutos (base de la propuesta).
     * @param limitFor límite que regía cada día, en minutos.
     * @return semana en curso, resultado recién evaluado y propuesta pendiente.
     */
    suspend operator fun invoke(
        uid: String,
        limitMinutes: Int,
        limitFor: (LocalDate) -> Int
    ): WeeklyChallengeState {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val accountStart = userProfileRepository.getProfile(uid)
            ?.createdAt
            ?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
            ?: today

        // Días con bono de límite = días que cumplió su límite.
        val bonusDays = badgeRepository.getActivityRecords(uid)
            .filter { it.type == ActivityRecord.TYPE_LIMIT }
            .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
            .toSet()

        // Días ya terminados de esta semana y la anterior sin bono: se revisa
        // el uso directamente (el bono puede estar aún sin guardar).
        val firstDay = maxOf(WeekProgress.weekStartOf(today).minusWeeks(1), accountStart)
        val checkedDays = generateSequence(firstDay) { it.plusDays(1) }
            .takeWhile { it.isBefore(today) }
            .filter { it !in bonusDays }
            .filter { day ->
                val offset = ChronoUnit.DAYS.between(day, today).toInt()
                val minutes = dailyUsageSource.getTotalMinutes(offset)
                val limit = limitFor(day)
                minutes != null && limit > 0 && minutes <= limit
            }
            .toSet()
        val metDays = bonusDays + checkedDays

        val currentWeek = weekProgress(WeekProgress.weekStartOf(today), metDays, accountStart, today)

        // Evaluar la semana anterior (una sola vez).
        val justEvaluated = evaluatePreviousWeek(uid, today, metDays, accountStart, limitMinutes)

        val pending = challengeRepository.getAll(uid)
            .filter { it.hasPendingProposal }
            .maxByOrNull { it.weekId }

        return WeeklyChallengeState(currentWeek, justEvaluated, pending)
    }

    private suspend fun evaluatePreviousWeek(
        uid: String,
        today: LocalDate,
        metDays: Set<LocalDate>,
        accountStart: LocalDate,
        limitMinutes: Int
    ): WeeklyChallengeResult? {
        val previousStart = WeekProgress.weekStartOf(today).minusWeeks(1)

        // La semana terminó antes de crear la cuenta: no hay nada que evaluar.
        if (previousStart.plusDays(6).isBefore(accountStart)) return null

        val progress = weekProgress(previousStart, metDays, accountStart, today)
        if (progress.availableDays == 0) return null

        val proposed = if (progress.passed) {
            proposeLimit(limitMinutes, challengeRepository.getBaselineMinutes(uid))
        } else {
            null
        }

        val result = WeeklyChallengeResult(
            weekId = progress.weekId,
            weekStart = previousStart.toString(),
            daysMet = progress.daysMet,
            requiredDays = progress.requiredDays,
            availableDays = progress.availableDays,
            passed = progress.passed,
            limitMinutes = limitMinutes,
            proposedLimitMinutes = proposed
        )

        val created = challengeRepository.createIfAbsent(uid, result)
        if (!created) return null

        if (result.passed) {
            // Los 7 días cumplidos: además gana "Semana perfecta", que desbloquea al gato (0.13.0).
            val badges = if (progress.daysMet == DAYS_IN_WEEK) {
                setOf(Badge.RETO_SUPERADO, Badge.SEMANA_PERFECTA)
            } else {
                setOf(Badge.RETO_SUPERADO)
            }
            badgeRepository.unlockBadges(uid, badges)
        }
        return result
    }

    /** Constantes y funciones de apoyo de [WeeklyChallengeUseCase]. */
    companion object {
        private const val REDUCTION = 0.95
        private const val FLOOR_OF_BASELINE = 0.70
        private const val MIN_LIMIT_MINUTES = 60
        private const val ROUND_TO = 15
        private const val DAYS_IN_WEEK = 7

        /**
         * Estado de cada día de una semana (lunes a domingo).
         *
         * Días anteriores a la cuenta no cuentan; hoy y los días futuros quedan pendientes, porque el bono de un día se otorga al día siguiente.
         *
         * @param weekStart lunes de la semana.
         * @param metDays días en que se cumplió el límite.
         * @param accountStart día en que se creó la cuenta.
         * @param today día de referencia.
         */
        fun weekProgress(
            weekStart: LocalDate,
            metDays: Set<LocalDate>,
            accountStart: LocalDate,
            today: LocalDate
        ): WeekProgress {
            val days = (0L..6L).map { offset ->
                val day = weekStart.plusDays(offset)
                val status = when {
                    day.isBefore(accountStart) -> ChallengeDayStatus.NOT_COUNTED
                    day in metDays -> ChallengeDayStatus.MET
                    // El bono de un día se da al día siguiente: hoy y lo que viene, pendiente.
                    !day.isBefore(today) -> ChallengeDayStatus.PENDING
                    else -> ChallengeDayStatus.MISSED
                }
                day to status
            }
            return WeekProgress(weekStart, days)
        }

        /**
         * Propone un límite 5 % menor, redondeado a 15 minutos.
         *
         * Nunca baja del 70 % de la línea base ni de 60 minutos.
         *
         * @param currentLimit límite actual, en minutos.
         * @param baselineMinutes línea base de uso; `null` si no hay.
         * @return el nuevo límite, o `null` si ya no se puede bajar más.
         */
        fun proposeLimit(currentLimit: Int, baselineMinutes: Int?): Int? {
            val floor = maxOf(
                MIN_LIMIT_MINUTES,
                baselineMinutes?.let { round15(it * FLOOR_OF_BASELINE) } ?: MIN_LIMIT_MINUTES
            )
            val target = maxOf(round15(currentLimit * REDUCTION), floor)
            return if (target < currentLimit) target else null
        }

        private fun round15(minutes: Double): Int =
            (minutes / ROUND_TO).roundToInt() * ROUND_TO
    }
}