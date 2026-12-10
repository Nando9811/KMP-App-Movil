package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.repository.ConsentRepository
import kotlin.coroutines.cancellation.CancellationException

/**
 * Da de baja al usuario.
 *
 * Si pide borrar sus datos, se eliminan todos de la base de datos local; si no, se
 * conservan y solo se anota la fecha de la baja. Después la pantalla cierra
 * la sesión, y así la app deja de recoger datos.
 *
 * @since 0.12.0
 */
class WithdrawFromStudyUseCase(
    private val consentRepository: ConsentRepository
) {

    /**
     * @param uid ID del usuario.
     * @param deleteData `true` para borrar todos la analítica de uso.
     * @return `true` si se completó; `false` si falló (por ejemplo, sin internet).
     */
    suspend operator fun invoke(uid: String, deleteData: Boolean): Boolean =
        try {
            if (deleteData) {
                consentRepository.deleteAllData(uid)
            } else {
                consentRepository.saveWithdrawal(uid)
            }
            true
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            false
        }
}
