package com.mhealt.app.data.memory

import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityRecord
import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.DailyProgress
import com.mhealt.app.domain.model.DailyUsageSummary
import com.mhealt.app.domain.model.EarnedBadge
import com.mhealt.app.domain.model.PersonalTaskResult
import com.mhealt.app.domain.model.ProfileSetup
import com.mhealt.app.domain.model.TaskCompletionResult
import com.mhealt.app.domain.model.UserProfile
import com.mhealt.app.domain.repository.BadgeRepository
import com.mhealt.app.domain.repository.DailyUsageSource
import com.mhealt.app.domain.repository.ProgressRepository
import com.mhealt.app.domain.repository.UserProfileRepository
import java.time.LocalDate
import java.util.UUID

/*
 * Repositorios en memoria: guardan todo mientras la app está abierta y se
 * borran al cerrarla. Reemplazan a la base de datos local mientras no hay base de datos.
 * Para conectar una base de datos después, basta con escribir otra clase que
 * implemente la misma interfaz y pasarla en lugar de estas.
 */

/** Actividades registradas (tareas, pausas, respiraciones…), compartidas por progreso e insignias. */
class InMemoryActivityStore {
    val records = mutableListOf<ActivityRecord>()

    fun add(date: String, type: String, refId: Int, title: String, difficulty: String?, points: Int) {
        records += ActivityRecord(
            id = UUID.randomUUID().toString(),
            date = date,
            type = type,
            refId = refId,
            title = title,
            difficulty = difficulty,
            pointsAwarded = points,
            completedAt = System.currentTimeMillis()
        )
    }
}

/** Puntos del día, tareas completadas, pausas y bono por cumplir el límite. */
class InMemoryProgressRepository(
    private val store: InMemoryActivityStore
) : ProgressRepository {

    private val days = mutableMapOf<String, DailyProgress>()

    private fun day(date: String) = days.getOrPut(date) { DailyProgress(date = date) }

    /** Suma puntos sin pasar del tope diario; devuelve los puntos realmente otorgados. */
    private fun award(date: String, points: Int): Int {
        val current = day(date)
        val awarded = points.coerceAtMost(current.remainingPoints)
        days[date] = current.copy(points = current.points + awarded)
        return awarded
    }

    override suspend fun getTotalPoints(uid: String): Int = days.values.sumOf { it.points }

    override suspend fun getDailyProgress(uid: String, date: String): DailyProgress = day(date)

    override suspend fun completeTask(uid: String, date: String, task: ActivityTask): TaskCompletionResult {
        if (task.id in day(date).completedTaskIds) return TaskCompletionResult.AlreadyDone
        val awarded = award(date, task.points)
        days[date] = day(date).let { it.copy(completedTaskIds = it.completedTaskIds + task.id) }
        store.add(date, ActivityRecord.TYPE_TASK, task.id, task.title, task.difficulty.name, awarded)
        return TaskCompletionResult.Completed(awarded, day(date).isCapReached)
    }

    override suspend fun completePause(
        uid: String,
        date: String,
        durationMinutes: Int,
        pauseId: String
    ): TaskCompletionResult {
        val current = day(date)
        val limitReached = current.pauses >= DailyProgress.MAX_PAID_PAUSES
        val awarded = if (limitReached) 0 else award(date, DailyProgress.pausePointsFor(durationMinutes))
        days[date] = day(date).let { it.copy(pauses = it.pauses + 1) }
        store.add(date, ActivityRecord.TYPE_PAUSE, 0, "Pausa saludable", null, awarded)
        return TaskCompletionResult.Completed(awarded, day(date).isCapReached, pauseLimitReached = limitReached)
    }

    override suspend fun completeBreathing(uid: String, date: String, sessionId: String): TaskCompletionResult {
        val awarded = award(date, DailyProgress.BREATHING_POINTS)
        store.add(date, ActivityRecord.TYPE_BREATHING, 0, "Respiración guiada", null, awarded)
        return TaskCompletionResult.Completed(awarded, day(date).isCapReached)
    }

    override suspend fun saveTaskSwap(uid: String, date: String, taskIds: List<Int>, slot: Int) {
        days[date] = day(date).let { it.copy(taskIds = taskIds, swappedSlots = it.swappedSlots + slot) }
    }

    override suspend fun completePersonalTask(
        uid: String,
        date: String,
        title: String,
        difficulty: ActivityDifficulty
    ): PersonalTaskResult {
        val clean = title.trim()
        if (clean.isEmpty() || clean.length > DailyProgress.PERSONAL_TITLE_MAX_LENGTH) {
            return PersonalTaskResult.InvalidTitle
        }
        if (day(date).remainingPersonalTasks == 0) return PersonalTaskResult.LimitReached
        // Las tareas personales dan puntos fijos, sin importar la dificultad.
        val awarded = award(date, PERSONAL_TASK_POINTS)
        days[date] = day(date).let { it.copy(personalTaskTitles = it.personalTaskTitles + clean) }
        store.add(date, ActivityRecord.TYPE_PERSONAL, 0, clean, null, awarded)
        return PersonalTaskResult.Registered(awarded, day(date).isCapReached)
    }

    override suspend fun claimLimitBonus(
        uid: String,
        date: String,
        limitMinutes: Int,
        usageMinutes: Int
    ): Int? {
        val current = day(date)
        if (current.limitMet || usageMinutes > limitMinutes) return null
        val awarded = award(date, DailyProgress.LIMIT_BONUS_POINTS)
        days[date] = day(date).copy(limitMet = true)
        store.add(date, ActivityRecord.TYPE_LIMIT, 0, "Límite cumplido", null, awarded)
        return awarded
    }

    private companion object {
        const val PERSONAL_TASK_POINTS = 5
    }
}

/** Insignias ganadas y registro de actividades. */
class InMemoryBadgeRepository(
    private val store: InMemoryActivityStore
) : BadgeRepository {

    private val earned = mutableListOf<EarnedBadge>()

    override suspend fun getActivityRecords(uid: String): List<ActivityRecord> = store.records.toList()

    override suspend fun getEarnedBadges(uid: String): List<EarnedBadge> = earned.toList()

    override suspend fun unlockBadges(uid: String, badges: Set<Badge>): List<Badge> {
        val owned = earned.map { it.badge }.toSet()
        val fresh = badges - owned
        fresh.forEach { earned += EarnedBadge(it, System.currentTimeMillis()) }
        return fresh.toList()
    }
}

/** Perfil del usuario local (sin cuenta de Google). */
class InMemoryUserProfileRepository : UserProfileRepository {

    private val profiles = mutableMapOf<String, UserProfile>()
    private val setups = mutableMapOf<String, ProfileSetup>()

    override suspend fun getProfile(uid: String): UserProfile? = profiles[uid]

    override suspend fun createProfile(profile: UserProfile) {
        profiles[profile.uid] = profile
    }

    override suspend fun updatePetName(uid: String, petName: String) {
        profiles[uid]?.let { profiles[uid] = it.copy(petName = petName) }
    }

    override suspend fun getSetup(uid: String): ProfileSetup? = setups[uid]

    override suspend fun saveSetup(uid: String, setup: ProfileSetup) {
        setups[uid] = setup
    }
}

/**
 * Uso del celular simulado. En escritorio no se puede medir el uso del
 * teléfono, así que el valor de hoy lo pone la propia app (por ejemplo, con
 * un control deslizante) y los días anteriores son de ejemplo.
 */
class SimulatedDailyUsageSource(
    var todayMinutes: Int = 150
) : DailyUsageSource {

    private val pastDays = listOf(310, 280, 260, 245, 230, 210, 190)

    override fun getSummary(dayOffset: Int): DailyUsageSummary? {
        val minutes = if (dayOffset == 0) todayMinutes else pastDays.getOrNull(dayOffset - 1) ?: return null
        val date = LocalDate.now().minusDays(dayOffset.toLong()).toString()
        return DailyUsageSummary(
            date = date,
            totalMinutes = minutes,
            screenActivations = minutes / 4,
            minutesByPeriod = mapOf(
                "madrugada" to minutes / 20,
                "manana" to minutes / 4,
                "tarde" to minutes / 3,
                "noche" to minutes - minutes / 20 - minutes / 4 - minutes / 3
            ),
            equilibriaMinutes = 10,
            equilibriaOpens = 4
        )
    }
}
