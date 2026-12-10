package com.mhealt.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mhealt.app.ui.components.DailyTasksCard
import com.mhealt.app.ui.components.PetCard
import com.mhealt.app.ui.components.PersonalTasksCard
import com.mhealt.app.ui.components.PetNameDialog
import com.mhealt.app.ui.components.StreakCard
import com.mhealt.app.ui.components.WeeklyChallengeCard

/**
 * Pantalla de Inicio.
 * Muestra al erizo y su ánimo según el uso de hoy, la racha, el reto semanal,
 * los puntos, las tareas del día y las tareas personales.
 *
 * @since 0.2.0
 */
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel = viewModel()
) {
    val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Actualiza el uso de hoy, el ánimo del erizo y los puntos cada vez que se muestra Inicio.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { homeViewModel.refresh() }

    // Muestra una sola vez el mensaje de puntos, insignias, cambio de tarea o error.
    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            homeViewModel.messageShown()
        }
    }

    // Mensajes del estado inicial o de error.
    val statusMessage = when {
        uiState.isLoading -> "Revisando cómo vas hoy…"
        !uiState.hasPermission ->
            "Para saber cómo estoy necesito el permiso de acceso al uso. Actívalo en Perfil > Permisos."
        uiState.loadError ->
            "No pude cargar tu uso de hoy. No muestro datos incorrectos."
        !uiState.hasUsageData ->
            "Aún no hay uso registrado hoy. ¡Empecemos juntos!"
        else -> null
    }

    // Cambia cada vez que se registra una actividad: la racha se recalcula.
    val streakRefreshKey = Triple(
        uiState.completedTaskIds.size,
        uiState.personalTaskTitles.size,
        uiState.todayPoints
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "¡Hola, ${uiState.userName}!",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Este es tu espacio de bienestar digital.",
                style = MaterialTheme.typography.bodyLarge
            )

            Column {
                PetCard(
                    mood = uiState.mood,
                    usageMinutes = uiState.usageMinutes,
                    dailyLimitMinutes = uiState.dailyLimitMinutes,
                    hasUsageData = uiState.hasUsageData && !uiState.loadError,
                    totalPoints = uiState.totalPoints,
                    petName = uiState.petName,
                    statusMessage = statusMessage
                )
                // El nombre se cambia en Progreso → Mascota (0.13.0); aquí solo se ofrece al ganar "Primer paso".
            }

            StreakCard(refreshKey = streakRefreshKey)

            // El reto se vuelve a calcular cuando se actualizan los puntos (ej. bono de límite).
            WeeklyChallengeCard(refreshKey = uiState.totalPoints)

            DailyTasksCard(
                tasks = uiState.dailyTasks,
                completedTaskIds = uiState.completedTaskIds,
                swappedSlots = uiState.swappedSlots,
                todayPoints = uiState.todayPoints,
                savingTaskId = uiState.savingTaskId,
                swappingSlot = uiState.swappingSlot,
                showError = uiState.progressError,
                onComplete = homeViewModel::completeTask,
                onSwap = homeViewModel::swapTask
            )

            PersonalTasksCard(
                titles = uiState.personalTaskTitles,
                showDialog = uiState.showPersonalDialog,
                isSaving = uiState.savingPersonal,
                enabled = !uiState.isBusy,
                onOpenDialog = homeViewModel::openPersonalDialog,
                onDismissDialog = homeViewModel::dismissPersonalDialog,
                onRegister = homeViewModel::registerPersonalTask
            )
        }
    }

    if (uiState.showPetNameDialog) {
        PetNameDialog(
            currentName = uiState.petName,
            unlockedNow = uiState.petNameUnlockedNow,
            isSaving = uiState.savingPetName,
            onDismiss = homeViewModel::dismissPetNameDialog,
            onSave = homeViewModel::savePetName
        )
    }
}