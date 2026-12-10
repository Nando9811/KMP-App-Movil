package com.mhealt.app.data.repository

import com.mhealt.app.data.local.db.LocalLimitSuggestionDataSource
import com.mhealt.app.domain.model.nmpq.LimitSuggestion
import com.mhealt.app.domain.repository.LimitSuggestionRepository

/**
 * Implementa el repositorio de la sugerencia de límite usando la base de datos local.
 *
 * @since 0.10.0
 */
class LimitSuggestionRepositoryImpl(
    private val dataSource: LocalLimitSuggestionDataSource = LocalLimitSuggestionDataSource()
) : LimitSuggestionRepository {

    override suspend fun save(
        uid: String,
        suggestion: LimitSuggestion,
        chosenMinutes: Int,
        accepted: Boolean
    ) = dataSource.save(uid, suggestion, chosenMinutes, accepted)
}