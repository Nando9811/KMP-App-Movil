package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.DailyProgress
import com.mhealt.app.domain.model.TaskSwapResult
import com.mhealt.app.domain.model.catalog.ActivityCatalog
import com.mhealt.app.domain.repository.ProgressRepository
import kotlin.coroutines.cancellation.CancellationException

/**
 * Cambia una tarea del día por otra de la misma dificultad.
 * Reglas:
 * - Cada posición se puede cambiar una sola vez al día.
 * - No se puede cambiar una tarea ya realizada.
 * - La nueva tarea no puede estar ya en la lista ni haberse realizado hoy.
 *
 * @since 0.8.0
 */
class SwapDailyTaskUseCase(
    private val progressRepository: ProgressRepository
) {

    /**
     * Cambia una tarea del día por otra de la misma dificultad.
     *
     * Solo se permite un cambio por posición y no se puede cambiar una tarea ya completada. La nueva tarea no repite ninguna de las del día.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param currentTasks tareas del día que se muestran.
     * @param slot posición de la tarea a cambiar.
     * @param progress progreso del día, con las posiciones ya cambiadas y las tareas completadas.
     * @return la nueva lista, no permitido o error al guardar.
     */
    suspend operator fun invoke(
        uid: String,
        date: String,
        currentTasks: List<ActivityTask>,
        slot: Int,
        progress: DailyProgress
    ): TaskSwapResult {
        val oldTask = currentTasks.getOrNull(slot) ?: return TaskSwapResult.NotAllowed

        if (slot in progress.swappedSlots) return TaskSwapResult.NotAllowed
        if (oldTask.id in progress.completedTaskIds) return TaskSwapResult.NotAllowed

        val usedIds = currentTasks.map { it.id }.toSet() + progress.completedTaskIds
        val newTask = ActivityCatalog.getByDifficulty(oldTask.difficulty)
            .filter { it.id !in usedIds }
            .randomOrNull()
            ?: return TaskSwapResult.NotAllowed

        val newTasks = currentTasks.toMutableList().apply { this[slot] = newTask }

        return try {
            progressRepository.saveTaskSwap(uid, date, newTasks.map { it.id }, slot)
            TaskSwapResult.Swapped(tasks = newTasks, newTask = newTask)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            TaskSwapResult.Error
        }
    }
}