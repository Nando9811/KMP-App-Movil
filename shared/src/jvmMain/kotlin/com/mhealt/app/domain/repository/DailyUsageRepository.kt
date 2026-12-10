package com.mhealt.app.domain.repository

import com.mhealt.app.domain.model.DailyUsageSummary

/**
 * Define cómo se guardan y leen los resúmenes diarios de uso
 * sin depender directamente de Firestore.
 *
 * @since 0.8.0
 */
interface DailyUsageRepository {

    /**
     * Indica cuáles fechas ya tienen resumen guardado.
     *
     * @param uid ID del usuario en Firebase.
     * @param dates fechas a consultar, en formato `yyyy-MM-dd`.
     * @return subconjunto de [dates] que ya existen.
     */
    suspend fun getStoredDates(uid: String, dates: List<String>): Set<String>

    /**
     * Guarda los resúmenes indicados; si ya existían, se reemplazan.
     *
     * @param uid ID del usuario en Firebase.
     * @param summaries resúmenes a guardar, uno por día.
     */
    suspend fun saveSummaries(uid: String, summaries: List<DailyUsageSummary>)

    /**
     * Lee los resúmenes guardados entre dos fechas, ambas incluidas.
     *
     * @param uid ID del usuario en Firebase.
     * @param fromDate fecha inicial, `yyyy-MM-dd`.
     * @param toDate fecha final, `yyyy-MM-dd`.
     */
    suspend fun getSummaries(uid: String, fromDate: String, toDate: String): List<DailyUsageSummary>
}