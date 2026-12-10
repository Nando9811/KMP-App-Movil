package com.mhealt.app.data.repository

import com.mhealt.app.data.remote.firebase.FirestoreBadgeDataSource
import com.mhealt.app.domain.model.ActivityRecord
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.EarnedBadge
import com.mhealt.app.domain.repository.BadgeRepository

/**
 * Implementa el repositorio de insignias usando Firestore.
 *
 * @since 0.8.0
 */
class BadgeRepositoryImpl(
    private val dataSource: FirestoreBadgeDataSource = FirestoreBadgeDataSource()
) : BadgeRepository {

    override suspend fun getActivityRecords(uid: String): List<ActivityRecord> =
        dataSource.getActivityRecords(uid)

    override suspend fun getEarnedBadges(uid: String): List<EarnedBadge> =
        dataSource.getEarnedBadges(uid)

    override suspend fun unlockBadges(uid: String, badges: Set<Badge>): List<Badge> =
        dataSource.unlockBadges(uid, badges)
}