package com.mhealt.app.ui.questionnaire

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Acción para abrir el cuestionario final desde cualquier pantalla de la app.
 *
 * Es `null` fuera de [QuestionnaireGate], por ejemplo en las vistas previas.
 *
 * @since 0.10.0
 */
val LocalStartFinalQuestionnaire = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * "Puerta" del NMP-Q antes de la app.
 * - Sin cuestionario inicial: lo muestra primero (obligatorio).
 * - Con el final disponible (día 14): muestra la app con un aviso para responderlo.
 * - En cualquier otro caso: muestra la app ([content]).
 * Además ofrece a las pantallas de la app (ej. Perfil) la acción de abrir el final.
 *
 * @since 0.10.0
 */
@Composable
fun QuestionnaireGate(
    questionnaireViewModel: QuestionnaireViewModel = viewModel(),
    content: @Composable () -> Unit
) {
    val uiState by questionnaireViewModel.uiState.collectAsStateWithLifecycle()

    when {
        uiState.isCheckingStatus -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        uiState.activeType != null -> QuestionnaireScreen(
            uiState = uiState,
            questionnaireViewModel = questionnaireViewModel
        )

        else -> {
            CompositionLocalProvider(
                LocalStartFinalQuestionnaire provides questionnaireViewModel::startFinal
            ) {
                content()
            }

            if (uiState.showFinalPrompt) {
                AlertDialog(
                    onDismissRequest = questionnaireViewModel::postponeFinal,
                    title = { Text("📝 Tu cuestionario final está disponible") },
                    text = {
                        Text(
                            "Ya pasaron 14 días desde tu primer cuestionario. Responderlo toma " +
                                    "unos 3 minutos y te da la insignia \"Mira cuánto avanzaste\". " +
                                    "También puedes hacerlo luego desde Perfil."
                        )
                    },
                    confirmButton = {
                        Button(onClick = questionnaireViewModel::startFinal) {
                            Text("Responder ahora")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = questionnaireViewModel::postponeFinal) {
                            Text("Más tarde")
                        }
                    }
                )
            }
        }
    }
}