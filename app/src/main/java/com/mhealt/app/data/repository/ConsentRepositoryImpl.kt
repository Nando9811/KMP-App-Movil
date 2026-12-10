package com.mhealt.app.data.repository

import com.mhealt.app.data.remote.firebase.FirestoreConsentDataSource
import com.mhealt.app.domain.repository.ConsentRepository

/**
 * Implementa [ConsentRepository] con Cloud Firestore mediante
 * [FirestoreConsentDataSource].
 *
 * @since 0.12.0
 */
class ConsentRepositoryImpl(
    private val dataSource: FirestoreConsentDataSource = FirestoreConsentDataSource()
) : ConsentRepository {

    override suspend fun saveAcceptance(uid: String, version: String, acceptedAt: Long) {
        dataSource.saveAcceptance(uid, version, acceptedAt)
    }

    override suspend fun saveWithdrawal(uid: String) {
        dataSource.saveWithdrawal(uid)
    }

    override suspend fun deleteAllData(uid: String) {
        dataSource.deleteAllData(uid)
    }
}
