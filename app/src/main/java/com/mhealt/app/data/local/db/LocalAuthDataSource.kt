package com.mhealt.app.data.local.db

import com.mhealt.app.domain.model.AuthUser

/**
 * Inicio de sesión de la versión de prueba, sin la base de datos local ni Google.
 *
 * Siempre entra con el usuario de prueba de [LocalSession]; el token que
 * recibe se ignora.
 *
 * @since 0.15.0
 */
class LocalAuthDataSource {

    /**
     * Abre la sesión del usuario de prueba.
     *
     * @param idToken se ignora; existe para mantener el mismo contrato que con Google.
     * @return el usuario de prueba.
     */
    @Suppress("UNUSED_PARAMETER")
    fun signInWithGoogle(idToken: String): AuthUser = LocalSession.signIn()

    /** Usuario con sesión abierta, o `null`. */
    fun getCurrentUser(): AuthUser? = LocalSession.currentUser()

    /** Cierra la sesión. */
    fun signOut() = LocalSession.signOut()
}
