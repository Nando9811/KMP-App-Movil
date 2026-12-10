package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.DailyProgress
import com.mhealt.app.domain.model.PersonalTaskResult
import com.mhealt.app.domain.repository.ProgressRepository

/**
 * Registra una tarea personal que el usuario hizo sin el celular.
 * Valida el título (no vacío, máximo 40 caracteres) antes de guardarla.
 * Los puntos dependen de la dificultad elegida: fácil 5, media 10, difícil 20.
 *
 * @since 0.8.0
 */
class RegisterPersonalTaskUseCase(
    private val progressRepository: ProgressRepository
) {
    /**
     * Registra una tarea personal ya realizada.
     *
     * Quita los espacios de más del título antes de validarlo.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param title nombre escrito por el usuario; no vacío y de máximo [DailyProgress.PERSONAL_TITLE_MAX_LENGTH] caracteres.
     * @param difficulty dificultad elegida; define los puntos.
     * @return puntos sumados, título no válido o límite diario alcanzado.
     */
    suspend operator fun invoke(
        uid: String,
        date: String,
        title: String,
        difficulty: ActivityDifficulty
    ): PersonalTaskResult {
        // Quita espacios de más: "  Salí   a caminar " -> "Salí a caminar"
        val cleanTitle = title.trim().replace(Regex("\\s+"), " ")

        if (cleanTitle.isEmpty() || cleanTitle.length > DailyProgress.PERSONAL_TITLE_MAX_LENGTH) {
            return PersonalTaskResult.InvalidTitle
        }

        return progressRepository.completePersonalTask(uid, date, cleanTitle, difficulty)
    }
}