package com.mhealt.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mhealt.app.data.memory.InMemoryActivityStore
import com.mhealt.app.data.memory.InMemoryBadgeRepository
import com.mhealt.app.data.memory.InMemoryProgressRepository
import com.mhealt.app.data.memory.InMemoryUserProfileRepository
import com.mhealt.app.data.memory.SimulatedDailyUsageSource
import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.DailyProgress
import com.mhealt.app.domain.model.LevelProgress
import com.mhealt.app.domain.model.PersonalTaskResult
import com.mhealt.app.domain.model.PetMood
import com.mhealt.app.domain.model.StreakInfo
import com.mhealt.app.domain.model.TaskCompletionResult
import com.mhealt.app.domain.model.UserProfile
import com.mhealt.app.domain.model.pet.PetType
import com.mhealt.app.domain.usecase.CheckBadgesUseCase
import com.mhealt.app.domain.usecase.CompleteTaskUseCase
import com.mhealt.app.domain.usecase.GetDailyTasksUseCase
import com.mhealt.app.domain.usecase.GetStreakUseCase
import java.time.LocalDate

/**
 * Estado de la app de escritorio. Usa los mismos casos de uso y reglas que
 * Android (módulo :shared), pero con repositorios en memoria.
 */
class AppState {

    // --- Dependencias (sin base de datos) ---
    private val store = InMemoryActivityStore()
    private val progressRepository = InMemoryProgressRepository(store)
    private val badgeRepository = InMemoryBadgeRepository(store)
    private val profileRepository = InMemoryUserProfileRepository()
    private val usageSource = SimulatedDailyUsageSource()

    private val getDailyTasks = GetDailyTasksUseCase()
    private val completeTaskUseCase = CompleteTaskUseCase(progressRepository)
    private val getStreak = GetStreakUseCase(badgeRepository)
    private val checkBadges = CheckBadgesUseCase(badgeRepository, profileRepository, usageSource)

    val uid = "usuario-local"
    private val today: String get() = LocalDate.now().toString()

    // --- Estado observable por la interfaz ---
    var petType by mutableStateOf(PetType.ERIZO)
    var petName by mutableStateOf(PetType.ERIZO.defaultName)
    var limitMinutes by mutableStateOf(240)
    var usageMinutes by mutableStateOf(usageSource.todayMinutes)
    var tasks by mutableStateOf<List<ActivityTask>>(emptyList())
    var progress by mutableStateOf(DailyProgress(date = LocalDate.now().toString()))
    var level by mutableStateOf(LevelProgress.from(0))
    var streak by mutableStateOf(StreakInfo())
    var earnedBadges by mutableStateOf<Set<Badge>>(emptySet())
    var message by mutableStateOf<String?>(null)

    val mood: PetMood get() = PetMood.fromUsage(usageMinutes, limitMinutes)
    val usageWeek: List<Int> get() = (6 downTo 0).map { usageSource.getTotalMinutes(it) ?: 0 }

    suspend fun start() {
        profileRepository.createProfile(
            UserProfile(uid = uid, name = null, email = null, photoUrl = null, createdAt = System.currentTimeMillis())
        )
        tasks = getDailyTasks(uid, today)
        refresh()
    }

    suspend fun refresh() {
        progress = progressRepository.getDailyProgress(uid, today)
        level = LevelProgress.from(progressRepository.getTotalPoints(uid))
        streak = getStreak(uid)
        val fresh = checkBadges(uid)
        earnedBadges = badgeRepository.getEarnedBadges(uid).map { it.badge }.toSet()
        if (fresh.isNotEmpty()) message = "¡Nueva insignia: ${fresh.joinToString { it.title }}!"
    }

    suspend fun completeTask(task: ActivityTask) {
        message = when (val r = completeTaskUseCase(uid, today, task)) {
            is TaskCompletionResult.Completed ->
                if (r.capReached) "+${r.awardedPoints} puntos. Llegaste al máximo de hoy." else "+${r.awardedPoints} puntos"
            TaskCompletionResult.AlreadyDone -> "Esa tarea ya estaba hecha"
            is TaskCompletionResult.Error -> r.message
        }
        refresh()
    }

    suspend fun pause(minutes: Int) {
        val r = progressRepository.completePause(uid, today, minutes, "pausa-${System.currentTimeMillis()}")
        message = if (r is TaskCompletionResult.Completed && r.pauseLimitReached) {
            "Pausa registrada (ya usaste las pausas con puntos de hoy)"
        } else "Pausa registrada"
        refresh()
    }

    suspend fun breathing() {
        progressRepository.completeBreathing(uid, today, "resp-${System.currentTimeMillis()}")
        message = "Respiración guiada completada"
        refresh()
    }

    suspend fun personalTask(title: String) {
        message = when (progressRepository.completePersonalTask(uid, today, title, ActivityDifficulty.EASY)) {
            is PersonalTaskResult.Registered -> "Tarea personal registrada (+5)"
            PersonalTaskResult.LimitReached -> "Ya registraste ${DailyProgress.MAX_PERSONAL_TASKS} tareas personales hoy"
            PersonalTaskResult.InvalidTitle -> "Escribe un título de 1 a ${DailyProgress.PERSONAL_TITLE_MAX_LENGTH} caracteres"
            PersonalTaskResult.Error -> "No se pudo registrar"
        }
        refresh()
    }

    suspend fun claimLimitBonus() {
        val points = progressRepository.claimLimitBonus(uid, today, limitMinutes, usageMinutes)
        message = if (points != null) "¡Cumpliste tu límite! +$points puntos" else "Aún no se puede reclamar el bono"
        refresh()
    }

    fun updateUsage(minutes: Int) {
        usageMinutes = minutes
        usageSource.todayMinutes = minutes
    }

    fun choosePet(type: PetType) {
        if (petName == petType.defaultName) petName = type.defaultName
        petType = type
    }
}
