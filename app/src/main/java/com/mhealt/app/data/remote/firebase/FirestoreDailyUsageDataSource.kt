package com.mhealt.app.data.remote.firebase

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.mhealt.app.domain.model.DailyUsageSummary
import kotlinx.coroutines.tasks.await

/**
 * Gestiona la comunicación con Cloud Firestore para los
 * resúmenes diarios de uso.
 * Estructura: users/{uid}/dailyUsage/{yyyy-MM-dd} -> date, totalMinutes,
 * screenActivations, minutesByPeriod, equilibriaMinutes, equilibriaOpens, savedAt
 *
 * @since 0.8.0
 */
class FirestoreDailyUsageDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun dailyUsage(uid: String) =
        firestore.collection(USERS_COLLECTION)
            .document(uid)
            .collection(DAILY_USAGE_COLLECTION)

    /**
     * Indica cuáles fechas ya tienen documento en `dailyUsage`.
     *
     * @param uid ID del usuario en Firebase.
     * @param dates fechas `yyyy-MM-dd`; máximo 30, por el límite de `whereIn` de Firestore.
     * @return subconjunto de [dates] que ya existen.
     */
    suspend fun getStoredDates(uid: String, dates: List<String>): Set<String> {
        if (dates.isEmpty()) return emptySet()

        val snapshot = dailyUsage(uid)
            .whereIn(FieldPath.documentId(), dates)
            .get()
            .await()

        return snapshot.documents.map { it.id }.toSet()
    }

    /**
     * Guarda varios resúmenes en una sola escritura por lotes.
     *
     * La fecha es el ID del documento, así que un día nunca se duplica: si ya existía, se reemplaza.
     *
     * @param uid ID del usuario en Firebase.
     * @param summaries resúmenes a guardar.
     */
    suspend fun saveSummaries(uid: String, summaries: List<DailyUsageSummary>) {
        if (summaries.isEmpty()) return

        val batch = firestore.batch()

        summaries.forEach { summary ->
            val data = hashMapOf<String, Any>(
                FIELD_DATE to summary.date,
                FIELD_TOTAL_MINUTES to summary.totalMinutes,
                FIELD_SCREEN_ACTIVATIONS to summary.screenActivations,
                FIELD_MINUTES_BY_PERIOD to summary.minutesByPeriod,
                FIELD_EQUILIBRIA_MINUTES to summary.equilibriaMinutes,
                FIELD_EQUILIBRIA_OPENS to summary.equilibriaOpens,
                FIELD_SAVED_AT to FieldValue.serverTimestamp()
            )
            batch.set(dailyUsage(uid).document(summary.date), data)
        }

        batch.commit().await()
    }

    /**
     * Lee los resúmenes entre dos fechas, ambas incluidas.
     *
     * Como el ID es la fecha `yyyy-MM-dd`, el orden alfabético coincide con el de los días. Se ignoran documentos sin `totalMinutes`.
     *
     * @param uid ID del usuario en Firebase.
     * @param fromDate fecha inicial.
     * @param toDate fecha final.
     * @return resúmenes ordenados por fecha.
     */
    suspend fun getSummaries(uid: String, fromDate: String, toDate: String): List<DailyUsageSummary> {
        val snapshot = dailyUsage(uid)
            .orderBy(FieldPath.documentId())
            .startAt(fromDate)
            .endAt(toDate)
            .get()
            .await()

        return snapshot.documents.mapNotNull { it.toSummary() }
    }

    private fun DocumentSnapshot.toSummary(): DailyUsageSummary? {
        val totalMinutes = getLong(FIELD_TOTAL_MINUTES)?.toInt() ?: return null

        val periods = (get(FIELD_MINUTES_BY_PERIOD) as? Map<*, *>)
            ?.mapNotNull { (key, value) ->
                val name = key as? String ?: return@mapNotNull null
                val minutes = (value as? Number)?.toInt() ?: return@mapNotNull null
                name to minutes
            }
            ?.toMap()
            ?: emptyMap()

        return DailyUsageSummary(
            date = getString(FIELD_DATE) ?: id,
            totalMinutes = totalMinutes,
            screenActivations = getLong(FIELD_SCREEN_ACTIVATIONS)?.toInt() ?: 0,
            minutesByPeriod = periods,
            equilibriaMinutes = getLong(FIELD_EQUILIBRIA_MINUTES)?.toInt() ?: 0,
            equilibriaOpens = getLong(FIELD_EQUILIBRIA_OPENS)?.toInt() ?: 0
        )
    }

    private companion object {
        const val USERS_COLLECTION = "users"
        const val DAILY_USAGE_COLLECTION = "dailyUsage"
        const val FIELD_DATE = "date"
        const val FIELD_TOTAL_MINUTES = "totalMinutes"
        const val FIELD_SCREEN_ACTIVATIONS = "screenActivations"
        const val FIELD_MINUTES_BY_PERIOD = "minutesByPeriod"
        const val FIELD_EQUILIBRIA_MINUTES = "equilibriaMinutes"
        const val FIELD_EQUILIBRIA_OPENS = "equilibriaOpens"
        const val FIELD_SAVED_AT = "savedAt"
    }
}