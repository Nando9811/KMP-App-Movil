package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.GoogleAuthResult
import com.mhealt.app.domain.model.UserProfile
import com.mhealt.app.domain.repository.AuthRepository
import com.mhealt.app.domain.repository.UserProfileRepository

/**
 * Aplica las reglas de crear cuenta e iniciar sesión.
 * 1. Autentica con Google en la base de datos local.
 * 2. Revisa si existe el perfil en la base de datos local.
 * 3. Crear cuenta: crea el perfil solo si no existe (sin duplicados).
 *    Iniciar sesión: entra solo si el perfil existe.
 * Si el acceso no corresponde, cierra la sesión para no dejar
 * a nadie autenticado sin perfil.
 *
 * @since 0.6.0
 */
class AuthenticateWithGoogleUseCase(
    private val authRepository: AuthRepository,
    private val userProfileRepository: UserProfileRepository
) {
    /**
     * Inicia sesión con Google y comprueba el perfil.
     *
     * En registro crea el perfil; en inicio de sesión exige que ya exista. Si algo falla, cierra la sesión para no dejarla abierta a medias.
     *
     * @param idToken token de Google; no puede estar vacío.
     * @param isRegistration `true` si viene de *Crear cuenta*, `false` si viene de *Iniciar sesión*.
     * @return éxito, perfil ya existente (registro) o perfil no encontrado (inicio de sesión).
     * @throws IllegalArgumentException si [idToken] está vacío.
     * @throws Exception si falla la autenticación o la lectura del perfil.
     */
    suspend operator fun invoke(
        idToken: String,
        isRegistration: Boolean
    ): GoogleAuthResult {
        require(idToken.isNotBlank()) {
            "El token de Google no puede estar vacío."
        }

        val user = authRepository.signInWithGoogle(idToken)

        try {
            val existingProfile = userProfileRepository.getProfile(user.uid)

            if (isRegistration) {
                if (existingProfile != null) {
                    authRepository.signOut()
                    return GoogleAuthResult.ProfileAlreadyExists(user.email)
                }

                userProfileRepository.createProfile(
                    UserProfile(
                        uid = user.uid,
                        name = user.name,
                        email = user.email,
                        photoUrl = user.photoUrl
                    )
                )
                return GoogleAuthResult.Success(user, isNewProfile = true)
            }

            if (existingProfile == null) {
                authRepository.signOut()
                return GoogleAuthResult.ProfileNotFound(user.email)
            }

            return GoogleAuthResult.Success(user, isNewProfile = false)

        } catch (exception: Exception) {
            // Error al leer o crear el perfil: no se deja la sesión abierta.
            authRepository.signOut()
            throw exception
        }
    }
}