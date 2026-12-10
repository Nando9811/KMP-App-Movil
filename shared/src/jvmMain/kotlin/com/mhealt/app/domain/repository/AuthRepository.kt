package com.mhealt.app.domain.repository

import com.mhealt.app.domain.model.AuthUser

/**
 * Define las operaciones de autenticación disponibles
 * en MHealt sin depender directamente de la base de datos local.
 *
 * @since 0.6.0
 */
interface AuthRepository {

    /**
     * Inicia sesión con la cuenta de Google elegida.
     *
     * @param idToken token de acceso (en la versión de prueba, uno fijo).
     * @return el usuario autenticado.
     * @throws Exception si la autenticación falla.
     */
    suspend fun signInWithGoogle(idToken: String): AuthUser

    /**
     * Usuario con sesión activa.
     *
     * @return el usuario, o `null` si no hay sesión.
     */
    fun getCurrentUser(): AuthUser?

    /** Cierra la sesión del usuario. */
    suspend fun signOut()
}
