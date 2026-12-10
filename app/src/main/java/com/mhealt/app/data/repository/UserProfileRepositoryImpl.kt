package com.mhealt.app.data.repository

import com.mhealt.app.domain.model.ProfileSetup
import com.mhealt.app.data.remote.firebase.FirestoreUserDataSource
import com.mhealt.app.domain.model.UserProfile
import com.mhealt.app.domain.repository.UserProfileRepository

/**
 * Implementa el contrato UserProfileRepository.
 * Conecta la capa de dominio con Cloud Firestore
 * mediante FirestoreUserDataSource.
 *
 * @since 0.6.0
 */
class UserProfileRepositoryImpl(
    private val firestoreUserDataSource: FirestoreUserDataSource =
        FirestoreUserDataSource()
) : UserProfileRepository {

    override suspend fun getProfile(uid: String): UserProfile? {
        return firestoreUserDataSource.getProfile(uid)
    }

    override suspend fun createProfile(profile: UserProfile) {
        firestoreUserDataSource.createProfile(profile)
    }

    override suspend fun updatePetName(uid: String, petName: String) {
        firestoreUserDataSource.updatePetName(uid, petName)
    }

    override suspend fun getSetup(uid: String): ProfileSetup? {
        return firestoreUserDataSource.getSetup(uid)
    }

    override suspend fun saveSetup(uid: String, setup: ProfileSetup) {
        firestoreUserDataSource.saveSetup(uid, setup)
    }
}