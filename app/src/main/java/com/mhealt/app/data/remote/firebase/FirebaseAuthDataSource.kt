
package com.mhealt.app.data.remote.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.mhealt.app.domain.model.AuthUser
import kotlinx.coroutines.tasks.await

/**
 * Gestiona la comunicación directa con Firebase Authentication.
 * Convierte los resultados de Firebase en el modelo AuthUser de MHealt.
 *
 * @since 0.6.0
 */
class FirebaseAuthDataSource(
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    /**
     * Inicia sesión en Firebase con el token de Google.
     *
     * @param idToken ID Token obtenido con [com.mhealt.app.data.remote.google.GoogleSignInDataSource].
     * @return el usuario autenticado.
     * @throws Exception si Firebase rechaza el token o no devuelve usuario.
     */
    suspend fun signInWithGoogle(idToken: String): AuthUser {
        val credential = GoogleAuthProvider.getCredential(idToken, null)

        val result = firebaseAuth.signInWithCredential(credential).await()

        val firebaseUser = result.user
            ?: throw IllegalStateException("No se pudo obtener el usuario autenticado.")

        return AuthUser(
            uid = firebaseUser.uid,
            name = firebaseUser.displayName,
            email = firebaseUser.email,
            photoUrl = firebaseUser.photoUrl?.toString()
        )
    }

    /** Usuario de la sesión actual de Firebase, o `null` si no hay sesión. */
    fun getCurrentUser(): AuthUser? {
        val firebaseUser = firebaseAuth.currentUser ?: return null

        return AuthUser(
            uid = firebaseUser.uid,
            name = firebaseUser.displayName,
            email = firebaseUser.email,
            photoUrl = firebaseUser.photoUrl?.toString()
        )
    }

    /** Cierra la sesión de Firebase. */
    fun signOut() {
        firebaseAuth.signOut()
    }
}
