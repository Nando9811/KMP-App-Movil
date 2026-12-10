package com.mhealt.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.DailyProgress

// Todas las tareas personales se registran como fáciles: 5 puntos.
private val PERSONAL_TASK_DIFFICULTY = ActivityDifficulty.EASY

/**
 * Tarjeta "Tareas personales" de Inicio.
 * El usuario registra algo que ya hizo sin el celular.
 * Cada tarea personal da 5 puntos fijos (sin elegir dificultad, para que
 * no sea fácil acumular puntos). Máximo 3 tareas personales al día.
 *
 * @since 0.8.0
 */
@Composable
fun PersonalTasksCard(
    titles: List<String>,
    showDialog: Boolean,
    isSaving: Boolean,
    enabled: Boolean,
    onOpenDialog: () -> Unit,
    onDismissDialog: () -> Unit,
    onRegister: (title: String, difficulty: ActivityDifficulty) -> Unit,
    modifier: Modifier = Modifier
) {
    val remaining = (DailyProgress.MAX_PERSONAL_TASKS - titles.size).coerceAtLeast(0)
    val points = PERSONAL_TASK_DIFFICULTY.points

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Tareas personales",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${titles.size} / ${DailyProgress.MAX_PERSONAL_TASKS}",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Text(
                text = "¿Hiciste algo bueno para ti sin el celular? Regístralo y suma +$points pts.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            titles.forEach { title ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text = title, style = MaterialTheme.typography.bodyLarge)
                }
            }

            if (remaining > 0) {
                OutlinedButton(
                    onClick = onOpenDialog,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Registrar tarea personal")
                }
            } else {
                Text(
                    text = "Ya registraste tus ${DailyProgress.MAX_PERSONAL_TASKS} tareas personales de hoy. ¡Bien hecho!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    if (showDialog) {
        PersonalTaskDialog(
            points = points,
            isSaving = isSaving,
            onDismiss = onDismissDialog,
            onRegister = { title -> onRegister(title, PERSONAL_TASK_DIFFICULTY) }
        )
    }
}

@Composable
private fun PersonalTaskDialog(
    points: Int,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onRegister: (String) -> Unit
) {
    // Se reinicia cada vez que se abre la ventana.
    var title by remember { mutableStateOf("") }

    val maxLength = DailyProgress.PERSONAL_TITLE_MAX_LENGTH
    val canRegister = title.isNotBlank() && !isSaving

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Nueva tarea personal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= maxLength) title = it },
                    label = { Text("¿Qué hiciste?") },
                    placeholder = { Text("Ej.: Salí a caminar 20 min") },
                    singleLine = true,
                    enabled = !isSaving,
                    supportingText = { Text("${title.length} / $maxLength") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Cada tarea personal suma +$points pts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onRegister(title) },
                enabled = canRegister
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Registrar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancelar")
            }
        }
    )
}