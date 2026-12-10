package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.TaskCompletionResult
import com.mhealt.app.domain.repository.ProgressRepository

/**
 * Registra una respiración guiada completada.
 * La primera del día suma 5 puntos; las siguientes se guardan sin puntos (cuentan para la insignia del perro).
 *
 * @since 0.13.0
 */
class RegisterBreathingUseCase(
    private val progressRepository: ProgressRepository
) {
    /**
     * Registra el ejercicio terminado.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param sessionId identificador único del ejercicio, creado al empezarlo.
     * @return puntos sumados, o el motivo por el que no se sumaron.
     */
    suspend operator fun invoke(uid: String, date: String, sessionId: String): TaskCompletionResult =
        progressRepository.completeBreathing(uid, date, sessionId)
}
