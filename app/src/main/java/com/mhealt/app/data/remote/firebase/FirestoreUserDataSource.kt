package com.mhealt.app.data.remote.firebase

import com.mhealt.app.domain.model.ProfileSetup
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.mhealt.app.domain.model.UserProfile
import kotlinx.coroutines.tasks.await

/**
 * Gestiona la comunicación directa con Cloud Firestore
 * para leer y crear el perfil del usuario.
 * Estructura: users/{uid} -> uid, name, email, photoUrl, createdAt, petName, totalPoints, spentPoints, selectedPet, equipped,
 * preferredName, age, sex, program, setupCompletedAt (datos iniciales, desde 0.13.0)
 *
 * @since 0.6.0
 */
class FirestoreUserDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private val users = firestore.collection(USERS_COLLECTION)

    /**
     * Lee el perfil de `users/{uid}`.
     *
     * @param uid ID del usuario en Firebase.
     * @return el perfil, o `null` si el documento no existe.
     */
    suspend fun getProfile(uid: String): UserProfile? {
        val snapshot = users.document(uid).get().await()

        if (!snapshot.exists()) return null

        return UserProfile(
            uid = uid,
            name = snapshot.getString(FIELD_NAME),
            email = snapshot.getString(FIELD_EMAIL),
            photoUrl = snapshot.getString(FIELD_PHOTO_URL),
            createdAt = snapshot.getTimestamp(FIELD_CREATED_AT)?.toDate()?.time,
            petName = snapshot.getString(FIELD_PET_NAME),
            appearance = FirestoreShopDataSource.appearanceOf(snapshot)
        )
    }

    /**
     * Crea el documento `users/{uid}` con los datos de Google y la fecha del servidor en `createdAt`.
     *
     * @param profile perfil a crear; su `uid` es el ID del documento.
     */
    suspend fun createProfile(profile: UserProfile) {
        val data = hashMapOf<String, Any?>(
            FIELD_UID to profile.uid,
            FIELD_NAME to profile.name,
            FIELD_EMAIL to profile.email,
            FIELD_PHOTO_URL to profile.photoUrl,
            FIELD_CREATED_AT to FieldValue.serverTimestamp()
        )

        users.document(profile.uid).set(data).await()
    }

    /**
     * Cambia solo el campo `petName`, sin tocar el resto del perfil.
     *
     * @param uid ID del usuario en Firebase.
     * @param petName nombre ya validado.
     * @throws Exception si el documento no existe o no se pudo guardar.
     */
    suspend fun updatePetName(uid: String, petName: String) {
        users.document(uid).update(FIELD_PET_NAME, petName).await()
    }

    /**
     * Lee los datos iniciales de `users/{uid}`.
     *
     * @param uid ID del usuario en Firebase.
     * @return los datos, o `null` si todavía no los llenó.
     * @since 0.13.0
     */
    suspend fun getSetup(uid: String): ProfileSetup? {
        val snapshot = users.document(uid).get().await()
        if (snapshot.getTimestamp(FIELD_SETUP_COMPLETED_AT) == null) return null
        return ProfileSetup(
            preferredName = snapshot.getString(FIELD_PREFERRED_NAME).orEmpty(),
            age = snapshot.getLong(FIELD_AGE)?.toInt() ?: 0,
            program = snapshot.getString(FIELD_PROGRAM).orEmpty(),
            sex = snapshot.getString(FIELD_SEX)
        )
    }

    /**
     * Guarda los datos iniciales en `users/{uid}` sin tocar el resto del perfil.
     *
     * @param uid ID del usuario en Firebase.
     * @param setup datos ya validados.
     * @since 0.13.0
     */
    suspend fun saveSetup(uid: String, setup: ProfileSetup) {
        val data = hashMapOf<String, Any>(
            FIELD_PREFERRED_NAME to setup.preferredName,
            FIELD_AGE to setup.age,
            FIELD_PROGRAM to setup.program,
            FIELD_SEX to setup.sex.orEmpty(),
            FIELD_SETUP_COMPLETED_AT to FieldValue.serverTimestamp()
        )
        users.document(uid).set(data, SetOptions.merge()).await()
    }

    private companion object {
        const val USERS_COLLECTION = "users"
        const val FIELD_UID = "uid"
        const val FIELD_NAME = "name"
        const val FIELD_EMAIL = "email"
        const val FIELD_PHOTO_URL = "photoUrl"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_PET_NAME = "petName"
        const val FIELD_PREFERRED_NAME = "preferredName"
        const val FIELD_AGE = "age"
        const val FIELD_PROGRAM = "program"
        const val FIELD_SEX = "sex"
        const val FIELD_SETUP_COMPLETED_AT = "setupCompletedAt"
    }
}