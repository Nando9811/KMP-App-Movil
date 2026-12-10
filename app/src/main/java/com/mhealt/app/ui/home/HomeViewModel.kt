package com.mhealt.app.ui.home

import com.mhealt.app.data.local.preferences.PetAppearanceStore
import com.mhealt.app.data.local.preferences.ProfileSetupPreference
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.BadgeRepositoryImpl
import com.mhealt.app.data.repository.ProgressRepositoryImpl
import com.mhealt.app.data.repository.UserProfileRepositoryImpl
import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.DailyProgress
import com.mhealt.app.domain.model.LimitBonus
import com.mhealt.app.domain.model.PersonalTaskResult
import com.mhealt.app.domain.model.PetMood
import com.mhealt.app.domain.model.TaskCompletionResult
import com.mhealt.app.domain.model.TaskSwapResult
import com.mhealt.app.domain.model.UserProfile
import com.mhealt.app.domain.usecase.CheckBadgesUseCase
import com.mhealt.app.domain.usecase.ClaimLimitBonusUseCase
import com.mhealt.app.domain.usecase.CompleteTaskUseCase
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.domain.usecase.GetDailyTasksUseCase
import com.mhealt.app.domain.usecase.PetNameResult
import com.mhealt.app.domain.usecase.RegisterPersonalTaskUseCase
import com.mhealt.app.domain.usecase.SwapDailyTaskUseCase
import com.mhealt.app.domain.usecase.UpdatePetNameUseCase
import com.mhealt.app.data.device.DeviceDailyUsageSource
import com.mhealt.app.monitoring.service.UsageStatsService
import com.mhealt.app.monitoring.usage.UsagePermissionManager
import com.mhealt.app.data.local.preferences.GoalPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

/**
 * Estado de la pantalla de Inicio.
 *
 * @property userName nombre corto del usuario para el saludo.
 * @property isLoading `true` mientras se carga el uso de hoy por primera vez.
 * @since 0.2.0
 */
data class HomeUiState(
    val userName: String = "Usuario",
    val isLoading: Boolean = true,
    /** `false` si falta el acceso a datos de uso. */
    val hasPermission: Boolean = true,
    /** `true` si Android tiene registros de uso de hoy. */
    val hasUsageData: Boolean = false,
    /** `true` si no se pudo leer el uso de hoy. */
    val loadError: Boolean = false,
    /** Minutos de uso de hoy. */
    val usageMinutes: Int = 0,
    /** Límite diario configurado, en minutos. */
    val dailyLimitMinutes: Int = GoalPreference.DEFAULT_GOAL_MINUTES,
    /** Ánimo del erizo según el uso de hoy frente al límite. */
    val mood: PetMood = PetMood.NORMAL,
    /** Nombre del erizo. */
    val petName: String = UserProfile.DEFAULT_PET_NAME,
    /** `true` si el usuario ya le puso nombre al erizo. */
    val hasCustomPetName: Boolean = false,
    /** `true` si ya puede ponerle nombre (tiene la insignia *Primer paso*). */
    val canNamePet: Boolean = false,
    /** `true` si está abierta la ventana para nombrar al erizo. */
    val showPetNameDialog: Boolean = false,
    /** `true` si el nombre se acaba de desbloquear; la ventana lo celebra. */
    val petNameUnlockedNow: Boolean = false,
    /** `true` mientras se guarda el nombre del erizo. */
    val savingPetName: Boolean = false,
    /** Puntos acumulados en toda la historia. */
    val totalPoints: Int = 0,
    /** Puntos ganados hoy (máximo 100). */
    val todayPoints: Int = 0,
    /** Tareas del día, en orden de posición. */
    val dailyTasks: List<ActivityTask> = emptyList(),
    /** IDs de las tareas del día ya completadas. */
    val completedTaskIds: Set<Int> = emptySet(),
    /** Posiciones de tareas que ya se cambiaron hoy. */
    val swappedSlots: Set<Int> = emptySet(),
    /** ID de la tarea que se está guardando, o `null`. */
    val savingTaskId: Int? = null,
    /** Posición de la tarea que se está cambiando, o `null`. */
    val swappingSlot: Int? = null,
    /** Títulos de las tareas personales registradas hoy. */
    val personalTaskTitles: List<String> = emptyList(),
    /** `true` si está abierta la ventana de tarea personal. */
    val showPersonalDialog: Boolean = false,
    /** `true` mientras se guarda una tarea personal. */
    val savingPersonal: Boolean = false,
    /** `true` si no se pudo cargar el progreso del día. */
    val progressError: Boolean = false,
    /** Mensaje corto para mostrar una vez (snackbar), o `null`. */
    val message: String? = null
) {
    /** Fracción del límite usada hoy; puede ser mayor que 1. */
    val usageRatio: Float
        get() = if (dailyLimitMinutes > 0) usageMinutes.toFloat() / dailyLimitMinutes else 0f

    /**
     * `true` mientras se guarda algo; mientras tanto no se permite otra acción sobre las actividades.
     */
    val isBusy: Boolean
        get() = savingTaskId != null || swappingSlot != null || savingPersonal
}

/**
 * Estado de la pantalla de Inicio.
 * - Saludo con el nombre del usuario autenticado con Google.
 * - Ánimo del erizo según el uso real de hoy frente al límite diario.
 * - Puntos de hoy y tareas del día: máximo 100 puntos por día, sin duplicados.
 * - Cada tarea se puede cambiar una vez por otra de la misma dificultad.
 * - Tareas personales: máximo 3 al día, 5 puntos cada una.
 * - Bono de +20 pts por cada día terminado dentro del límite diario.
 * - Insignias: se revisan al abrir Inicio y después de cada actividad.
 * - Nombre del erizo: se desbloquea con la insignia "Primer paso".
 *
 * @since 0.2.0
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val getCurrentUserUseCase = GetCurrentUserUseCase(AuthRepositoryImpl())
    private val progressRepository = ProgressRepositoryImpl()
    private val userProfileRepository = UserProfileRepositoryImpl()
    private val badgeRepository = BadgeRepositoryImpl()
    private val dailyUsageSource = DeviceDailyUsageSource(application)
    private val getDailyTasksUseCase = GetDailyTasksUseCase()
    private val completeTaskUseCase = CompleteTaskUseCase(progressRepository)
    private val swapDailyTaskUseCase = SwapDailyTaskUseCase(progressRepository)
    private val registerPersonalTaskUseCase = RegisterPersonalTaskUseCase(progressRepository)
    private val updatePetNameUseCase = UpdatePetNameUseCase(userProfileRepository)
    private val claimLimitBonusUseCase = ClaimLimitBonusUseCase(
        progressRepository = progressRepository,
        userProfileRepository = userProfileRepository,
        dailyUsageSource = dailyUsageSource
    )
    private val checkBadgesUseCase = CheckBadgesUseCase(
        badgeRepository = badgeRepository,
        userProfileRepository = userProfileRepository,
        dailyUsageSource = dailyUsageSource
    )
    private val usageStatsService = UsageStatsService()
    private val goalPreference = GoalPreference(application)

    // Día en que ya se revisó el bono de límite (para hacerlo una vez al día).
    private var lastBonusCheckDate: String? = null

    private val _uiState = MutableStateFlow(
        HomeUiState(
            // El nombre de los datos iniciales (0.13.0); si no está, el primero de la cuenta de Google.
            userName = getCurrentUserUseCase()?.let { user ->
                ProfileSetupPreference.get(application, user.uid)?.preferredName?.takeIf { it.isNotBlank() }
                    ?: firstNameOf(user.name)
            } ?: firstNameOf(null)
        )
    )

    /** Estado actual de Inicio. */
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private fun today(): String = LocalDate.now().toString()

    /**
     * Vuelve a leer el uso de hoy y el progreso; se llama al abrir o volver a Inicio.
     *
     * También revisa una vez al día el bono por cumplir el límite y las insignias nuevas.
     */
    fun refresh() {
        refreshUsage()
        refreshProgress()
    }

    private fun refreshUsage() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val newState = withContext(Dispatchers.IO) {
                    val limit = goalPreference.getDailyGoalMinutes()

                    if (!UsagePermissionManager.hasUsageStatsPermission(context)) {
                        return@withContext _uiState.value.copy(
                            isLoading = false,
                            hasPermission = false,
                            hasUsageData = false,
                            loadError = false,
                            dailyLimitMinutes = limit,
                            mood = PetMood.CONFUNDIDO
                        )
                    }

                    val usage = usageStatsService.getDailyUsage(context)
                    val minutes = ((usage?.totalUsageMillis ?: 0L) / 60_000L).toInt()
                    val hasData = usage?.hasRecords == true

                    _uiState.value.copy(
                        isLoading = false,
                        hasPermission = true,
                        hasUsageData = hasData,
                        loadError = usage == null,
                        usageMinutes = minutes,
                        dailyLimitMinutes = limit,
                        // Sin datos no es 0 minutos: el erizo se confunde (0.13.0).
                        mood = if (hasData) PetMood.fromUsage(minutes, limit) else PetMood.CONFUNDIDO
                    )
                }
                // Solo se actualizan los campos de uso, para no pisar el progreso.
                _uiState.update {
                    it.copy(
                        isLoading = newState.isLoading,
                        hasPermission = newState.hasPermission,
                        hasUsageData = newState.hasUsageData,
                        loadError = newState.loadError,
                        usageMinutes = newState.usageMinutes,
                        dailyLimitMinutes = newState.dailyLimitMinutes,
                        mood = newState.mood
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, loadError = true, mood = PetMood.CONFUNDIDO)
                }
            }
        }
    }

    private fun refreshProgress() {
        val uid = getCurrentUserUseCase()?.uid ?: return
        val date = today()

        // Mientras carga Firestore se muestran las tareas automáticas del día,
        // así se ven aunque no haya conexión.
        if (_uiState.value.dailyTasks.isEmpty()) {
            _uiState.update { it.copy(dailyTasks = getDailyTasksUseCase(uid, date)) }
        }

        viewModelScope.launch {
            // 1. Bono de límite de días anteriores (una vez al día).
            val bonuses = checkLimitBonus(uid, date)

            // 2. Progreso de hoy y total (ya incluye el bono si hubo).
            try {
                val (progress, total) = withContext(Dispatchers.IO) {
                    progressRepository.getDailyProgress(uid, date) to
                            progressRepository.getTotalPoints(uid)
                }
                _uiState.update {
                    it.copy(
                        // Si hubo cambios de tarea, se usa la lista guardada.
                        dailyTasks = getDailyTasksUseCase(uid, date, progress.taskIds),
                        todayPoints = progress.points,
                        completedTaskIds = progress.completedTaskIds,
                        swappedSlots = progress.swappedSlots,
                        personalTaskTitles = progress.personalTaskTitles,
                        totalPoints = total,
                        progressError = false,
                        message = bonusMessage(bonuses) ?: it.message
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update { it.copy(progressError = true) }
            }

            // 3. Nombre del erizo y si ya se puede cambiar.
            loadPetName(uid)

            // 4. Insignias (incluye las pausas hechas en otras pantallas).
            checkBadges(uid)
        }
    }

    // Lee el nombre del erizo y si "Primer paso" ya está ganada.
    private suspend fun loadPetName(uid: String) {
        try {
            val (profile, earned) = withContext(Dispatchers.IO) {
                userProfileRepository.getProfile(uid) to
                        badgeRepository.getEarnedBadges(uid).map { it.badge }
            }
            val customName = profile?.petName
            // La apariencia de la mascota sigue a la cuenta, también en otro teléfono (0.13.0).
            profile?.let { PetAppearanceStore.save(getApplication(), it.appearance) }
            _uiState.update {
                it.copy(
                    petName = profile?.displayPetName ?: UserProfile.DEFAULT_PET_NAME,
                    hasCustomPetName = customName != null,
                    canNamePet = Badge.PRIMER_PASO in earned
                )
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e(TAG, "No se pudo cargar el nombre del erizo", exception)
        }
    }

    // Revisa y otorga el bono por cumplir el límite. Si falla, se reintenta
    // la próxima vez que se abra Inicio.
    private suspend fun checkLimitBonus(uid: String, date: String): List<LimitBonus> {
        if (lastBonusCheckDate == date) return emptyList()

        return try {
            val bonuses = withContext(Dispatchers.IO) {
                claimLimitBonusUseCase(uid, goalPreference::limitFor)
            }
            lastBonusCheckDate = date
            bonuses
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e(TAG, "No se pudo revisar el bono de límite diario", exception)
            emptyList()
        }
    }

    // Revisa insignias nuevas y, si hay, muestra el aviso.
    // Si se ganó "Primer paso", se desbloquea el nombre del erizo.
    // Un error aquí no afecta el resto de la pantalla.
    private suspend fun checkBadges(uid: String) {
        try {
            val newBadges = withContext(Dispatchers.IO) { checkBadgesUseCase(uid) }
            val unlocksName = Badge.PRIMER_PASO in newBadges

            _uiState.update {
                it.copy(
                    message = badgeMessage(newBadges) ?: it.message,
                    canNamePet = it.canNamePet || unlocksName,
                    // La ventana se abre sola solo si todavía no tiene nombre.
                    showPetNameDialog = it.showPetNameDialog || (unlocksName && !it.hasCustomPetName),
                    petNameUnlockedNow = it.petNameUnlockedNow || unlocksName
                )
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e(TAG, "No se pudieron revisar las insignias", exception)
        }
    }

    /** Abre la ventana para nombrar al erizo. */
    fun openPetNameDialog() {
        if (!_uiState.value.canNamePet) return
        _uiState.update { it.copy(showPetNameDialog = true, petNameUnlockedNow = false) }
    }

    /** Cierra la ventana para nombrar al erizo. */
    fun dismissPetNameDialog() {
        if (_uiState.value.savingPetName) return
        _uiState.update { it.copy(showPetNameDialog = false, petNameUnlockedNow = false) }
    }

    /**
     * Guarda el nombre del erizo y muestra un mensaje con el resultado.
     *
     * No hace nada si no hay sesión o ya se está guardando.
     *
     * @param name nombre escrito por el usuario; se valida en [com.mhealt.app.domain.usecase.UpdatePetNameUseCase].
     */
    fun savePetName(name: String) {
        val uid = getCurrentUserUseCase()?.uid ?: return
        if (_uiState.value.savingPetName) return

        _uiState.update { it.copy(savingPetName = true) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { updatePetNameUseCase(uid, name) }

            _uiState.update { current ->
                when (result) {
                    is PetNameResult.Saved -> current.copy(
                        savingPetName = false,
                        showPetNameDialog = false,
                        petNameUnlockedNow = false,
                        petName = result.name,
                        hasCustomPetName = true,
                        message = "¡Hola, ${result.name}! 🦔"
                    )

                    PetNameResult.Invalid -> current.copy(
                        savingPetName = false,
                        message = "Usa de 2 a 15 letras para el nombre."
                    )

                    PetNameResult.Error -> current.copy(
                        savingPetName = false,
                        message = "No se pudo guardar el nombre. Revisa tu conexión."
                    )
                }
            }
        }
    }

    /**
     * Marca una tarea del día como realizada, suma sus puntos y revisa insignias.
     *
     * No hace nada si no hay sesión, si hay otra acción en curso o si la tarea ya estaba completada.
     *
     * @param task tarea realizada.
     */
    fun completeTask(task: ActivityTask) {
        val uid = getCurrentUserUseCase()?.uid ?: return
        val state = _uiState.value
        if (state.isBusy || task.id in state.completedTaskIds) return

        _uiState.update { it.copy(savingTaskId = task.id) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                completeTaskUseCase(uid, today(), task)
            }

            _uiState.update { current ->
                when (result) {
                    is TaskCompletionResult.Completed -> current.copy(
                        savingTaskId = null,
                        completedTaskIds = current.completedTaskIds + task.id,
                        todayPoints = (current.todayPoints + result.awardedPoints)
                            .coerceAtMost(DailyProgress.MAX_DAILY_POINTS),
                        totalPoints = current.totalPoints + result.awardedPoints,
                        message = pointsMessage(result.awardedPoints, result.capReached, "¡Bien hecho!")
                    )

                    TaskCompletionResult.AlreadyDone -> current.copy(
                        savingTaskId = null,
                        completedTaskIds = current.completedTaskIds + task.id,
                        message = "Esta tarea ya estaba registrada hoy."
                    )

                    is TaskCompletionResult.Error -> current.copy(
                        savingTaskId = null,
                        message = "No se pudo guardar. Revisa tu conexión e inténtalo de nuevo."
                    )
                }
            }

            if (result is TaskCompletionResult.Completed) checkBadges(uid)
        }
    }

    /**
     * Cambia la tarea de una posición por otra de la misma dificultad.
     *
     * Cada posición se puede cambiar una vez al día y no si la tarea ya está completada.
     *
     * @param slot posición de la tarea (0 a 4).
     */
    fun swapTask(slot: Int) {
        val uid = getCurrentUserUseCase()?.uid ?: return
        val state = _uiState.value
        if (state.isBusy || slot in state.swappedSlots) return

        _uiState.update { it.copy(swappingSlot = slot) }

        viewModelScope.launch {
            val date = today()
            val progress = DailyProgress(
                date = date,
                points = state.todayPoints,
                completedTaskIds = state.completedTaskIds,
                swappedSlots = state.swappedSlots
            )

            val result = withContext(Dispatchers.IO) {
                swapDailyTaskUseCase(uid, date, state.dailyTasks, slot, progress)
            }

            _uiState.update { current ->
                when (result) {
                    is TaskSwapResult.Swapped -> current.copy(
                        swappingSlot = null,
                        dailyTasks = result.tasks,
                        swappedSlots = current.swappedSlots + slot,
                        message = "Nueva tarea: ${result.newTask.title}"
                    )

                    TaskSwapResult.NotAllowed -> current.copy(
                        swappingSlot = null,
                        message = "Esta tarea ya no se puede cambiar hoy."
                    )

                    TaskSwapResult.Error -> current.copy(
                        swappingSlot = null,
                        message = "No se pudo cambiar la tarea. Revisa tu conexión."
                    )
                }
            }
        }
    }

    /** Abre la ventana para registrar una tarea personal. */
    fun openPersonalDialog() {
        val state = _uiState.value
        if (state.isBusy || state.personalTaskTitles.size >= DailyProgress.MAX_PERSONAL_TASKS) return
        _uiState.update { it.copy(showPersonalDialog = true) }
    }

    /** Cierra la ventana de tarea personal. */
    fun dismissPersonalDialog() {
        if (_uiState.value.savingPersonal) return
        _uiState.update { it.copy(showPersonalDialog = false) }
    }

    /**
     * Registra una tarea personal, suma sus puntos y revisa insignias.
     *
     * @param title nombre escrito por el usuario.
     * @param difficulty dificultad elegida; define los puntos.
     */
    fun registerPersonalTask(title: String, difficulty: ActivityDifficulty) {
        val uid = getCurrentUserUseCase()?.uid ?: return
        if (_uiState.value.savingPersonal) return

        _uiState.update { it.copy(savingPersonal = true) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                registerPersonalTaskUseCase(uid, today(), title, difficulty)
            }

            _uiState.update { current ->
                when (result) {
                    is PersonalTaskResult.Registered -> current.copy(
                        savingPersonal = false,
                        showPersonalDialog = false,
                        personalTaskTitles = current.personalTaskTitles +
                                title.trim().replace(Regex("\\s+"), " "),
                        todayPoints = (current.todayPoints + result.awardedPoints)
                            .coerceAtMost(DailyProgress.MAX_DAILY_POINTS),
                        totalPoints = current.totalPoints + result.awardedPoints,
                        message = pointsMessage(
                            result.awardedPoints,
                            result.capReached,
                            "por tu tarea personal."
                        )
                    )

                    PersonalTaskResult.LimitReached -> current.copy(
                        savingPersonal = false,
                        showPersonalDialog = false,
                        message = "Ya registraste ${DailyProgress.MAX_PERSONAL_TASKS} tareas personales hoy."
                    )

                    PersonalTaskResult.InvalidTitle -> current.copy(
                        savingPersonal = false,
                        message = "Escribe qué hiciste (máximo ${DailyProgress.PERSONAL_TITLE_MAX_LENGTH} caracteres)."
                    )

                    PersonalTaskResult.Error -> current.copy(
                        savingPersonal = false,
                        message = "No se pudo guardar. Revisa tu conexión e inténtalo de nuevo."
                    )
                }
            }

            if (result is PersonalTaskResult.Registered) checkBadges(uid)
        }
    }

    /** La pantalla avisa que ya mostró [HomeUiState.message]; se borra para no repetirlo. */
    fun messageShown() {
        _uiState.update { it.copy(message = null) }
    }

    // Mensaje común al ganar puntos con cualquier actividad.
    private fun pointsMessage(awarded: Int, capReached: Boolean, ending: String): String = when {
        awarded == 0 ->
            "Registrado. Ya llegaste a los ${DailyProgress.MAX_DAILY_POINTS} puntos de hoy."
        capReached -> "¡+$awarded pts! Llegaste al máximo de hoy."
        else -> "¡+$awarded pts! $ending"
    }

    // Mensaje del bono por cumplir el límite (null si no hubo bono nuevo).
    private fun bonusMessage(bonuses: List<LimitBonus>): String? {
        if (bonuses.isEmpty()) return null

        val points = bonuses.sumOf { it.awardedPoints }
        val pointsText = if (points > 0) " +$points pts" else ""

        if (bonuses.size > 1) {
            return "¡Cumpliste tu límite diario ${bonuses.size} días!$pointsText"
        }

        val bonusDate = LocalDate.parse(bonuses.first().date)
        val yesterday = LocalDate.now().minusDays(1)

        return if (bonusDate == yesterday) {
            "¡Ayer cumpliste tu límite diario!$pointsText"
        } else {
            val day = bonusDate.format(DateTimeFormatter.ofPattern("d 'de' MMMM", Locale("es", "CO")))
            "¡Cumpliste tu límite diario el $day!$pointsText"
        }
    }

    // Mensaje de insignias nuevas (null si no hubo).
    private fun badgeMessage(badges: List<Badge>): String? = when {
        badges.isEmpty() -> null
        badges.size == 1 -> "🏅 ¡Nueva insignia: ${badges.first().title}!"
        else -> "🏅 ¡${badges.size} insignias nuevas: ${badges.joinToString { it.title }}!"
    }

    private companion object {
        const val TAG = "MHEALT_HOME"
    }
}

// "ANA LUCIA PEREZ GOMEZ"       -> "Ana"
// "Ana Lucía Pérez"            -> "Ana"
// null o vacío                 -> "Usuario"
private fun firstNameOf(fullName: String?): String {
    val first = fullName
        ?.trim()
        ?.split(" ")
        ?.firstOrNull { it.isNotBlank() }
        ?: return "Usuario"

    // Si el nombre viene todo en mayúsculas, se muestra como nombre propio.
    return if (first == first.uppercase()) {
        first.lowercase().replaceFirstChar { it.titlecase() }
    } else {
        first
    }
}