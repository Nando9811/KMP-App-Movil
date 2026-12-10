package com.mhealt.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.BadgeRepositoryImpl
import com.mhealt.app.data.repository.ConsentRepositoryImpl
import com.mhealt.app.data.repository.QuestionnaireRepositoryImpl
import com.mhealt.app.data.repository.UserProfileRepositoryImpl
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.UserProfile
import com.mhealt.app.domain.model.nmpq.QuestionnaireStatus
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.domain.usecase.PetNameResult
import com.mhealt.app.domain.usecase.UpdatePetNameUseCase
import com.mhealt.app.domain.usecase.WithdrawFromStudyUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * Datos del Perfil que vienen de la base de datos local.
 *
 * @property isLoaded `true` cuando ya se leyeron los datos al menos una vez.
 * @property petName nombre del erizo.
 * @property hasCustomPetName `true` si el usuario ya le puso nombre.
 * @property canNamePet `true` si ya puede ponerle nombre (tiene la insignia *Primer paso*).
 * @property questionnaire estado del NMP-Q con los datos generales.
 * @property showPetNameDialog `true` si está abierta la ventana para nombrar al erizo.
 * @property savingPetName `true` mientras se guarda el nombre.
 * @property message mensaje corto para mostrar una vez, o `null`.
 * @property isWithdrawing `true` mientras se registra la baja de la cuenta (desde 0.12.0).
 * @property withdrawDone `true` cuando la baja quedó registrada en la base de datos local; la pantalla
 *   cierra la sesión al verlo (desde 0.12.0).
 * @since 0.10.0
 */
data class ProfileExtrasState(
    val isLoaded: Boolean = false,
    val petName: String = UserProfile.DEFAULT_PET_NAME,
    val hasCustomPetName: Boolean = false,
    val canNamePet: Boolean = false,
    val questionnaire: QuestionnaireStatus = QuestionnaireStatus(),
    val showPetNameDialog: Boolean = false,
    val savingPetName: Boolean = false,
    val message: String? = null,
    val isWithdrawing: Boolean = false,
    val withdrawDone: Boolean = false
)

/**
 * Datos del Perfil que vienen de la base de datos local:
 * nombre del erizo (y si ya se puede cambiar) y estado del NMP-Q con los datos generales.
 *
 * @since 0.10.0
 */
class ProfileViewModel : ViewModel() {

    private val getCurrentUserUseCase = GetCurrentUserUseCase(AuthRepositoryImpl())
    private val userProfileRepository = UserProfileRepositoryImpl()
    private val badgeRepository = BadgeRepositoryImpl()
    private val questionnaireRepository = QuestionnaireRepositoryImpl()
    private val updatePetNameUseCase = UpdatePetNameUseCase(userProfileRepository)
    private val withdrawFromStudyUseCase = WithdrawFromStudyUseCase(ConsentRepositoryImpl())

    private val _uiState = MutableStateFlow(ProfileExtrasState())
    /** Estado actual de los datos de Perfil. */
    val uiState: StateFlow<ProfileExtrasState> = _uiState.asStateFlow()

    /**
     * Vuelve a leer el nombre del erizo, la insignia *Primer paso* y el estado del NMP-Q. Se llama cada vez que se muestra Perfil.
     */
    fun refresh() {
        val uid = getCurrentUserUseCase()?.uid ?: return

        viewModelScope.launch {
            try {
                val (profile, earned, status) = withContext(Dispatchers.IO) {
                    coroutineScope {
                        val profile = async { userProfileRepository.getProfile(uid) }
                        val badges = async { badgeRepository.getEarnedBadges(uid) }
                        val status = async { questionnaireRepository.getStatus(uid) }
                        Triple(profile.await(), badges.await().map { it.badge }, status.await())
                    }
                }
                _uiState.update {
                    it.copy(
                        isLoaded = true,
                        petName = profile?.displayPetName ?: UserProfile.DEFAULT_PET_NAME,
                        hasCustomPetName = profile?.petName != null,
                        canNamePet = Badge.PRIMER_PASO in earned,
                        questionnaire = status
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update { it.copy(isLoaded = true) }
            }
        }
    }

    /** Abre la ventana para nombrar al erizo. */
    fun openPetNameDialog() {
        if (_uiState.value.canNamePet) _uiState.update { it.copy(showPetNameDialog = true) }
    }

    /** Cierra la ventana para nombrar al erizo. */
    fun dismissPetNameDialog() {
        if (!_uiState.value.savingPetName) _uiState.update { it.copy(showPetNameDialog = false) }
    }

    /**
     * Guarda el nombre del erizo y muestra un mensaje con el resultado.
     *
     * @param name nombre escrito por el usuario.
     */
    fun savePetName(name: String) {
        val uid = getCurrentUserUseCase()?.uid ?: return
        if (_uiState.value.savingPetName) return

        _uiState.update { it.copy(savingPetName = true) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { updatePetNameUseCase(uid, name) }
            _uiState.update {
                when (result) {
                    is PetNameResult.Saved -> it.copy(
                        savingPetName = false,
                        showPetNameDialog = false,
                        petName = result.name,
                        hasCustomPetName = true,
                        message = "¡Hola, ${result.name}! 🦔"
                    )
                    PetNameResult.Invalid -> it.copy(
                        savingPetName = false,
                        message = "Usa de 2 a 15 letras para el nombre."
                    )
                    PetNameResult.Error -> it.copy(
                        savingPetName = false,
                        message = "No se pudo guardar el nombre. Inténtalo de nuevo."
                    )
                }
            }
        }
    }

    /**
     * Da de baja al usuario: borra sus datos en la base de datos local o solo marca la baja.
     * Si sale bien deja [ProfileExtrasState.withdrawDone] en `true`; si falla muestra un mensaje.
     *
     * @param deleteData `true` para borrar todos la analítica de uso.
     * @since 0.12.0
     */
    fun withdraw(deleteData: Boolean) {
        val uid = getCurrentUserUseCase()?.uid ?: return
        if (_uiState.value.isWithdrawing) return

        _uiState.update { it.copy(isWithdrawing = true) }

        viewModelScope.launch {
            val done = withContext(Dispatchers.IO) { withdrawFromStudyUseCase(uid, deleteData) }
            _uiState.update {
                if (done) {
                    it.copy(isWithdrawing = false, withdrawDone = true)
                } else {
                    it.copy(
                        isWithdrawing = false,
                        message = "No pudimos completar la baja. Inténtalo de nuevo."
                    )
                }
            }
        }
    }

    /** La pantalla avisa que ya mostró [ProfileExtrasState.message]; se borra para no repetirlo. */
    fun messageShown() {
        _uiState.update { it.copy(message = null) }
    }
}