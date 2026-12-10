package com.mhealt.app.domain.repository

import com.mhealt.app.domain.model.nmpq.LimitSuggestion

/**
 * Guarda en la base de datos local la sugerencia de límite y lo que eligió el usuario.
 *
 * @since 0.10.0
 */
interface LimitSuggestionRepository {
    /**
     * Guarda la sugerencia de límite y la decisión del usuario.
     *
     * @param uid ID del usuario.
     * @param suggestion límite sugerido y línea base usada.
     * @param chosenMinutes límite que quedó configurado, en minutos.
     * @param accepted `true` si aceptó la sugerencia sin cambiarla.
     */
    suspend fun save(
        uid: String,
        suggestion: LimitSuggestion,
        chosenMinutes: Int,
        accepted: Boolean
    )
}