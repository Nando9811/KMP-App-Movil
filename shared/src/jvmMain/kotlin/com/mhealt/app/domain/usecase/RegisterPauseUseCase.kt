package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.TaskCompletionResult
import com.mhealt.app.domain.repository.ProgressRepository

/**
 * Registra una pausa saludable completada.
 * Las 3 primeras pausas del día suman puntos según su duración (1, 3 o 5 pts, 0.13.0); las siguientes se guardan sin puntos.
 * Cada pausa se registra una sola vez, aunque se reintente (0.13.0).
 *
 * @since 0.8.0
 */
class RegisterPauseUseCase(
    private val progressRepository: ProgressRepository
) {
    /**
     * Registra una pausa saludable terminada.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param durationMinutes duración de la pausa, en minutos.
     * @param pauseId identificador único de la pausa, creado al empezarla.
     * @return puntos sumados, o el motivo por el que no se sumaron
     *   ([TaskCompletionResult.AlreadyDone] si esa pausa ya estaba guardada).
     */
    suspend operator fun invoke(
        uid: String,
        date: String,
        durationMinutes: Int,
        pauseId: String
    ): TaskCompletionResult =
        progressRepository.completePause(uid, date, durationMinutes, pauseId)
}