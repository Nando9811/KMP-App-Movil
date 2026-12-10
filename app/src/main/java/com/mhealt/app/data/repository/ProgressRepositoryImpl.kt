package com.mhealt.app.data.repository

import com.mhealt.app.data.local.db.LocalProgressDataSource
import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.DailyProgress
import com.mhealt.app.domain.model.PersonalTaskResult
import com.mhealt.app.domain.model.TaskCompletionResult
import com.mhealt.app.domain.repository.ProgressRepository
import kotlin.coroutines.cancellation.CancellationException

/**
 * Implementa [ProgressRepository] con [LocalProgressDataSource].
 *
 * `completeTask`, `completePause` y `completePersonalTask` no lanzan excepciones: un error de la base de datos local se devuelve como resultado `Error`. `saveTaskSwap` y `claimLimitBonus`, en cambio, dejan pasar la excepción, como indica el contrato.
 *
 * @since 0.8.0
 */
class ProgressRepositoryImpl(
    private val dataSource: LocalProgressDataSource = LocalProgressDataSource()
) : ProgressRepository {

    override suspend fun getTotalPoints(uid: String): Int =
        dataSource.getTotalPoints(uid)

    override suspend fun getDailyProgress(uid: String, date: String): DailyProgress =
        dataSource.getDailyProgress(uid, date)

    override suspend fun completeTask(
        uid: String,
        date: String,
        task: ActivityTask
    ): TaskCompletionResult = safeCall { dataSource.completeTask(uid, date, task) }

    override suspend fun completePause(
        uid: String,
        date: String,
        durationMinutes: Int,
        pauseId: String
    ): TaskCompletionResult = safeCall { dataSource.completePause(uid, date, durationMinutes, pauseId) }

    override suspend fun completeBreathing(
        uid: String,
        date: String,
        sessionId: String
    ): TaskCompletionResult = safeCall { dataSource.completeBreathing(uid, date, sessionId) }

    override suspend fun saveTaskSwap(uid: String, date: String, taskIds: List<Int>, slot: Int) {
        dataSource.saveTaskSwap(uid, date, taskIds, slot)
    }

    override suspend fun completePersonalTask(
        uid: String,
        date: String,
        title: String,
        difficulty: ActivityDifficulty
    ): PersonalTaskResult {
        return try {
            dataSource.completePersonalTask(uid, date, title, difficulty)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            PersonalTaskResult.Error
        }
    }

    override suspend fun claimLimitBonus(
        uid: String,
        date: String,
        limitMinutes: Int,
        usageMinutes: Int
    ): Int? = dataSource.claimLimitBonus(uid, date, limitMinutes, usageMinutes)

    // Convierte cualquier error de la base de datos local en un resultado de error.
    private suspend fun safeCall(block: suspend () -> TaskCompletionResult): TaskCompletionResult {
        return try {
            block()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            TaskCompletionResult.Error(exception.message ?: "No se pudo guardar la actividad")
        }
    }
}