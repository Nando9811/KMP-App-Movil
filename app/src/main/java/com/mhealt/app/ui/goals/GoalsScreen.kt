
package com.mhealt.app.ui.goals

import com.mhealt.app.ui.goals.mindfulness.formatInterval
import com.mhealt.app.data.local.preferences.MindfulnessPreference
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import com.mhealt.app.data.local.preferences.GoalChange
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mhealt.app.data.local.preferences.GoalPreference
import com.mhealt.app.data.local.preferences.ReminderPreference
import com.mhealt.app.data.local.preferences.InterventionPreference
import kotlinx.coroutines.launch

private val BackgroundLavender = Color(0xFFFBF8FF)
private val TextPrimary = Color(0xFF292333)
private val TextSecondary = Color(0xFF756D7D)

/**
 * Presenta el menú de objetivos e intervenciones de MHealt.
 * Permite configurar el objetivo diario, los recordatorios y las intervenciones saludables.
 *
 * @since 0.3.0
 */
@Composable
fun GoalsScreen(
    onOpenReminders: () -> Unit = {},
    onOpenInterventions: () -> Unit = {},
    onOpenMindfulness: () -> Unit = {}
) {

    val context = LocalContext.current

    val goalPreference = remember(context) {
        GoalPreference(context.applicationContext)
    }

    val reminderPreference = remember(context) {
        ReminderPreference(context.applicationContext)
    }

    val interventionPreference = remember(context) {
        InterventionPreference(context.applicationContext)
    }

    // Estado del recordatorio almacenado.
    var remindersEnabled by remember {
        mutableStateOf(reminderPreference.isReminderEnabled())
    }

    var currentGoalMinutes by remember {
        mutableIntStateOf(goalPreference.getDailyGoalMinutes())
    }

    // Cambio de límite que empieza mañana (0.13.0).
    var pendingGoal by remember {
        mutableStateOf(goalPreference.getPendingGoal())
    }

    // Límite elegido en el formulario, a la espera de que confirme el aviso.
    var goalToConfirm by remember { mutableStateOf<Int?>(null) }

    // Recordatorio de mindfulness (0.16.0).
    val mindfulnessPreference = remember(context) {
        MindfulnessPreference(context.applicationContext)
    }
    var mindfulnessStatus by remember {
        mutableStateOf(formatMindfulnessStatus(mindfulnessPreference))
    }

    // Estado de las intervenciones almacenadas.
    var interventionsStatus by remember {
        mutableStateOf(formatInterventionStatus(interventionPreference))
    }

    var showDailyGoalForm by remember {
        mutableStateOf(false)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Recordatorios e Intervenciones se guardan solos (0.14.0): al volver se releen.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        remindersEnabled = reminderPreference.isReminderEnabled()
        interventionsStatus = formatInterventionStatus(interventionPreference)
        mindfulnessStatus = formatMindfulnessStatus(mindfulnessPreference)
    }

    Scaffold(
        containerColor = BackgroundLavender,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { innerPadding ->

        goalToConfirm?.let { newGoal ->
            AlertDialog(
                onDismissRequest = { goalToConfirm = null },
                title = { Text("Tu nuevo límite empieza mañana") },
                text = {
                    Text(
                        "Desde mañana tu límite será de ${formatGoal(newGoal)} por día. " +
                                "Hoy se sigue evaluando con ${formatGoal(currentGoalMinutes)}, " +
                                "para que el cambio no cuente en el día que ya empezó."
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        goalToConfirm = null
                        when (val change = goalPreference.scheduleDailyGoalMinutes(newGoal)) {
                            is GoalChange.Scheduled -> {
                                pendingGoal = change.pending
                                showDailyGoalForm = false
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Listo: desde mañana tu límite será de ${formatGoal(newGoal)}"
                                    )
                                }
                            }
                            GoalChange.Unchanged -> {
                                pendingGoal = null
                                showDailyGoalForm = false
                            }
                            GoalChange.Invalid -> coroutineScope.launch {
                                snackbarHostState.showSnackbar("No fue posible guardar el límite")
                            }
                        }
                    }) { Text("Entendido, guardar") }
                },
                dismissButton = {
                    TextButton(onClick = { goalToConfirm = null }) { Text("Cancelar") }
                }
            )
        }

        if (showDailyGoalForm) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BackgroundLavender)
                    .padding(innerPadding)
            ) {
                DailyGoalScreen(
                    currentGoalMinutes = currentGoalMinutes,
                    pendingGoalMinutes = pendingGoal?.minutes,

                    onSave = { newGoalMinutes ->
                        if (newGoalMinutes == currentGoalMinutes) {
                            // Volver al límite de hoy solo cancela el cambio pendiente.
                            goalPreference.scheduleDailyGoalMinutes(newGoalMinutes)
                            pendingGoal = null
                            showDailyGoalForm = false
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Tu límite se mantiene igual")
                            }
                        } else {
                            goalToConfirm = newGoalMinutes
                        }
                    },

                    onCancel = {
                        showDailyGoalForm = false
                    }
                )
            }

        } else {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BackgroundLavender)
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // Encabezado.
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Objetivos",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Text(
                        text = "Personaliza tu bienestar digital",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Objetivo diario.
                GoalOptionCard(
                    title = "Límite diario",
                    description = "Define cuánto quieres usar el celular",
                    status = pendingGoal?.let {
                        "${formatGoal(currentGoalMinutes)} hoy · ${formatGoal(it.minutes)} desde mañana"
                    } ?: formatGoal(currentGoalMinutes),
                    icon = Icons.Default.TrackChanges,
                    iconColor = Color(0xFF27977C),
                    iconBackground = Color(0xFFDDF3EB),
                    statusColor = Color(0xFF27977C),
                    onClick = {
                        showDailyGoalForm = true
                    }
                )

                // Recordatorios diarios.
                GoalOptionCard(
                    title = "Recordatorios",
                    description = "Elige cuándo recibir avisos",
                    status = if (remindersEnabled) {
                        "Activados · " + reminderPreference.getReminderTimes()
                            .joinToString(", ") { formatReminderTime(it.hour, it.minute) }
                    } else {
                        "Desactivados"
                    },
                    icon = Icons.Default.Notifications,
                    iconColor = Color(0xFFD76D99),
                    iconBackground = Color(0xFFFCE8F0),
                    statusColor = if (remindersEnabled) {
                        Color(0xFFD76D99)
                    } else {
                        TextSecondary
                    },
                    onClick = {
                        onOpenReminders()
                    }
                )

                // Intervenciones saludables.
                GoalOptionCard(
                    title = "Intervenciones saludables",
                    description = "Configura pausas, respiración y descanso visual",
                    status = interventionsStatus,
                    icon = Icons.Default.Lightbulb,
                    iconColor = Color(0xFF8063B5),
                    iconBackground = Color(0xFFEAE5FA),
                    statusColor = Color(0xFF8063B5),
                    onClick = {
                        onOpenInterventions()
                    }
                )

                // Mindfulness en movimiento (0.16.0).
                GoalOptionCard(
                    title = "Mindfulness en movimiento",
                    description = "40 tareas de yoga, tai chi, estiramientos y más",
                    status = mindfulnessStatus,
                    icon = Icons.Default.SelfImprovement,
                    iconColor = Color(0xFF2E9E7B),
                    iconBackground = Color(0xFFDFF3EC),
                    statusColor = Color(0xFF2E9E7B),
                    onClick = {
                        onOpenMindfulness()
                    }
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Mensaje de acompañamiento.
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFEEE7F8)
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 0.dp
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = Color(0xFF7555A6),
                            modifier = Modifier.size(26.dp)
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Pequeños cambios, grandes avances",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleSmall
                            )

                            Text(
                                text = "Establece metas realistas y avanza a tu propio ritmo.",
                                color = Color(0xFF51465E),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

// Convierte los minutos del objetivo en un texto legible.
private fun formatGoal(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60

    return when {
        hours > 0 && minutes > 0 -> "${hours} h ${minutes} min"
        hours > 0 -> "${hours} h"
        else -> "$minutes min"
    }
}

// Convierte la hora del recordatorio a formato de 12 horas.
private fun formatReminderTime(hour: Int, minute: Int): String {
    val displayHour = if (hour % 12 == 0) 12 else hour % 12
    val period = if (hour < 12) "a. m." else "p. m."

    return String.format("%02d:%02d %s", displayHour, minute, period)
}

// Resume el recordatorio de mindfulness y las tareas hechas hoy.
private fun formatMindfulnessStatus(preference: MindfulnessPreference): String {
    val reminder = if (preference.isReminderEnabled()) {
        "Recordatorio " + formatInterval(preference.getIntervalMinutes()).lowercase()
    } else {
        "Recordatorio desactivado"
    }
    val done = preference.getDoneToday().size
    return if (done > 0) "$reminder · $done hoy" else reminder
}

// Resume cuántas intervenciones están activadas.
private fun formatInterventionStatus(
    preference: InterventionPreference
): String {

    val enabledCount = listOf(
        preference.isHealthyBreaksEnabled(),
        preference.isGuidedBreathingEnabled(),
        preference.isVisualRestEnabled()
    ).count { it }

    return when (enabledCount) {
        0 -> "Ninguna activada"
        1 -> "1 intervención activada"
        else -> "$enabledCount de 3 intervenciones activadas"
    }
}

@Composable
private fun GoalOptionCard(
    title: String,
    description: String,
    status: String,
    icon: ImageVector,
    iconColor: Color,
    iconBackground: Color,
    statusColor: Color,
    onClick: () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Icono de la opción.
            Row(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconBackground),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(25.dp)
                )
            }

            // Información de la opción.
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = description,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = status,
                    color = statusColor,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Abrir $title",
                tint = Color(0xFF9B94A2),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
