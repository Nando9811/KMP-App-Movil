
package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.repository.AuthRepository

/**
 * Ejecuta el cierre de sesión del usuario.
 * Delega la operación al repositorio de autenticación.
 *
 * @since 0.6.0
 */
class SignOutUseCase(
    private val authRepository: AuthRepository
) {
    /** Cierra la sesión del usuario. */
    suspend operator fun invoke() {
        authRepository.signOut()
    }
}
