package com.mhealt.app.data.repository

import com.mhealt.app.data.remote.firebase.FirebaseAuthDataSource
import com.mhealt.app.domain.model.AuthUser
import com.mhealt.app.domain.repository.AuthRepository

/**
 * Implementa el contrato AuthRepository.
 * Conecta la capa de dominio con Firebase Authentication
 * mediante FirebaseAuthDataSource.
 *
 * @since 0.6.0
 */
class AuthRepositoryImpl(
    private val firebaseAuthDataSource: FirebaseAuthDataSource =
        FirebaseAuthDataSource()
) : AuthRepository {

    override suspend fun signInWithGoogle(idToken: String): AuthUser {
        return firebaseAuthDataSource.signInWithGoogle(idToken)
    }

    override fun getCurrentUser(): AuthUser? {
        return firebaseAuthDataSource.getCurrentUser()
    }

    override suspend fun signOut() {
        firebaseAuthDataSource.signOut()
    }
}
