package com.mhealt.app.domain.model

import com.mhealt.app.domain.model.pet.PetAppearance

/**
 * Perfil de un usuario registrado.
 *
 * Se guarda en `users/{uid}`; usar el UID como ID del documento impide perfiles
 * duplicados.
 *
 * @property uid Identificador de Firebase Authentication.
 * @property name Nombre de la cuenta de Google.
 * @property email Correo de la cuenta de Google.
 * @property photoUrl URL de la foto de perfil de Google.
 *
 * @since 0.6.0
 */
data class UserProfile(
    val uid: String,
    val name: String?,
    val email: String?,
    val photoUrl: String?,
    /** Fecha de creación en milisegundos. Es null hasta que Firestore la asigna. */
    val createdAt: Long? = null,
    /** Nombre que el usuario le puso al erizo (null = todavía tiene el nombre por defecto). */
    val petName: String? = null,
    /** Mascota elegida y accesorios puestos (0.13.0). */
    val appearance: PetAppearance = PetAppearance.DEFAULT
) {
    /**
     * Nombre visible de la mascota: el que eligió el usuario o, si no eligió uno,
     * el de la mascota elegida (Púas, Michi o Toby; 0.13.0).
     */
    val displayPetName: String
        get() = petName ?: appearance.pet.defaultName

    /** Reglas del nombre del erizo. */
    companion object {
        /** Nombre del erizo mientras el usuario no le pone uno. */
        const val DEFAULT_PET_NAME = "Púas"
        /** Largo mínimo del nombre del erizo. */
        const val PET_NAME_MIN_LENGTH = 2
        /** Largo máximo del nombre del erizo. */
        const val PET_NAME_MAX_LENGTH = 15
    }
}