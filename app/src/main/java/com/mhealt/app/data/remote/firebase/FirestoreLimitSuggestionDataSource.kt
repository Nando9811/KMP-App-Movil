package com.mhealt.app.data.remote.firebase

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.mhealt.app.domain.model.nmpq.LimitSuggestion
import kotlinx.coroutines.tasks.await

/**
 * Guarda la sugerencia de límite diario en el perfil del usuario.
 * Estructura: users/{uid}.limitSuggestion ->
 *   baselineMinutes, baselineDays, reductionPercent, suggestedMinutes,
 *   chosenMinutes, accepted, decidedAt
 *
 * @since 0.10.0
 */
class FirestoreLimitSuggestionDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    /**
     * Guarda la sugerencia y la decisión en el campo `limitSuggestion` de `users/{uid}`.
     *
     * Usa `merge`, así que no borra el resto del perfil. Si ya había una sugerencia, se reemplaza.
     *
     * @param uid ID del usuario en Firebase.
     * @param suggestion límite sugerido y línea base usada.
     * @param chosenMinutes límite que quedó configurado, en minutos.
     * @param accepted `true` si aceptó la sugerencia sin cambiarla.
     */
    suspend fun save(
        uid: String,
        suggestion: LimitSuggestion,
        chosenMinutes: Int,
        accepted: Boolean
    ) {
        val data = hashMapOf(
            FIELD_LIMIT_SUGGESTION to hashMapOf(
                "baselineMinutes" to suggestion.baselineMinutes,
                "baselineDays" to suggestion.baselineDays,
                "reductionPercent" to suggestion.reductionPercent,
                "suggestedMinutes" to suggestion.suggestedMinutes,
                "chosenMinutes" to chosenMinutes,
                "accepted" to accepted,
                "decidedAt" to FieldValue.serverTimestamp()
            )
        )

        firestore.collection(USERS).document(uid)
            .set(data, SetOptions.merge())
            .await()
    }

    private companion object {
        const val USERS = "users"
        const val FIELD_LIMIT_SUGGESTION = "limitSuggestion"
    }
}