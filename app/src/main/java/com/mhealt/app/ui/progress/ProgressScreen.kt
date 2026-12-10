package com.mhealt.app.ui.progress

import com.mhealt.app.ui.components.PetNameDialog
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val TABS = listOf("Resumen", "Actividades", "Mascota")
private const val TAB_SUMMARY = 0
private const val TAB_ACTIVITIES = 1

/**
 * Pestaña Progreso con tres subpestañas, como en el prototipo:
 * Resumen, Actividades (historial) y Mascota (nivel, racha e insignias).
 *
 * @param onOpenShop abre la tienda de la mascota (0.13.0).
 * @since 0.8.0
 */
@Composable
fun ProgressScreen(
    onOpenShop: () -> Unit = {},
    progressViewModel: ProgressViewModel = viewModel()
) {
    val uiState by progressViewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_SUMMARY) }

    // Actualiza puntos, insignias e historial cada vez que se muestra la pestaña.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { progressViewModel.refresh() }

    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbar.showSnackbar(it)
            progressViewModel.clearMessage()
        }
    }

    if (uiState.showPetNameDialog) {
        PetNameDialog(
            currentName = uiState.petName,
            unlockedNow = false,
            isSaving = uiState.savingPetName,
            onDismiss = progressViewModel::dismissPetNameDialog,
            onSave = progressViewModel::savePetName
        )
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Text(
                text = "Progreso",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)
            )

            TabRow(selectedTabIndex = selectedTab) {
                TABS.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            if (uiState.loadError && selectedTab != TAB_SUMMARY) {
                Text(
                    text = "No pude cargar tu progreso. Inténtalo de nuevo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }

            when (selectedTab) {
                TAB_SUMMARY -> SummaryTab()
                TAB_ACTIVITIES -> ActivitiesTab(
                    uiState = uiState,
                    onFilterSelected = progressViewModel::selectFilter
                )
                else -> PetTab(
                    uiState = uiState,
                    onOpenShop = onOpenShop,
                    onEditPetName = progressViewModel::openPetNameDialog
                )
            }
        }
    }
}