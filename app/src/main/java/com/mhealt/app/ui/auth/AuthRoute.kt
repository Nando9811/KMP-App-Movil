package com.mhealt.app.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mhealt.app.data.local.db.LocalSignInDataSource
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Conecta WelcomeScreen con el acceso de la versión de prueba.
 * 1. Pide el token fijo de [LocalSignInDataSource] (no hay selector de Google).
 * 2. Entrega el token a AuthViewModel junto con el modo elegido
 *    (crear cuenta o iniciar sesión).
 * 3. Cuando existe un usuario autenticado con perfil, avisa con onAuthenticated.
 *
 * @since 0.6.0
 */
@Composable
fun AuthRoute(
    onAuthenticated: () -> Unit,
    authViewModel: AuthViewModel = viewModel(factory = AuthViewModelFactory())
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val signIn = remember { LocalSignInDataSource() }

    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()

    var mode by rememberSaveable { mutableStateOf(AuthMode.LOGIN) }

    // Errores antes de abrir la sesión de prueba.
    var googleError by remember { mutableStateOf<String?>(null) }
    var isPickingAccount by remember { mutableStateOf(false) }

    // Si ya hay sesión (al abrir la app o tras acceder), entra a la app.
    LaunchedEffect(uiState.currentUser) {
        if (uiState.currentUser != null) {
            onAuthenticated()
        }
    }

    fun startGoogleFlow(selectedMode: AuthMode) {
        scope.launch {
            googleError = null
            authViewModel.clearError()
            isPickingAccount = true
            try {
                val idToken = signIn.getToken()
                authViewModel.authenticateWithGoogle(
                    idToken = idToken,
                    isRegistration = selectedMode == AuthMode.REGISTER
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                googleError = e.localizedMessage
                    ?: "Ocurrió un error inesperado. Intenta de nuevo."
            } finally {
                isPickingAccount = false
            }
        }
    }

    val error = when {
        googleError != null -> WelcomeError(
            title = "No pudimos completar el acceso",
            message = googleError!!
        )
        uiState.errorMessage != null -> WelcomeError(
            title = uiState.errorTitle ?: "No pudimos completar el acceso",
            message = uiState.errorMessage!!,
            actionLabel = when (uiState.errorAction) {
                AuthErrorAction.SWITCH_TO_LOGIN -> "Iniciar sesión con esta cuenta"
                AuthErrorAction.REGISTER_THIS_ACCOUNT -> "Registrarme con esta cuenta"
                null -> null
            }
        )
        else -> null
    }

    WelcomeScreen(
        mode = mode,
        onModeChange = { newMode ->
            mode = newMode
            googleError = null
            authViewModel.clearError()
        },
        isLoading = uiState.isLoading || isPickingAccount,
        error = error,
        onContinueWithGoogle = { startGoogleFlow(mode) },
        onErrorAction = {
            // Cambia al modo correcto y vuelve a abrir el selector de cuentas.
            val newMode = when (uiState.errorAction) {
                AuthErrorAction.SWITCH_TO_LOGIN -> AuthMode.LOGIN
                AuthErrorAction.REGISTER_THIS_ACCOUNT -> AuthMode.REGISTER
                null -> null
            }
            if (newMode != null) {
                mode = newMode
                startGoogleFlow(newMode)
            }
        },
        onDismissError = {
            googleError = null
            authViewModel.clearError()
        }
    )
}
