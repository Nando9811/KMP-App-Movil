
package com.mhealt.app.domain.model

/**
 * Usuario con sesión iniciada mediante Google.
 *
 * @property uid Identificador único asignado por la base de datos local; es la clave de todos sus datos en la base de datos local.
 * @property name Nombre de la cuenta de Google, si lo tiene.
 * @property email Correo de la cuenta de Google, si lo tiene.
 * @property photoUrl URL de la foto de perfil de Google, si la tiene.
 *
 * @since 0.6.0
 */
data class AuthUser(
    val uid: String,
    val name: String?,
    val email: String?,
    val photoUrl: String?
)
