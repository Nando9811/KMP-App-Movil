package com.mhealt.app.data.remote.firebase

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.mhealt.app.domain.model.WeeklyChallengeResult
import kotlinx.coroutines.tasks.await

/**
 * Guarda y lee los retos semanales en Firestore.
 * Estructura: users/{uid}/weeklyChallenges/{yyyy-Www} ->
 *   weekStart, daysMet, requiredDays, availableDays, passed, limitMinutes,
 *   proposedLimitMinutes, accepted, chosenMinutes, evaluatedAt, decidedAt
 * Cada semana se evalúa una sola vez (el ID es la semana).
 *
 * @since 0.11.0
 */
class FirestoreWeeklyChallengeDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun userRef(uid: String) = firestore.collection(USERS).document(uid)
    private fun challenges(uid: String) = userRef(uid).collection(WEEKLY_CHALLENGES)

    /**
     * Lee todos los retos de `users/{uid}/weeklyChallenges`.
     *
     * Se ignoran documentos sin `weekStart`.
     *
     * @param uid ID del usuario en Firebase.
     */
    suspend fun getAll(uid: String): List<WeeklyChallengeResult> =
        challenges(uid).get().await().documents.mapNotNull { it.toResult() }

    /**
     * Crea el resultado de una semana en una transacción, solo si no estaba evaluada.
     *
     * El ID del documento es el de la semana, y la decisión (`accepted`) queda en `null` hasta que el usuario responda.
     *
     * @param uid ID del usuario en Firebase.
     * @param result resultado de la semana.
     * @return `false` si la semana ya estaba evaluada.
     */
    suspend fun createIfAbsent(uid: String, result: WeeklyChallengeResult): Boolean {
        val reference = challenges(uid).document(result.weekId)

        val data = hashMapOf<String, Any?>(
            FIELD_WEEK_START to result.weekStart,
            FIELD_DAYS_MET to result.daysMet,
            FIELD_REQUIRED_DAYS to result.requiredDays,
            FIELD_AVAILABLE_DAYS to result.availableDays,
            FIELD_PASSED to result.passed,
            FIELD_LIMIT_MINUTES to result.limitMinutes,
            FIELD_PROPOSED_LIMIT to result.proposedLimitMinutes,
            FIELD_ACCEPTED to null,
            FIELD_EVALUATED_AT to FieldValue.serverTimestamp()
        )

        return firestore.runTransaction { transaction ->
            if (transaction.get(reference).exists()) {
                return@runTransaction false
            }
            transaction.set(reference, data)
            true
        }.await()
    }

    /**
     * Guarda la respuesta del usuario a la propuesta de nuevo límite.
     *
     * @param uid ID del usuario en Firebase.
     * @param weekId ID de la semana.
     * @param accepted `true` si aceptó bajar el límite.
     * @param chosenMinutes límite que quedó configurado, en minutos.
     * @throws Exception si el documento de la semana no existe o no se pudo guardar.
     */
    suspend fun saveDecision(uid: String, weekId: String, accepted: Boolean, chosenMinutes: Int) {
        challenges(uid).document(weekId).update(
            mapOf(
                FIELD_ACCEPTED to accepted,
                FIELD_CHOSEN_MINUTES to chosenMinutes,
                FIELD_DECIDED_AT to FieldValue.serverTimestamp()
            )
        ).await()
    }

    /**
     * Lee `limitSuggestion.baselineMinutes` de `users/{uid}`, guardado después del NMP-Q inicial.
     *
     * @param uid ID del usuario en Firebase.
     * @return minutos diarios de la línea base, o `null` si no hay sugerencia.
     */
    suspend fun getBaselineMinutes(uid: String): Int? {
        val snapshot = userRef(uid).get().await()
        val suggestion = snapshot.get(FIELD_LIMIT_SUGGESTION) as? Map<*, *> ?: return null
        return (suggestion[FIELD_BASELINE_MINUTES] as? Number)?.toInt()
    }

    private fun DocumentSnapshot.toResult(): WeeklyChallengeResult? {
        val weekStart = getString(FIELD_WEEK_START) ?: return null
        return WeeklyChallengeResult(
            weekId = id,
            weekStart = weekStart,
            daysMet = getLong(FIELD_DAYS_MET)?.toInt() ?: 0,
            requiredDays = getLong(FIELD_REQUIRED_DAYS)?.toInt() ?: 0,
            availableDays = getLong(FIELD_AVAILABLE_DAYS)?.toInt() ?: 0,
            passed = getBoolean(FIELD_PASSED) ?: false,
            limitMinutes = getLong(FIELD_LIMIT_MINUTES)?.toInt() ?: 0,
            proposedLimitMinutes = getLong(FIELD_PROPOSED_LIMIT)?.toInt(),
            accepted = getBoolean(FIELD_ACCEPTED)
        )
    }

    private companion object {
        const val USERS = "users"
        const val WEEKLY_CHALLENGES = "weeklyChallenges"

        const val FIELD_WEEK_START = "weekStart"
        const val FIELD_DAYS_MET = "daysMet"
        const val FIELD_REQUIRED_DAYS = "requiredDays"
        const val FIELD_AVAILABLE_DAYS = "availableDays"
        const val FIELD_PASSED = "passed"
        const val FIELD_LIMIT_MINUTES = "limitMinutes"
        const val FIELD_PROPOSED_LIMIT = "proposedLimitMinutes"
        const val FIELD_ACCEPTED = "accepted"
        const val FIELD_CHOSEN_MINUTES = "chosenMinutes"
        const val FIELD_EVALUATED_AT = "evaluatedAt"
        const val FIELD_DECIDED_AT = "decidedAt"

        const val FIELD_LIMIT_SUGGESTION = "limitSuggestion"
        const val FIELD_BASELINE_MINUTES = "baselineMinutes"
    }
}