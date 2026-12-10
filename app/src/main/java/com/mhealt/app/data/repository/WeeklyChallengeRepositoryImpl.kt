package com.mhealt.app.data.repository

import com.mhealt.app.data.local.db.LocalWeeklyChallengeDataSource
import com.mhealt.app.domain.model.WeeklyChallengeResult
import com.mhealt.app.domain.repository.WeeklyChallengeRepository

/**
 * Implementa el repositorio del reto semanal usando la base de datos local.
 *
 * @since 0.11.0
 */
class WeeklyChallengeRepositoryImpl(
    private val dataSource: LocalWeeklyChallengeDataSource = LocalWeeklyChallengeDataSource()
) : WeeklyChallengeRepository {

    override suspend fun getAll(uid: String): List<WeeklyChallengeResult> =
        dataSource.getAll(uid)

    override suspend fun createIfAbsent(uid: String, result: WeeklyChallengeResult): Boolean =
        dataSource.createIfAbsent(uid, result)

    override suspend fun saveDecision(uid: String, weekId: String, accepted: Boolean, chosenMinutes: Int) =
        dataSource.saveDecision(uid, weekId, accepted, chosenMinutes)

    override suspend fun getBaselineMinutes(uid: String): Int? =
        dataSource.getBaselineMinutes(uid)
}