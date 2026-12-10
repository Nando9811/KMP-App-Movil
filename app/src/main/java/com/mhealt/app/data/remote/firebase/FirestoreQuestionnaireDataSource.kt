package com.mhealt.app.data.remote.firebase

import com.google.firebase.Timestamp
import java.util.Date
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.mhealt.app.domain.model.nmpq.Demographics
import com.mhealt.app.domain.model.nmpq.NmpqScore
import com.mhealt.app.domain.model.nmpq.QuestionnaireStatus
import com.mhealt.app.domain.model.nmpq.QuestionnaireType
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

/**
 * Guarda y lee los cuestionarios NMP-Q en Firestore.
 * Estructura: users/{uid}/questionnaires/{initial|final} ->
 *   type, answers (20 valores de 1 a 7), scores (por dimensión), total,
 *   level, levelLabel, completedAt
 *   Solo inicial: age, sex, program
 *   Solo final: initialTotal, changeFromInitial (final − inicial), reliableChange
 * La puntuación sigue la hoja de puntuación del instrumento (sección C).
 * Cada documento se crea una sola vez: nunca se sobrescribe.
 *
 * @since 0.10.0
 */
class FirestoreQuestionnaireDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun questionnaires(uid: String) =
        firestore.collection(USERS).document(uid).collection(QUESTIONNAIRES)

    /**
     * Lee los documentos `initial` y `final` de `users/{uid}/questionnaires`.
     *
     * Si un cuestionario acaba de guardarse y Firestore aún no asigna la hora, se usa la hora del celular.
     *
     * @param uid ID del usuario en Firebase.
     * @return fechas de respuesta y datos generales del inicial.
     */
    suspend fun getStatus(uid: String): QuestionnaireStatus {
        val initial = questionnaires(uid).document(QuestionnaireType.INITIAL.id).get().await()
        val final = questionnaires(uid).document(QuestionnaireType.FINAL.id).get().await()

        return QuestionnaireStatus(
            initialCompletedAt = initial.completedAtOrNull(),
            finalCompletedAt = final.completedAtOrNull(),
            demographics = if (initial.exists()) initial.toDemographics() else null
        )
    }

    /**
     * Crea el documento del cuestionario en una transacción, solo si no existía.
     *
     * Guarda respuestas, puntajes, nivel y, en el inicial, los datos generales. En el final también guarda el total inicial, la diferencia y si el cambio es fiable según [NmpqScore.RELIABLE_CHANGE].
     *
     * @param uid ID del usuario en Firebase.
     * @param type cuestionario inicial o final; su `id` es el ID del documento.
     * @param answers 20 respuestas de 1 a 7.
     * @param score puntuación calculada.
     * @param demographics datos generales, o `null` en el final.
     * @param answeredAt cuándo se respondió, si fue sin conexión y se sube después
     *   (0.13.0); entonces `completedAt` es esa hora y se marca `savedOffline`.
     * @return `false` si el cuestionario ya existía.
     */
    suspend fun save(
        uid: String,
        type: QuestionnaireType,
        answers: List<Int>,
        score: NmpqScore,
        demographics: Demographics?,
        answeredAt: Long? = null
    ): Boolean {
        val reference = questionnaires(uid).document(type.id)
        val initialReference = questionnaires(uid).document(QuestionnaireType.INITIAL.id)

        val data = hashMapOf<String, Any?>(
            FIELD_TYPE to type.id,
            FIELD_ANSWERS to answers,
            FIELD_SCORES to score.dimensionScores.mapKeys { it.key.name },
            FIELD_TOTAL to score.total,
            FIELD_LEVEL to score.level.name,
            FIELD_LEVEL_LABEL to score.level.label,
            FIELD_COMPLETED_AT to (answeredAt?.let { Timestamp(Date(it)) } ?: FieldValue.serverTimestamp())
        )
        if (answeredAt != null) data[FIELD_SAVED_OFFLINE] = true
        if (demographics != null) {
            data[FIELD_AGE] = demographics.age
            data[FIELD_SEX] = demographics.sex
            data[FIELD_PROGRAM] = demographics.program
        }

        return firestore.runTransaction { transaction ->
            // En una transacción primero se lee todo y después se escribe.
            if (transaction.get(reference).exists()) {
                return@runTransaction false
            }

            // En el final se guarda la comparación con el inicial.
            if (type == QuestionnaireType.FINAL) {
                val initialTotal = transaction.get(initialReference).getLong(FIELD_TOTAL)?.toInt()
                if (initialTotal != null) {
                    val change = score.total - initialTotal
                    data[FIELD_INITIAL_TOTAL] = initialTotal
                    data[FIELD_CHANGE] = change
                    data[FIELD_RELIABLE_CHANGE] = abs(change) >= NmpqScore.RELIABLE_CHANGE
                }
            }

            transaction.set(reference, data)
            true
        }.await()
    }

    // Fecha del cuestionario; mientras Firestore asigna la hora, se usa la del celular.
    private fun DocumentSnapshot.completedAtOrNull(): Long? =
        if (!exists()) null
        else getTimestamp(FIELD_COMPLETED_AT)?.toDate()?.time ?: System.currentTimeMillis()

    private fun DocumentSnapshot.toDemographics(): Demographics? {
        val age = getLong(FIELD_AGE)?.toInt() ?: return null
        val sex = getString(FIELD_SEX) ?: return null
        return Demographics(age = age, sex = sex, program = getString(FIELD_PROGRAM))
    }

    private companion object {
        const val USERS = "users"
        const val QUESTIONNAIRES = "questionnaires"

        const val FIELD_TYPE = "type"
        const val FIELD_ANSWERS = "answers"
        const val FIELD_SCORES = "scores"
        const val FIELD_TOTAL = "total"
        const val FIELD_LEVEL = "level"
        const val FIELD_LEVEL_LABEL = "levelLabel"
        const val FIELD_AGE = "age"
        const val FIELD_SEX = "sex"
        const val FIELD_PROGRAM = "program"
        const val FIELD_INITIAL_TOTAL = "initialTotal"
        const val FIELD_CHANGE = "changeFromInitial"
        const val FIELD_RELIABLE_CHANGE = "reliableChange"
        const val FIELD_COMPLETED_AT = "completedAt"
        const val FIELD_SAVED_OFFLINE = "savedOffline"
    }
}