package com.mhealt.app.ui.setup

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * "Puerta" de los datos iniciales antes de la app.
 *
 * Si la cuenta todavía no llenó nombre, edad, qué estudia, límite diario
 * y sonido, muestra [ProfileSetupScreen]; si ya los llenó, muestra
 * [content]. Va antes del NMP-Q inicial, que toma de aquí la edad y el
 * programa.
 *
 * @since 0.13.0
 */
@Composable
fun ProfileSetupGate(
    setupViewModel: ProfileSetupViewModel = viewModel(),
    content: @Composable () -> Unit
) {
    val uiState by setupViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { setupViewModel.checkStatus() }

    when {
        uiState.isChecking -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        uiState.needsSetup -> ProfileSetupRoute(setupViewModel)

        else -> content()
    }
}

/**
 * Conecta [ProfileSetupScreen] con su [ProfileSetupViewModel].
 *
 * @param onBack solo en modo edición: vuelve a Perfil.
 * @since 0.13.0
 */
@Composable
fun ProfileSetupRoute(
    setupViewModel: ProfileSetupViewModel,
    onBack: (() -> Unit)? = null
) {
    val uiState by setupViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    ProfileSetupScreen(
        uiState = uiState,
        onNameChange = setupViewModel::setName,
        onAgeChange = setupViewModel::setAge,
        onProgramChange = setupViewModel::setProgram,
        onChangeGoal = setupViewModel::changeGoal,
        onSexChange = setupViewModel::setSex,
        onSave = setupViewModel::save,
        onBack = onBack
    )
}
