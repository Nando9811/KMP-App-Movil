package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.UserProfile
import com.mhealt.app.domain.repository.UserProfileRepository
import kotlin.coroutines.cancellation.CancellationException

/**
 * Valida y guarda el nombre que el usuario le pone al erizo.
 * Se desbloquea con la insignia "Primer paso".
 * Reglas: de 2 a 15 caracteres, solo letras (con tildes y ñ) y espacios.
 *
 * @since 0.8.0
 */
class UpdatePetNameUseCase(
    private val userProfileRepository: UserProfileRepository
) {

    /**
     * Valida y guarda el nombre del erizo.
     *
     * Quita espacios de más y pone la primera letra en mayúscula. Solo acepta letras y espacios, con el largo de [UserProfile.PET_NAME_MIN_LENGTH] a [UserProfile.PET_NAME_MAX_LENGTH].
     *
     * @param uid ID del usuario en Firebase.
     * @param rawName nombre tal como lo escribió el usuario.
     * @return nombre guardado, no válido o error al guardar.
     */
    suspend operator fun invoke(uid: String, rawName: String): PetNameResult {
        // "  luna   bella " -> "Luna bella"
        val name = rawName.trim()
            .replace(Regex("\\s+"), " ")
            .replaceFirstChar { it.titlecase() }

        if (name.length !in UserProfile.PET_NAME_MIN_LENGTH..UserProfile.PET_NAME_MAX_LENGTH) {
            return PetNameResult.Invalid
        }
        if (!name.all { it.isLetter() || it == ' ' }) {
            return PetNameResult.Invalid
        }

        return try {
            userProfileRepository.updatePetName(uid, name)
            PetNameResult.Saved(name)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            PetNameResult.Error
        }
    }
}

/**
 * Resultado de cambiar el nombre del erizo.
 *
 * @since 0.8.0
 */
sealed class PetNameResult {
    /**
     * Se guardó.
     *
     * @property name nombre ya limpio, tal como quedó guardado.
     */
    data class Saved(val name: String) : PetNameResult()
    /** El nombre no cumple el largo o tiene caracteres no permitidos. */
    data object Invalid : PetNameResult()
    /** No se pudo guardar (por ejemplo, sin conexión). */
    data object Error : PetNameResult()
}