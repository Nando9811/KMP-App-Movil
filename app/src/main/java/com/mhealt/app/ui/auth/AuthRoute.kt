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
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mhealt.app.data.remote.google.GoogleSignInDataSource
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Conecta WelcomeScreen con la autenticación real.
 * 1. Abre el selector de cuentas de Google (Credential Manager).
 * 2. Entrega el ID Token a AuthViewModel junto con el modo elegido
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
    val googleSignIn = remember(context) { GoogleSignInDataSource(context) }

    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()

    var mode by rememberSaveable { mutableStateOf(AuthMode.LOGIN) }

    // Errores del selector de Google (antes de llegar a Firebase).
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
                val idToken = googleSignIn.getGoogleIdToken()
                authViewModel.authenticateWithGoogle(
                    idToken = idToken,
                    isRegistration = selectedMode == AuthMode.REGISTER
                )
            } catch (e: GetCredentialCancellationException) {
                googleError = "Cancelaste la selección de la cuenta. " +
                        "No se creó ni modificó ningún perfil."
            } catch (e: NoCredentialException) {
                googleError = "No encontramos cuentas de Google en este dispositivo. " +
                        "Agrega una en los ajustes del teléfono e intenta de nuevo."
            } catch (e: GetCredentialException) {
                googleError = "No pudimos conectar con Google. " +
                        "Revisa tu conexión e intenta de nuevo."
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
