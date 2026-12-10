package com.mhealt.app.domain.model

/**
 * Resultado del acceso con Google según el modo elegido en la bienvenida:
 * crear cuenta o iniciar sesión.
 *
 * Lo devuelve `AuthenticateWithGoogleUseCase`.
 *
 * @since 0.6.0
 */
sealed interface GoogleAuthResult {

    /**
     * Acceso correcto; la sesión queda iniciada.
     *
     * @property user Usuario autenticado.
     * @property isNewProfile true si el perfil se acaba de crear (modo crear cuenta).
     */
    data class Success(
        val user: AuthUser,
        val isNewProfile: Boolean
    ) : GoogleAuthResult

    /**
     * Se eligió crear cuenta, pero la cuenta de Google ya tiene un perfil.
     * La sesión se cierra.
     *
     * @property email Correo de la cuenta, para mostrarlo en el mensaje.
     */
    data class ProfileAlreadyExists(val email: String?) : GoogleAuthResult

    /**
     * Se eligió iniciar sesión, pero la cuenta de Google no tiene perfil.
     * La sesión se cierra.
     *
     * @property email Correo de la cuenta, para mostrarlo en el mensaje.
     */
    data class ProfileNotFound(val email: String?) : GoogleAuthResult
}