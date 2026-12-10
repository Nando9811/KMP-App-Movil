package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.TaskCompletionResult
import com.mhealt.app.domain.repository.ProgressRepository

/**
 * Registra una tarea completada y suma sus puntos.
 *
 * @since 0.8.0
 */
class CompleteTaskUseCase(
    private val progressRepository: ProgressRepository
) {
    /**
     * Marca una tarea del día como completada.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param task tarea completada.
     * @return puntos sumados, o el motivo por el que no se sumaron.
     */
    suspend operator fun invoke(uid: String, date: String, task: ActivityTask): TaskCompletionResult =
        progressRepository.completeTask(uid, date, task)
}
