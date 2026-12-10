package com.mhealt.app.sync

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.mhealt.app.data.local.preferences.QuestionnaireLocalStore
import com.mhealt.app.data.local.db.LocalQuestionnaireDataSource
import com.mhealt.app.data.repository.BadgeRepositoryImpl
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.nmpq.NmpqScore
import com.mhealt.app.domain.model.nmpq.QuestionnaireType
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

/**
 * Sube a la base de datos local los cuestionarios NMP-Q que se respondieron sin internet.
 *
 * Solo corre con conexión. Si el cuestionario ya existía en la base de datos local (por
 * ejemplo, respondido antes en otro celular), la copia local se descarta.
 * Al subir el final también da la insignia *Mira cuánto avanzaste*.
 *
 * @since 0.13.0
 */
class QuestionnaireUploadWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val uid = inputData.getString(KEY_UID) ?: return Result.failure()
        val dataSource = LocalQuestionnaireDataSource()

        return try {
            QuestionnaireLocalStore.getPending(applicationContext, uid).forEach { pending ->
                val created = dataSource.save(
                    uid = uid,
                    type = pending.type,
                    answers = pending.answers,
                    score = NmpqScore.from(pending.answers),
                    demographics = pending.demographics,
                    answeredAt = pending.answeredAt
                )
                QuestionnaireLocalStore.removePending(applicationContext, uid, pending.type)
                if (created && pending.type == QuestionnaireType.FINAL) {
                    runCatching {
                        BadgeRepositoryImpl().unlockBadges(uid, setOf(Badge.MIRA_CUANTO_AVANZASTE))
                    }
                }
            }
            Result.success()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e(TAG, "No se pudo subir el cuestionario guardado en el celular", exception)
            // Las respuestas siguen en el celular; se reintenta más tarde.
            Result.retry()
        }
    }

    private companion object {
        const val TAG = "MHEALT_NMPQ_UPLOAD"
    }
}

/**
 * Programa la subida de los cuestionarios guardados en el celular.
 *
 * @since 0.13.0
 */
object QuestionnaireUploadScheduler {

    internal const val KEY_UID = "uid"

    /**
     * Sube los cuestionarios pendientes de la cuenta en cuanto haya internet.
     *
     * @param context contexto de la app.
     * @param uid cuenta dueña de los cuestionarios.
     */
    fun uploadWhenOnline(context: Context, uid: String) {
        val request = OneTimeWorkRequestBuilder<QuestionnaireUploadWorker>()
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .setInputData(workDataOf(KEY_UID to uid))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "mhealt_nmpq_upload_$uid",
            ExistingWorkPolicy.KEEP,
            request
        )
    }
}

private const val KEY_UID = QuestionnaireUploadScheduler.KEY_UID
