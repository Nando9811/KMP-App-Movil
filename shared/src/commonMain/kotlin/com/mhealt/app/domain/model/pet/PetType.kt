package com.mhealt.app.domain.model.pet

import com.mhealt.app.domain.model.Badge

/**
 * Mascotas que se pueden elegir.
 *
 * El erizo está disponible desde el inicio; el gato y el perro se desbloquean con una insignia.
 *
 * @property label nombre visible de la especie.
 * @property unlockBadge insignia que la desbloquea, o `null` si está disponible desde el inicio.
 * @property defaultName nombre que se muestra mientras el usuario no le ponga uno.
 * @since 0.13.0
 */
enum class PetType(
    val label: String,
    val unlockBadge: Badge?,
    val defaultName: String
) {
    ERIZO("Erizo", null, "Púas"),
    GATO("Gato", Badge.SEMANA_PERFECTA, "Michi"),
    PERRO("Perro", Badge.CUERPO_Y_MENTE, "Toby");

    /**
     * `true` si se puede elegir con las insignias ganadas.
     *
     * @param earned insignias que ya tiene el usuario.
     */
    fun isUnlocked(earned: Set<Badge>): Boolean = unlockBadge == null || unlockBadge in earned

    /** Constantes y funciones de apoyo de [PetType]. */
    companion object {
        /** Devuelve la mascota con ese nombre, o el erizo si no existe. */
        fun fromId(id: String?): PetType = entries.firstOrNull { it.name == id } ?: ERIZO
    }
}
