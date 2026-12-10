
package com.mhealt.app.ui.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val GoalGreen = Color(0xFF27977C)
private val GoalGreenLight = Color(0xFFDDF3EB)
private val GoalBackground = Color(0xFFFBF8FF)
private val GoalPurple = Color(0xFF7555A6)

/**
 * Permite configurar el objetivo diario mediante controles
 * de incremento y disminución de 30 minutos, mostrando también
 * el equivalente semanal, el límite que rige hoy y el cambio pendiente.
 *
 * Desde la 0.13.0 avisa que un cambio empieza a regir mañana.
 *
 * @param currentGoalMinutes límite que rige hoy.
 * @param pendingGoalMinutes límite pedido que empieza mañana, o `null`.
 * @since 0.3.0
 */
@Composable
fun DailyGoalScreen(
    currentGoalMinutes: Int? = null,
    pendingGoalMinutes: Int? = null,
    onSave: (Int) -> Unit = {},
    onCancel: () -> Unit = {}
) {
    val initialGoal = (pendingGoalMinutes ?: currentGoalMinutes ?: 240)
        .coerceIn(30, 1440)

    var selectedGoalMinutes by rememberSaveable(currentGoalMinutes) {
        mutableIntStateOf(initialGoal)
    }

    val weeklyGoalMinutes = selectedGoalMinutes * 7

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GoalBackground)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {

        Text(
            text = "Límite diario",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Establece cuánto tiempo deseas utilizar tu smartphone cada día.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = "Horas por día",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium
        )

        // Selector de tiempo con incrementos de 30 minutos.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    selectedGoalMinutes =
                        (selectedGoalMinutes - 30).coerceAtLeast(30)
                },
                enabled = selectedGoalMinutes > 30,
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        GoalGreenLight,
                        RoundedCornerShape(50)
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Disminuir límite",
                    tint = GoalGreen
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = formatGoalTime(selectedGoalMinutes),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF292333)
                )

                Text(
                    text = "por día",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = {
                    selectedGoalMinutes =
                        (selectedGoalMinutes + 30).coerceAtMost(1440)
                },
                enabled = selectedGoalMinutes < 1440,
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        GoalGreenLight,
                        RoundedCornerShape(50)
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Aumentar límite",
                    tint = GoalGreen
                )
            }
        }

        // Información del objetivo semanal calculado automáticamente.
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = GoalGreenLight
            ),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "▦",
                    color = GoalGreen,
                    style = MaterialTheme.typography.headlineSmall
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Límite semanal automático: ${
                            formatGoalTime(weeklyGoalMinutes)
                        }",
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF245B4F)
                    )

                    Text(
                        text = "Se calcula solo: tu limite diario × 7.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF42665E)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Acciones para guardar o cancelar.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Cancelar")
            }

            Button(
                onClick = { onSave(selectedGoalMinutes) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoalGreen
                )
            ) {
                Text("Guardar")
            }
        }

        // Resumen del objetivo seleccionado.
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFF3F1F5)
            ),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Límite de hoy",
                    fontWeight = FontWeight.SemiBold,
                    color = GoalPurple
                )

                Text(
                    text = "${formatGoalTime(currentGoalMinutes ?: initialGoal)} por día",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (pendingGoalMinutes != null) {
                    Text(
                        text = "Desde mañana: ${formatGoalTime(pendingGoalMinutes)} por día",
                        fontWeight = FontWeight.SemiBold,
                        color = GoalGreen
                    )
                }

                Text(
                    text = "Los cambios empiezan a regir al día siguiente: hoy se evalúa " +
                            "con el límite con el que empezaste el día.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Este límite se utilizará para evaluar tu cumplimiento y el progreso de tu erizo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Convierte minutos a un formato legible de horas y minutos.
private fun formatGoalTime(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60

    return when {
        hours > 0 && minutes > 0 -> "$hours h $minutes min"
        hours > 0 -> "$hours h"
        else -> "$minutes min"
    }
}

