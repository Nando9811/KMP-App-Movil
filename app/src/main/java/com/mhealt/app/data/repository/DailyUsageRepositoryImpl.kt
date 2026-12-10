package com.mhealt.app.data.repository

import com.mhealt.app.data.remote.firebase.FirestoreDailyUsageDataSource
import com.mhealt.app.domain.model.DailyUsageSummary
import com.mhealt.app.domain.repository.DailyUsageRepository

/**
 * Implementa el contrato DailyUsageRepository
 * conectando la capa de dominio con Cloud Firestore.
 *
 * @since 0.8.0
 */
class DailyUsageRepositoryImpl(
    private val firestoreDailyUsageDataSource: FirestoreDailyUsageDataSource =
        FirestoreDailyUsageDataSource()
) : DailyUsageRepository {

    override suspend fun getStoredDates(uid: String, dates: List<String>): Set<String> {
        return firestoreDailyUsageDataSource.getStoredDates(uid, dates)
    }

    override suspend fun saveSummaries(uid: String, summaries: List<DailyUsageSummary>) {
        firestoreDailyUsageDataSource.saveSummaries(uid, summaries)
    }

    override suspend fun getSummaries(
        uid: String,
        fromDate: String,
        toDate: String
    ): List<DailyUsageSummary> {
        return firestoreDailyUsageDataSource.getSummaries(uid, fromDate, toDate)
    }
}