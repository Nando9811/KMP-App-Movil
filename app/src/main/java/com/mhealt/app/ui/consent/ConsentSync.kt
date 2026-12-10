package com.mhealt.app.ui.consent

import android.content.Context
import com.mhealt.app.data.local.preferences.ConsentPreference
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.ConsentRepositoryImpl
import com.mhealt.app.domain.repository.AuthRepository
import com.mhealt.app.domain.repository.ConsentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * Sube a la base de datos local la aceptación del consentimiento guardada en el celular.
 *
 * El consentimiento se acepta antes de iniciar sesión, así que se sube al
 * entrar a la app. Si falla (por ejemplo, sin internet), se intenta de nuevo
 * la próxima vez que se abra la app.
 *
 * @since 0.12.0
 */
object ConsentSync {

    /**
     * Sube la aceptación si hay sesión y todavía no se subió para ese usuario.
     *
     * @param context contexto de la app.
     */
    suspend fun syncIfNeeded(
        context: Context,
        authRepository: AuthRepository = AuthRepositoryImpl(),
        consentRepository: ConsentRepository = ConsentRepositoryImpl()
    ) {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        val version = ConsentPreference.acceptedVersion(context) ?: return
        val acceptedAt = ConsentPreference.acceptedAt(context) ?: return
        if (ConsentPreference.isSyncedFor(context, uid)) return

        try {
            withContext(Dispatchers.IO) {
                consentRepository.saveAcceptance(uid, version, acceptedAt)
            }
            ConsentPreference.markSynced(context, uid)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            // Se reintenta la próxima vez que se abra la app.
        }
    }
}
