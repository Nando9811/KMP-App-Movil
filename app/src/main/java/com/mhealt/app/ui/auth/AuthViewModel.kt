package com.mhealt.app.ui.auth

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mhealt.app.domain.model.AuthUser
import com.mhealt.app.domain.model.GoogleAuthResult
import com.mhealt.app.domain.usecase.AuthenticateWithGoogleUseCase
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.domain.usecase.SignOutUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Acción que se sugiere cuando la cuenta no corresponde al modo elegido en la bienvenida.
 *
 * @since 0.6.0
 */
enum class AuthErrorAction {
    /** Quiso crear cuenta con una cuenta que ya tiene perfil: se sugiere iniciar sesión. */
    SWITCH_TO_LOGIN,
    /** Quiso iniciar sesión con una cuenta sin perfil: se sugiere registrarla. */
    REGISTER_THIS_ACCOUNT
}

/**
 * Estado de la pantalla de acceso.
 *
 * @property currentUser usuario con sesión, o `null` si no hay sesión.
 * @property isLoading `true` mientras se accede o se cierra sesión.
 * @property errorTitle título del error a mostrar, o `null` si no hay error.
 * @property errorMessage explicación del error.
 * @property errorAction acción sugerida para corregir el error, si la hay.
 * @since 0.6.0
 */
data class AuthUiState(
    val currentUser: AuthUser? = null,
    val isLoading: Boolean = false,
    val errorTitle: String? = null,
    val errorMessage: String? = null,
    val errorAction: AuthErrorAction? = null
)

/**
 * Coordina las operaciones de autenticación de MHealt.
 * Gestiona el usuario autenticado, los estados de carga y los errores,
 * comunicando los resultados a las pantallas mediante StateFlow.
 * Aplica los escenarios de crear cuenta e iniciar sesión.
 *
 * @since 0.6.0
 */
class AuthViewModel(
    private val authenticateWithGoogleUseCase: AuthenticateWithGoogleUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val getCurrentUserUseCase: GetCurrentUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())

    /** Estado actual de la pantalla de acceso. */
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        checkCurrentSession()
    }

    // Consulta si existe una sesión activa al iniciar el ViewModel.
    private fun checkCurrentSession() {
        _uiState.value = _uiState.value.copy(
            currentUser = getCurrentUserUseCase()
        )
    }

    /**
     * Accede con Google según el modo elegido en la bienvenida.
     *
     * Si la cuenta no corresponde al modo, o falla la conexión, deja un error en [uiState] y no deja la sesión abierta.
     *
     * @param idToken token de Google obtenido con Credential Manager.
     * @param isRegistration `true` para crear cuenta, `false` para iniciar sesión.
     */
    fun authenticateWithGoogle(idToken: String, isRegistration: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorTitle = null,
                errorMessage = null,
                errorAction = null
            )

            try {
                when (val result = authenticateWithGoogleUseCase(idToken, isRegistration)) {

                    is GoogleAuthResult.Success -> {
                        _uiState.value = AuthUiState(currentUser = result.user)
                    }

                    is GoogleAuthResult.ProfileAlreadyExists -> {
                        showError(
                            title = "Esta cuenta ya tiene un perfil",
                            message = "${result.email ?: "Esta cuenta"} ya está vinculada " +
                                    "a Equilibria. Inicia sesión para entrar.",
                            action = AuthErrorAction.SWITCH_TO_LOGIN
                        )
                    }

                    is GoogleAuthResult.ProfileNotFound -> {
                        showError(
                            title = "Esta cuenta no está vinculada a un perfil",
                            message = "${result.email ?: "Esta cuenta"} no tiene un perfil " +
                                    "en Equilibria. Puedes intentar con otra cuenta o " +
                                    "registrarte con esta.",
                            action = AuthErrorAction.REGISTER_THIS_ACCOUNT
                        )
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e(TAG, "Error al acceder con Google", exception)
                showError(
                    title = "No pudimos completar el acceso",
                    message = "Hubo un problema de conexión. No se creó ni modificó " +
                            "ningún perfil. Intenta nuevamente.",
                    action = null
                )
            }
        }
    }

    /** Cierra la sesión y limpia el estado. Si falla, deja un error en [uiState]. */
    fun signOut() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorTitle = null,
                errorMessage = null,
                errorAction = null
            )

            try {
                signOutUseCase()

                _uiState.value = AuthUiState()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e(TAG, "Error al cerrar sesión", exception)
                showError(
                    title = "No pudimos cerrar tu sesión",
                    message = exception.localizedMessage
                        ?: "No fue posible cerrar sesión.",
                    action = null
                )
            }
        }
    }

    /** Quita el mensaje de error de la pantalla. */
    fun clearError() {
        _uiState.value = _uiState.value.copy(
            errorTitle = null,
            errorMessage = null,
            errorAction = null
        )
    }

    private fun showError(title: String, message: String, action: AuthErrorAction?) {
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            errorTitle = title,
            errorMessage = message,
            errorAction = action
        )
    }

    private companion object {
        const val TAG = "AuthViewModel"
    }
}