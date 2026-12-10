package com.mhealt.app.data.repository

import com.mhealt.app.data.remote.firebase.FirestoreLimitSuggestionDataSource
import com.mhealt.app.domain.model.nmpq.LimitSuggestion
import com.mhealt.app.domain.repository.LimitSuggestionRepository

/**
 * Implementa el repositorio de la sugerencia de límite usando Firestore.
 *
 * @since 0.10.0
 */
class LimitSuggestionRepositoryImpl(
    private val dataSource: FirestoreLimitSuggestionDataSource = FirestoreLimitSuggestionDataSource()
) : LimitSuggestionRepository {

    override suspend fun save(
        uid: String,
        suggestion: LimitSuggestion,
        chosenMinutes: Int,
        accepted: Boolean
    ) = dataSource.save(uid, suggestion, chosenMinutes, accepted)
}