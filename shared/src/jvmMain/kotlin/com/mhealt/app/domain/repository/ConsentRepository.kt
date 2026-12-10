package com.mhealt.app.domain.repository

/**
 * Guarda en el servidor la aceptación del consentimiento y la baja, y
 * borra la analítica de uso cuando el usuario lo pide.
 *
 * @since 0.12.0
 */
interface ConsentRepository {

    /**
     * Guarda la aceptación del consentimiento.
     *
     * @param uid ID del usuario en Firebase.
     * @param version versión del texto aceptado.
     * @param acceptedAt fecha de aceptación en milisegundos.
     * @throws Exception si no se pudo guardar.
     */
    suspend fun saveAcceptance(uid: String, version: String, acceptedAt: Long)

    /**
     * Registra que el usuario se dio de baja y conserva sus datos.
     *
     * @param uid ID del usuario en Firebase.
     * @throws Exception si no se pudo guardar.
     */
    suspend fun saveWithdrawal(uid: String)

    /**
     * Borra todos la analítica de uso del usuario.
     *
     * @param uid ID del usuario en Firebase.
     * @throws Exception si no se pudo borrar todo.
     */
    suspend fun deleteAllData(uid: String)
}
