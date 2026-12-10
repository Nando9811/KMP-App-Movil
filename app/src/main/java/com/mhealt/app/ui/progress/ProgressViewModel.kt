package com.mhealt.app.ui.progress

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.BadgeRepositoryImpl
import com.mhealt.app.data.repository.ProgressRepositoryImpl
import com.mhealt.app.data.repository.UserProfileRepositoryImpl
import com.mhealt.app.domain.model.ActivityRecord
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.LevelProgress
import com.mhealt.app.domain.model.PetMood
import com.mhealt.app.domain.model.UserProfile
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.domain.usecase.PetNameResult
import com.mhealt.app.domain.usecase.UpdatePetNameUseCase
import com.mhealt.app.monitoring.service.UsageStatsService
import com.mhealt.app.monitoring.usage.UsagePermissionManager
import com.mhealt.app.data.local.preferences.PetAppearanceStore
import com.mhealt.app.data.local.preferences.GoalPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException

/**
 * Tipo de elemento del historial de actividades.
 *
 * @since 0.8.0
 */
enum class HistoryKind { TASK, PERSONAL, PAUSE, BREATHING, LIMIT, BADGE }

/**
 * Filtros del historial de actividades.
 *
 * @property label texto del botón del filtro.
 * @property kinds tipos de elemento que muestra el filtro.
 * @since 0.8.0
 */
enum class HistoryFilter(val label: String, val kinds: Set<HistoryKind>) {
    /** Todo el historial. */
    ALL("Todo", HistoryKind.entries.toSet()),
    /** Tareas del día y tareas personales. */
    TASKS("Tareas", setOf(HistoryKind.TASK, HistoryKind.PERSONAL)),
    /** Pausas saludables. */
    PAUSES("Pausas", setOf(HistoryKind.PAUSE, HistoryKind.BREATHING)),
    /** Bonos de límite e insignias. */
    REWARDS("Recompensas", setOf(HistoryKind.LIMIT, HistoryKind.BADGE))
}

/**
 * Elemento del historial de actividades.
 *
 * @property id ID único del elemento.
 * @property kind tipo de elemento.
 * @property title título que se muestra.
 * @property subtitle detalle, por ejemplo la dificultad.
 * @since 0.8.0
 */
data class HistoryItem(
    val id: String,
    /** Día al que pertenece, `yyyy-MM-dd`. */
    val date: String,
    val kind: HistoryKind,
    val title: String,
    val subtitle: String,
    /** Puntos ganados; `null` en las insignias. */
    val points: Int?,
    /** Momento en milisegundos, para ordenar dentro del mismo día. */
    val sortTime: Long
)

/**
 * Estado de la pestaña Progreso.
 *
 * @property isLoading `true` mientras se cargan los datos por primera vez.
 * @property loadError `true` si no se pudieron cargar los datos.
 * @since 0.8.0
 */
data class ProgressUiState(
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    /** Nombre del erizo. */
    val petName: String = UserProfile.DEFAULT_PET_NAME,
    /** Ánimo del erizo según el uso de hoy frente al límite. */
    val mood: PetMood = PetMood.NORMAL,
    /** `true` si Android tiene registros de uso de hoy. */
    val hasUsageData: Boolean = false,
    /** Minutos de uso de hoy. */
    val usageMinutes: Int = 0,
    /** Límite diario configurado, en minutos. */
    val dailyLimitMinutes: Int = GoalPreference.DEFAULT_GOAL_MINUTES,
    /** Puntos acumulados en toda la historia. */
    val totalPoints: Int = 0,
    /**
     * Insignias ganadas con la fecha en milisegundos (`null` si aún no tiene fecha del servidor).
     */
    val earnedBadges: Map<Badge, Long?> = emptyMap(),
    /** Historial completo, del más reciente al más antiguo. */
    val history: List<HistoryItem> = emptyList(),
    /** Filtro elegido en el historial. */
    val filter: HistoryFilter = HistoryFilter.ALL,
    /** `true` si el usuario ya le puso nombre a la mascota (0.13.0). */
    val hasCustomPetName: Boolean = false,
    /** `true` si ya puede ponerle nombre (tiene la insignia *Primer paso*; 0.13.0). */
    val canNamePet: Boolean = false,
    /** `true` si está abierta la ventana del nombre (0.13.0). */
    val showPetNameDialog: Boolean = false,
    /** `true` mientras se guarda el nombre (0.13.0). */
    val savingPetName: Boolean = false,
    /** Aviso corto para el usuario, o `null` (0.13.0). */
    val message: String? = null
) {
    /** Nivel actual y avance hacia el siguiente. */
    val level: LevelProgress
        get() = LevelProgress.from(totalPoints)

    /** Historial con el filtro aplicado. */
    val filteredHistory: List<HistoryItem>
        get() = history.filter { it.kind in filter.kinds }
}

/**
 * Estado de la pestaña Progreso.
 * - Mascota: nombre y ánimo del erizo (según el uso frente al límite),
 *   nivel, puntos acumulados e insignias.
 * - Actividades: historial de tareas, pausas, bonos e insignias.
 *
 * @since 0.8.0
 */
class ProgressViewModel(application: Application) : AndroidViewModel(application) {

    private val getCurrentUserUseCase = GetCurrentUserUseCase(AuthRepositoryImpl())
    private val progressRepository = ProgressRepositoryImpl()
    private val userProfileRepository = UserProfileRepositoryImpl()
    private val badgeRepository = BadgeRepositoryImpl()
    private val usageStatsService = UsageStatsService()
    private val goalPreference = GoalPreference(application)
    private val updatePetNameUseCase = UpdatePetNameUseCase(userProfileRepository)

    private val _uiState = MutableStateFlow(ProgressUiState())
    /** Estado actual de Progreso. */
    val uiState: StateFlow<ProgressUiState> = _uiState.asStateFlow()

    /**
     * Cambia el filtro del historial.
     *
     * @param filter filtro elegido.
     */
    fun selectFilter(filter: HistoryFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    /** Abre la ventana para nombrar a la mascota (0.13.0). */
    fun openPetNameDialog() {
        if (_uiState.value.canNamePet) _uiState.update { it.copy(showPetNameDialog = true) }
    }

    /** Cierra la ventana para nombrar a la mascota (0.13.0). */
    fun dismissPetNameDialog() {
        if (!_uiState.value.savingPetName) _uiState.update { it.copy(showPetNameDialog = false) }
    }

    /** Borra el aviso ya mostrado (0.13.0). */
    fun clearMessage() = _uiState.update { it.copy(message = null) }

    /**
     * Guarda el nombre de la mascota y muestra un aviso con el resultado (0.13.0).
     *
     * @param name nombre escrito por el usuario.
     */
    fun savePetName(name: String) {
        val uid = getCurrentUserUseCase()?.uid ?: return
        if (_uiState.value.savingPetName) return
        _uiState.update { it.copy(savingPetName = true) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { updatePetNameUseCase(uid, name) }
            _uiState.update {
                when (result) {
                    is PetNameResult.Saved -> it.copy(
                        savingPetName = false,
                        showPetNameDialog = false,
                        petName = result.name,
                        hasCustomPetName = true,
                        message = "¡Hola, ${result.name}!"
                    )
                    PetNameResult.Invalid -> it.copy(savingPetName = false, message = "Usa de 2 a 15 letras para el nombre.")
                    PetNameResult.Error -> it.copy(
                        savingPetName = false,
                        message = "No se pudo guardar el nombre. Revisa tu conexión."
                    )
                }
            }
        }
    }

    /**
     * Vuelve a leer perfil, puntos, insignias, actividades y el ánimo del erizo. Se llama cada vez que se muestra la pestaña.
     */
    fun refresh() {
        val uid = getCurrentUserUseCase()?.uid ?: return

        viewModelScope.launch {
            refreshMood()

            try {
                val data = withContext(Dispatchers.IO) { loadData(uid) }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = false,
                        petName = data.petName,
                        hasCustomPetName = data.hasCustomPetName,
                        canNamePet = Badge.PRIMER_PASO in data.earnedBadges,
                        totalPoints = data.totalPoints,
                        earnedBadges = data.earnedBadges,
                        history = data.history
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update { it.copy(isLoading = false, loadError = true) }
            }
        }
    }

    // Ánimo del erizo: igual que en Inicio, solo con el uso de hoy frente al límite.
    private suspend fun refreshMood() {
        val context = getApplication<Application>()
        val (limit, minutes, hasData) = withContext(Dispatchers.IO) {
            val limit = goalPreference.getDailyGoalMinutes()
            if (!UsagePermissionManager.hasUsageStatsPermission(context)) {
                return@withContext Triple(limit, 0, false)
            }
            val usage = usageStatsService.getDailyUsage(context)
            Triple(
                limit,
                ((usage?.totalUsageMillis ?: 0L) / 60_000L).toInt(),
                usage?.hasRecords == true
            )
        }
        _uiState.update {
            it.copy(
                dailyLimitMinutes = limit,
                usageMinutes = minutes,
                hasUsageData = hasData,
                mood = if (hasData) PetMood.fromUsage(minutes, limit) else PetMood.CONFUNDIDO
            )
        }
    }

    private data class LoadedData(
        val petName: String,
        val hasCustomPetName: Boolean,
        val totalPoints: Int,
        val earnedBadges: Map<Badge, Long?>,
        val history: List<HistoryItem>
    )

    // Lee perfil, puntos, insignias y actividades al mismo tiempo.
    private suspend fun loadData(uid: String): LoadedData = coroutineScope {
        val profile = async { userProfileRepository.getProfile(uid) }
        val total = async { progressRepository.getTotalPoints(uid) }
        val badges = async { badgeRepository.getEarnedBadges(uid) }
        val records = async { badgeRepository.getActivityRecords(uid) }

        val earned = badges.await()
        val history = (records.await().map { it.toHistoryItem() } +
                earned.map { badge ->
                    val millis = badge.unlockedAt ?: System.currentTimeMillis()
                    HistoryItem(
                        id = "badge_${badge.badge.id}",
                        date = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                            .toString(),
                        kind = HistoryKind.BADGE,
                        title = "Insignia: ${badge.badge.title}",
                        subtitle = "Recompensa · Desbloqueada",
                        points = null,
                        sortTime = millis
                    )
                })
            .sortedWith(compareByDescending<HistoryItem> { it.date }.thenByDescending { it.sortTime })

        profile.await()?.let { PetAppearanceStore.save(getApplication(), it.appearance) }
        LoadedData(
            petName = profile.await()?.displayPetName ?: UserProfile.DEFAULT_PET_NAME,
            hasCustomPetName = profile.await()?.petName != null,
            totalPoints = total.await(),
            earnedBadges = earned.associate { it.badge to it.unlockedAt },
            history = history
        )
    }

    private fun ActivityRecord.toHistoryItem(): HistoryItem {
        val (kind, subtitle) = when (type) {
            ActivityRecord.TYPE_PAUSE -> HistoryKind.PAUSE to "Pausa · Completada"
            ActivityRecord.TYPE_BREATHING -> HistoryKind.BREATHING to "Respiración guiada · Completada"
            ActivityRecord.TYPE_PERSONAL -> HistoryKind.PERSONAL to "Tarea personal · Realizada"
            ActivityRecord.TYPE_LIMIT -> HistoryKind.LIMIT to "Recompensa · Límite cumplido"
            else -> HistoryKind.TASK to "Tarea · ${difficultyLabel(difficulty)}"
        }
        return HistoryItem(
            id = id,
            date = date,
            kind = kind,
            title = title,
            subtitle = subtitle,
            points = pointsAwarded,
            sortTime = completedAt ?: Long.MAX_VALUE
        )
    }

    private fun difficultyLabel(difficulty: String?): String = when (difficulty) {
        "EASY" -> "Fácil"
        "MEDIUM" -> "Media"
        "HARD" -> "Difícil"
        else -> "Realizada"
    }
}