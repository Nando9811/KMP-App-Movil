package com.mhealt.app.domain.repository

import com.mhealt.app.domain.model.WeeklyChallengeResult

/**
 * Contrato para guardar y leer los retos semanales.
 *
 * @since 0.11.0
 */
interface WeeklyChallengeRepository {

    /**
     * Todos los retos semanales ya evaluados del usuario.
     *
     * @param uid ID del usuario en Firebase.
     */
    suspend fun getAll(uid: String): List<WeeklyChallengeResult>

    /**
     * Guarda el resultado de una semana solo si no estaba evaluada.
     *
     * @param uid ID del usuario en Firebase.
     * @param result resultado de la semana.
     * @return `false` si esa semana ya existía.
     */
    suspend fun createIfAbsent(uid: String, result: WeeklyChallengeResult): Boolean

    /**
     * Registra si el usuario aceptó el nuevo límite propuesto.
     *
     * @param uid ID del usuario en Firebase.
     * @param weekId ID de la semana del reto.
     * @param accepted `true` si aceptó bajar el límite.
     * @param chosenMinutes límite que quedó configurado, en minutos.
     */
    suspend fun saveDecision(uid: String, weekId: String, accepted: Boolean, chosenMinutes: Int)

    /**
     * Línea base de uso guardada con la sugerencia de límite.
     *
     * @param uid ID del usuario en Firebase.
     * @return minutos diarios, o `null` si no hay sugerencia guardada.
     */
    suspend fun getBaselineMinutes(uid: String): Int?
}