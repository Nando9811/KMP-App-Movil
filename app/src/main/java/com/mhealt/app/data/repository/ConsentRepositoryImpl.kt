package com.mhealt.app.data.repository

import com.mhealt.app.data.local.db.LocalConsentDataSource
import com.mhealt.app.domain.repository.ConsentRepository

/**
 * Implementa [ConsentRepository] con Cloud la base de datos local mediante
 * [LocalConsentDataSource].
 *
 * @since 0.12.0
 */
class ConsentRepositoryImpl(
    private val dataSource: LocalConsentDataSource = LocalConsentDataSource()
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
