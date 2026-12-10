
package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.AuthUser
import com.mhealt.app.domain.repository.AuthRepository

/**
 * Consulta si existe un usuario autenticado en MHealt.
 * Delega la consulta al repositorio de autenticación y devuelve
 * los datos del usuario actual o null si no existe una sesión.
 *
 * @since 0.6.0
 */
class GetCurrentUserUseCase(
    private val authRepository: AuthRepository
) {
    /** Usuario con sesión activa, o `null` si no hay sesión. */
    operator fun invoke(): AuthUser? {
        return authRepository.getCurrentUser()
    }
}
