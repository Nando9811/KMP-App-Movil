package com.mhealt.app.domain.repository

import com.mhealt.app.domain.model.ProfileSetup
import com.mhealt.app.domain.model.UserProfile

/**
 * Define las operaciones sobre el perfil del usuario
 * sin depender directamente de Firestore.
 *
 * @since 0.6.0
 */
interface UserProfileRepository {

    /**
     * Perfil del usuario.
     *
     * @param uid ID del usuario en Firebase.
     * @return el perfil, o `null` si todavía no existe.
     */
    suspend fun getProfile(uid: String): UserProfile?

    /**
     * Crea el perfil del usuario.
     *
     * @param profile perfil con los datos de Google.
     */
    suspend fun createProfile(profile: UserProfile)

    /**
     * Guarda el nombre del erizo.
     *
     * @param uid ID del usuario en Firebase.
     * @param petName nombre ya validado.
     * @throws Exception si no se pudo guardar.
     */
    suspend fun updatePetName(uid: String, petName: String)

    /**
     * Datos iniciales del usuario.
     *
     * @param uid ID del usuario en Firebase.
     * @return los datos, o `null` si todavía no los llenó.
     * @since 0.13.0
     */
    suspend fun getSetup(uid: String): ProfileSetup?

    /**
     * Guarda los datos iniciales del usuario.
     *
     * @param uid ID del usuario en Firebase.
     * @param setup datos ya validados.
     * @throws Exception si no se pudo guardar.
     * @since 0.13.0
     */
    suspend fun saveSetup(uid: String, setup: ProfileSetup)
}