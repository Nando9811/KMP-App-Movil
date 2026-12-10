package com.mhealt.app.data.repository

import android.content.Context
import com.mhealt.app.data.local.preferences.QuestionnaireLocalStore
import com.mhealt.app.data.local.db.LocalQuestionnaireDataSource
import com.mhealt.app.domain.model.nmpq.Demographics
import com.mhealt.app.domain.model.nmpq.NmpqScore
import com.mhealt.app.domain.model.nmpq.QuestionnaireStatus
import com.mhealt.app.domain.model.nmpq.QuestionnaireType
import com.mhealt.app.domain.repository.QuestionnaireRepository
import com.mhealt.app.sync.QuestionnaireUploadScheduler
import kotlin.coroutines.cancellation.CancellationException

/**
 * Implementa el repositorio del NMP-Q usando la base de datos local.
 *
 * Desde la 0.13.0, si se da un [context], funciona también sin internet:
 * - Al guardar sin conexión, las respuestas quedan en el celular
 *   ([QuestionnaireLocalStore]) y `QuestionnaireUploadWorker` las sube en
 *   cuanto haya internet.
 * - Al consultar el estado sin conexión, usa lo que sabe el celular; así el
 *   cuestionario inicial ya respondido no se vuelve a pedir.
 *
 * @since 0.10.0
 */
class QuestionnaireRepositoryImpl(
    private val context: Context? = null,
    private val dataSource: LocalQuestionnaireDataSource = LocalQuestionnaireDataSource()
) : QuestionnaireRepository {

    override suspend fun getStatus(uid: String): QuestionnaireStatus {
        val appContext = context?.applicationContext
        val remote = try {
            dataSource.getStatus(uid)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            // Sin conexión: lo que sepa el celular; si no sabe nada, se informa el error.
            appContext ?: throw exception
            val initial = QuestionnaireLocalStore.doneAt(appContext, uid, QuestionnaireType.INITIAL)
                ?: throw exception
            return QuestionnaireStatus(
                initialCompletedAt = initial,
                finalCompletedAt = QuestionnaireLocalStore.doneAt(appContext, uid, QuestionnaireType.FINAL)
            )
        }

        if (appContext == null) return remote

        // Se recuerda lo que dice la base de datos local y se suma lo que aún está por subir.
        remote.initialCompletedAt?.let {
            QuestionnaireLocalStore.markDone(appContext, uid, QuestionnaireType.INITIAL, it)
        }
        remote.finalCompletedAt?.let {
            QuestionnaireLocalStore.markDone(appContext, uid, QuestionnaireType.FINAL, it)
        }
        val pending = QuestionnaireLocalStore.getPending(appContext, uid)
        if (pending.isNotEmpty()) QuestionnaireUploadScheduler.uploadWhenOnline(appContext, uid)
        return remote.copy(
            initialCompletedAt = remote.initialCompletedAt
                ?: pending.firstOrNull { it.type == QuestionnaireType.INITIAL }?.answeredAt,
            finalCompletedAt = remote.finalCompletedAt
                ?: pending.firstOrNull { it.type == QuestionnaireType.FINAL }?.answeredAt,
            demographics = remote.demographics
                ?: pending.firstOrNull { it.type == QuestionnaireType.INITIAL }?.demographics
        )
    }

    override suspend fun save(
        uid: String,
        type: QuestionnaireType,
        answers: List<Int>,
        score: NmpqScore,
        demographics: Demographics?
    ): Boolean {
        val appContext = context?.applicationContext
        if (appContext != null &&
            QuestionnaireLocalStore.getPending(appContext, uid).any { it.type == type }
        ) {
            return false
        }

        return try {
            dataSource.save(uid, type, answers, score, demographics).also {
                appContext?.let { ctx ->
                    QuestionnaireLocalStore.markDone(ctx, uid, type, System.currentTimeMillis())
                }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            // Sin conexión: se guarda en el celular y se sube después.
            appContext ?: throw exception
            QuestionnaireLocalStore.savePending(
                appContext,
                uid,
                QuestionnaireLocalStore.Pending(type, answers, demographics, System.currentTimeMillis())
            )
            QuestionnaireUploadScheduler.uploadWhenOnline(appContext, uid)
            true
        }
    }
}
