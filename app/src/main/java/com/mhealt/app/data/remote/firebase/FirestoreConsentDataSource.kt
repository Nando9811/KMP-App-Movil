package com.mhealt.app.data.remote.firebase

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.Date

/**
 * Guarda el consentimiento en `users/{uid}` y borra la analítica de uso.
 *
 * Estructura: `users/{uid}.consent -> version, acceptedAt, withdrawnAt`
 *
 * @since 0.12.0
 */
class FirestoreConsentDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private val users = firestore.collection(USERS_COLLECTION)

    /**
     * Guarda la aceptación sin tocar el resto del perfil. Borra una baja anterior.
     *
     * @param uid ID del usuario en Firebase.
     * @param version versión del texto aceptado.
     * @param acceptedAt fecha de aceptación en milisegundos.
     */
    suspend fun saveAcceptance(uid: String, version: String, acceptedAt: Long) {
        val consent = mapOf(
            FIELD_VERSION to version,
            FIELD_ACCEPTED_AT to Timestamp(Date(acceptedAt)),
            FIELD_WITHDRAWN_AT to null
        )
        users.document(uid)
            .set(mapOf(FIELD_CONSENT to consent), SetOptions.merge())
            .await()
    }

    /**
     * Anota la fecha de la baja con la hora del servidor.
     *
     * @param uid ID del usuario en Firebase.
     */
    suspend fun saveWithdrawal(uid: String) {
        users.document(uid)
            .set(
                mapOf(FIELD_CONSENT to mapOf(FIELD_WITHDRAWN_AT to FieldValue.serverTimestamp())),
                SetOptions.merge()
            )
            .await()
    }

    /**
     * Borra los documentos de todas las subcolecciones del usuario y después
     * el documento `users/{uid}`.
     *
     * @param uid ID del usuario en Firebase.
     */
    suspend fun deleteAllData(uid: String) {
        val userDocument = users.document(uid)
        for (name in SUBCOLLECTIONS) {
            val documents = userDocument.collection(name).get().await().documents
            // Firestore acepta hasta 500 operaciones por lote.
            documents.chunked(BATCH_LIMIT).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
        userDocument.delete().await()
    }

    private companion object {
        const val USERS_COLLECTION = "users"
        const val FIELD_CONSENT = "consent"
        const val FIELD_VERSION = "version"
        const val FIELD_ACCEPTED_AT = "acceptedAt"
        const val FIELD_WITHDRAWN_AT = "withdrawnAt"
        const val BATCH_LIMIT = 400

        // Debe coincidir con el modelo de datos del README de data.
        val SUBCOLLECTIONS = listOf(
            "dailyProgress",
            "activities",
            "badges",
            "dailyUsage",
            "questionnaires",
            "weeklyChallenges",
            "purchases",
            "studyDaily"
        )
    }
}
