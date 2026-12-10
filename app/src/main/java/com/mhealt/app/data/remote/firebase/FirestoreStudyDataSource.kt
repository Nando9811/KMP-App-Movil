package com.mhealt.app.data.remote.firebase

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Guarda los analítica diaria de uso (0.13.0).
 *
 * Estructura: `users/{uid}/studyDaily/{yyyy-MM-dd}`. El documento del día se reemplaza en
 * cada subida (mediodía y medianoche); el de medianoche deja el día cerrado (`final = true`).
 *
 * @since 0.13.0
 */
class FirestoreStudyDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    /**
     * Guarda los datos de un día.
     *
     * @param uid ID del usuario.
     * @param date fecha `yyyy-MM-dd`, que es el ID del documento.
     * @param data campos del día; se agrega `uploadedAt`.
     */
    suspend fun saveDay(uid: String, date: String, data: Map<String, Any?>) {
        val document = HashMap(data).apply { put(FIELD_UPLOADED_AT, FieldValue.serverTimestamp()) }
        firestore.collection(USERS)
            .document(uid)
            .collection(STUDY_DAILY)
            .document(date)
            .set(document)
            .await()
    }

    /** Nombres de la colección y campos. */
    companion object {
        /** Colección de usuarios. */
        const val USERS = "users"
        /** Subcolección con un documento por día. */
        const val STUDY_DAILY = "studyDaily"
        /** Momento de la subida (hora del servidor). */
        const val FIELD_UPLOADED_AT = "uploadedAt"
    }
}
