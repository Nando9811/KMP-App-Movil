package com.mhealt.app.domain.repository

import com.mhealt.app.domain.model.nmpq.Demographics
import com.mhealt.app.domain.model.nmpq.NmpqScore
import com.mhealt.app.domain.model.nmpq.QuestionnaireStatus
import com.mhealt.app.domain.model.nmpq.QuestionnaireType

/**
 * Contrato para leer el estado del NMP-Q y guardar las respuestas.
 *
 * @since 0.10.0
 */
interface QuestionnaireRepository {

    /**
     * Estado del NMP-Q: qué cuestionarios respondió y cuándo.
     *
     * @param uid ID del usuario en Firebase.
     */
    suspend fun getStatus(uid: String): QuestionnaireStatus

    /**
     * Guarda un cuestionario solo si no existía.
     *
     * @param uid ID del usuario en Firebase.
     * @param type cuestionario inicial o final.
     * @param answers 20 respuestas de 1 a 7, en orden.
     * @param score puntuación calculada con esas respuestas.
     * @param demographics datos generales; solo en el inicial, `null` en el final.
     * @return `false` si ya estaba guardado.
     * @throws Exception si no se pudo guardar.
     */
    suspend fun save(
        uid: String,
        type: QuestionnaireType,
        answers: List<Int>,
        score: NmpqScore,
        demographics: Demographics?
    ): Boolean
}