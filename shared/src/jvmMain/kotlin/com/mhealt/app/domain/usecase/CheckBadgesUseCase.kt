package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityRecord
import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.WeekProgress
import com.mhealt.app.domain.model.catalog.ActivityCatalog
import com.mhealt.app.domain.repository.BadgeRepository
import com.mhealt.app.domain.repository.DailyUsageSource
import com.mhealt.app.domain.repository.UserProfileRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Revisa qué insignias ya cumplió el usuario y guarda las nuevas.
 * - Las de actividades se calculan con users/{uid}/activities (incluida *Cuerpo y mente*, 0.13.0).
 * - Las de racha usan la mejor racha.
 * - Las de uso (mañana y noche) revisan ayer y anteayer, solo desde la creación de la cuenta.
 * Devuelve las insignias que se ganaron en esta revisión (vacío si no hubo).
 *
 * @since 0.8.0
 */
class CheckBadgesUseCase(
    private val badgeRepository: BadgeRepository,
    private val userProfileRepository: UserProfileRepository,
    private val dailyUsageSource: DailyUsageSource
) {

    /**
     * Revisa qué insignias disponibles cumple el usuario y guarda las nuevas.
     *
     * Usa las actividades registradas, la mejor racha y el uso por franjas de los últimos [DAYS_TO_CHECK] días terminados (sin contar días anteriores a la creación de la cuenta).
     *
     * @param uid ID del usuario en Firebase.
     * @return insignias ganadas en esta revisión, ordenadas por número; vacía si no hay nuevas.
     */
    suspend operator fun invoke(uid: String): List<Badge> {
        val earned = badgeRepository.getEarnedBadges(uid).map { it.badge }.toSet()
        val pending = Badge.entries.filter { it.isAvailable && it !in earned }
        if (pending.isEmpty()) return emptyList()

        val records = badgeRepository.getActivityRecords(uid)
        val reached = mutableSetOf<Badge>()

        // Actividades.
        val tasks = records.filter { it.type == ActivityRecord.TYPE_TASK }
        val catalogTasks = tasks.mapNotNull { ActivityCatalog.getById(it.refId) }

        if (records.any { it.type in FIRST_STEP_TYPES }) reached += Badge.PRIMER_PASO
        if (records.any { it.type == ActivityRecord.TYPE_LIMIT }) reached += Badge.PRIMERA_META
        val guidedBreathings = records.count { it.type == ActivityRecord.TYPE_BREATHING }
        if (catalogTasks.count { it.isBreathing() } + guidedBreathings >= BREATHING_TASKS) reached += Badge.RESPIRA_HONDO
        if (hasBodyAndMindWeek(records)) reached += Badge.CUERPO_Y_MENTE
        if (records.count { it.type == ActivityRecord.TYPE_PAUSE } >= PAUSES) reached += Badge.PAUSA_ACTIVA
        if (tasks.any { it.difficulty == ActivityDifficulty.HARD.name }) reached += Badge.ENFOCADO
        if (catalogTasks.count { it.category.equals(MINDFULNESS, ignoreCase = true) } >= MINDFULNESS_TASKS) {
            reached += Badge.MENTE_EN_CALMA
        }

        // Racha: se usa la mejor racha para no perder el logro si se reinicia.
        val streak = StreakCalculator.calculate(GetStreakUseCase.activeDaysOf(records), LocalDate.now())
        if (streak.best >= WEEK_STREAK) reached += Badge.SEMANA_CONSTANTE
        if (streak.best >= UNSTOPPABLE_STREAK) reached += Badge.IMPARABLE

        // Uso por franjas en días ya terminados.
        if (Badge.MANANA_TRANQUILA in pending || Badge.NOCHE_DESCONECTADA in pending) {
            val accountStart = accountStartDate(uid)

            for (dayOffset in 1..DAYS_TO_CHECK) {
                val summary = dailyUsageSource.getSummary(dayOffset) ?: continue
                if (LocalDate.parse(summary.date).isBefore(accountStart)) continue

                val morning = summary.minutesByPeriod[PERIOD_MORNING] ?: continue
                val night = summary.minutesByPeriod[PERIOD_NIGHT] ?: continue

                if (morning < QUIET_MORNING_MINUTES) reached += Badge.MANANA_TRANQUILA
                if (night == 0) reached += Badge.NOCHE_DESCONECTADA
            }
        }

        val newBadges = reached.filter { it in pending }.toSet()
        if (newBadges.isEmpty()) return emptyList()

        return badgeRepository.unlockBadges(uid, newBadges)
            .sortedBy { it.number }
    }

    private suspend fun accountStartDate(uid: String): LocalDate {
        val zone = ZoneId.systemDefault()
        return userProfileRepository.getProfile(uid)
            ?.createdAt
            ?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
            ?: LocalDate.now(zone)
    }

    /**
     * `true` si hay una semana de lunes a domingo en la que cada día tiene al menos
     * una pausa y una respiración guiada (insignia del perro, 0.13.0).
     */
    private fun hasBodyAndMindWeek(records: List<ActivityRecord>): Boolean {
        fun daysOf(type: String) = records.asSequence()
            .filter { it.type == type }
            .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
            .toSet()
        val bothDays = daysOf(ActivityRecord.TYPE_PAUSE) intersect daysOf(ActivityRecord.TYPE_BREATHING)
        return bothDays
            .groupBy { WeekProgress.weekStartOf(it) }
            .values
            .any { it.size == DAYS_IN_WEEK }
    }

    /** Tarea de respiración: su título o instrucción mencionan "respira". */
    private fun ActivityTask.isBreathing(): Boolean =
        title.contains(BREATHING_WORD, ignoreCase = true) ||
                instruction.contains(BREATHING_WORD, ignoreCase = true)

    private companion object {
        val FIRST_STEP_TYPES = setOf(
            ActivityRecord.TYPE_TASK,
            ActivityRecord.TYPE_PAUSE,
            ActivityRecord.TYPE_BREATHING,
            ActivityRecord.TYPE_PERSONAL
        )

        const val BREATHING_WORD = "respira"
        const val BREATHING_TASKS = 5
        const val PAUSES = 10
        const val MINDFULNESS = "Mindfulness"
        const val MINDFULNESS_TASKS = 10

        /** Racha. */
        const val WEEK_STREAK = 7
        const val UNSTOPPABLE_STREAK = 10
        const val DAYS_IN_WEEK = 7

        /** Franjas que guarda DeviceDailyUsageSource: madrugada 0–6 h, mañana 6–12 h. */
        const val PERIOD_NIGHT = "madrugada"
        const val PERIOD_MORNING = "manana"
        const val QUIET_MORNING_MINUTES = 30
        const val DAYS_TO_CHECK = 2
    }
}