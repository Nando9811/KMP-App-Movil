package com.mhealt.app.data.repository

import com.mhealt.app.data.local.db.LocalAuthDataSource
import com.mhealt.app.domain.model.AuthUser
import com.mhealt.app.domain.repository.AuthRepository

/**
 * Implementa el contrato AuthRepository.
 * Conecta la capa de dominio con la sesión local
 * mediante LocalAuthDataSource.
 *
 * @since 0.6.0
 */
class AuthRepositoryImpl(
    private val localAuthDataSource: LocalAuthDataSource =
        LocalAuthDataSource()
) : AuthRepository {

    override suspend fun signInWithGoogle(idToken: String): AuthUser {
        return localAuthDataSource.signInWithGoogle(idToken)
    }

    override fun getCurrentUser(): AuthUser? {
        return localAuthDataSource.getCurrentUser()
    }

    override suspend fun signOut() {
        localAuthDataSource.signOut()
    }
}
