package com.mhealt.app.data.remote.firebase

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.mhealt.app.domain.model.ActivityRecord
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.EarnedBadge
import kotlinx.coroutines.tasks.await

/**
 * Lee las actividades y las insignias del usuario en Firestore
 * y guarda las insignias nuevas.
 * Estructura:
 *   users/{uid}/activities/{id}     -> actividades (las escribe FirestoreProgressDataSource)
 *   users/{uid}/badges/{BADGE_ID}   -> number, title, unlockedAt
 * El ID de la insignia es su nombre (ej. PRIMER_PASO): nunca se duplica.
 *
 * @since 0.8.0
 */
class FirestoreBadgeDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun userRef(uid: String) = firestore.collection(USERS).document(uid)
    private fun activities(uid: String) = userRef(uid).collection(ACTIVITIES)
    private fun badges(uid: String) = userRef(uid).collection(BADGES)

    /**
     * Lee todas las actividades de `users/{uid}/activities`.
     *
     * Se ignoran documentos sin tipo o sin fecha.
     *
     * @param uid ID del usuario en Firebase.
     * @return actividades ordenadas de la más reciente a la más antigua.
     */
    suspend fun getActivityRecords(uid: String): List<ActivityRecord> {
        val snapshot = activities(uid).get().await()

        return snapshot.documents
            .mapNotNull { it.toActivityRecord() }
            .sortedWith(
                compareByDescending<ActivityRecord> { it.date }
                    .thenByDescending { it.completedAt ?: Long.MAX_VALUE }
            )
    }

    /**
     * Lee las insignias de `users/{uid}/badges`.
     *
     * Se ignoran documentos cuyo ID no es una insignia conocida.
     *
     * @param uid ID del usuario en Firebase.
     */
    suspend fun getEarnedBadges(uid: String): List<EarnedBadge> {
        val snapshot = badges(uid).get().await()

        return snapshot.documents.mapNotNull { document ->
            val badge = Badge.fromId(document.id) ?: return@mapNotNull null
            EarnedBadge(
                badge = badge,
                unlockedAt = document.getTimestamp(FIELD_UNLOCKED_AT)?.toDate()?.time
            )
        }
    }

    /**
     * Crea, en una transacción, las insignias que todavía no existan.
     *
     * Como el ID del documento es el nombre de la insignia, nunca se duplica aunque dos revisiones ocurran a la vez.
     *
     * @param uid ID del usuario en Firebase.
     * @param badges insignias que se quieren guardar.
     * @return solo las insignias que se crearon en esta llamada.
     */
    suspend fun unlockBadges(uid: String, badges: Set<Badge>): List<Badge> {
        if (badges.isEmpty()) return emptyList()

        return firestore.runTransaction { transaction ->
            // En una transacción primero se leen todos los documentos y después se escribe.
            val missing = badges.filter { badge ->
                !transaction.get(badges(uid).document(badge.id)).exists()
            }

            missing.forEach { badge ->
                transaction.set(
                    badges(uid).document(badge.id),
                    hashMapOf(
                        FIELD_NUMBER to badge.number,
                        FIELD_TITLE to badge.title,
                        FIELD_UNLOCKED_AT to FieldValue.serverTimestamp()
                    )
                )
            }

            missing
        }.await()
    }

    private fun DocumentSnapshot.toActivityRecord(): ActivityRecord? {
        val type = getString(FIELD_TYPE) ?: return null
        val date = getString(FIELD_DATE) ?: return null

        return ActivityRecord(
            id = id,
            date = date,
            type = type,
            refId = getLong(FIELD_REF_ID)?.toInt() ?: 0,
            title = getString(FIELD_TITLE).orEmpty(),
            difficulty = getString(FIELD_DIFFICULTY),
            pointsAwarded = getLong(FIELD_POINTS_AWARDED)?.toInt() ?: 0,
            completedAt = getTimestamp(FIELD_COMPLETED_AT)?.toDate()?.time
        )
    }

    private companion object {
        const val USERS = "users"
        const val ACTIVITIES = "activities"
        const val BADGES = "badges"

        const val FIELD_TYPE = "type"
        const val FIELD_DATE = "date"
        const val FIELD_REF_ID = "refId"
        const val FIELD_TITLE = "title"
        const val FIELD_DIFFICULTY = "difficulty"
        const val FIELD_POINTS_AWARDED = "pointsAwarded"
        const val FIELD_COMPLETED_AT = "completedAt"
        const val FIELD_NUMBER = "number"
        const val FIELD_UNLOCKED_AT = "unlockedAt"
    }
}