package com.mhealt.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mhealt.app.domain.model.ChallengeDayStatus
import com.mhealt.app.domain.model.WeekProgress
import com.mhealt.app.domain.model.WeeklyChallengeResult
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val Target = Color(0xFF2E7DD1)
private val TargetLight = Color(0xFFE8F1FC)
private val MetGreen = Color(0xFF2E9E6B)
private val MissedCoral = Color(0xFFE0796B)
private val PendingGray = Color(0xFFB8C3D1)

/**
 * Tarjeta "Reto semanal" de Inicio.
 *
 * Desde la 0.13.0 es más visual y con menos texto: un círculo por día
 * (verde = cumplido, coral = no cumplido, gris = por contar), una barra de
 * avance y una sola frase. Si se superó el reto, pregunta si se baja el límite.
 *
 * @since 0.11.0
 */
@Composable
fun WeeklyChallengeCard(
    modifier: Modifier = Modifier,
    refreshKey: Any? = null,
    challengeViewModel: WeeklyChallengeViewModel = viewModel()
) {
    val uiState by challengeViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { challengeViewModel.refresh() }
    LaunchedEffect(refreshKey) { challengeViewModel.refresh() }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            challengeViewModel.messageShown()
        }
    }

    val week = uiState.currentWeek

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = TargetLight)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "🎯 Reto semanal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Target,
                    modifier = Modifier.weight(1f)
                )
                if (week != null && week.availableDays > 0) {
                    CountChip(week)
                }
            }

            if (week == null) {
                Text("Cargando tu reto…", style = MaterialTheme.typography.bodySmall)
            } else {
                WeekDays(week)
                if (week.availableDays > 0) {
                    LinearProgressIndicator(
                        progress = {
                            (week.daysMet.toFloat() / week.requiredDays).coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (week.passed) MetGreen else Target,
                        trackColor = Color.White,
                        strokeCap = StrokeCap.Round,
                        drawStopIndicator = {}
                    )
                }
                Text(
                    text = if (week.passed) {
                        "¡Reto superado! Cada día extra también suma."
                    } else {
                        "Cumple tu límite ${week.requiredDays} días esta semana."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    val proposal = uiState.pendingProposal
    if (uiState.showProposal && proposal != null) {
        ProposalDialog(
            proposal = proposal,
            currentLimitMinutes = uiState.currentLimitMinutes,
            isSaving = uiState.savingDecision,
            onAccept = challengeViewModel::acceptProposal,
            onKeep = challengeViewModel::keepLimit,
            onPostpone = challengeViewModel::postponeProposal
        )
    }
}

// "3 de 5" o "Superado" en una pastilla.
@Composable
private fun CountChip(week: WeekProgress) {
    Text(
        text = if (week.passed) "✓ ${week.daysMet} de ${week.requiredDays}"
        else "${week.daysMet} de ${week.requiredDays}",
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (week.passed) MetGreen else Color.White)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        color = if (week.passed) Color.White else Target,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold
    )
}

// Un círculo por día con la inicial; hoy lleva un borde.
@Composable
private fun WeekDays(week: WeekProgress) {
    val locale = Locale.forLanguageTag("es-CO")
    val today = LocalDate.now()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        week.days.forEach { (day, status) ->
            val letter = day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale).uppercase(locale)
            val (fill, textColor) = when (status) {
                ChallengeDayStatus.MET -> MetGreen to Color.White
                ChallengeDayStatus.MISSED -> MissedCoral to Color.White
                ChallengeDayStatus.PENDING -> Color.White to PendingGray
                ChallengeDayStatus.NOT_COUNTED -> Color.Transparent to PendingGray
            }
            val statusText = when (status) {
                ChallengeDayStatus.MET -> "cumplido"
                ChallengeDayStatus.MISSED -> "no cumplido"
                ChallengeDayStatus.PENDING -> "por contar"
                ChallengeDayStatus.NOT_COUNTED -> "no cuenta"
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .then(
                        if (day == today) Modifier.border(2.dp, Target, CircleShape)
                        else Modifier
                    )
                    .semantics {
                        contentDescription =
                            "${day.dayOfWeek.getDisplayName(TextStyle.FULL, locale)}: $statusText"
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when (status) {
                        ChallengeDayStatus.MET -> "✓"
                        ChallengeDayStatus.MISSED -> "✕"
                        else -> letter
                    },
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ProposalDialog(
    proposal: WeeklyChallengeResult,
    currentLimitMinutes: Int,
    isSaving: Boolean,
    onAccept: () -> Unit,
    onKeep: () -> Unit,
    onPostpone: () -> Unit
) {
    val newLimit = proposal.proposedLimitMinutes ?: return

    AlertDialog(
        onDismissRequest = { if (!isSaving) onPostpone() },
        title = { Text("🏆 ¡Reto superado!") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Cumpliste tu límite ${proposal.daysMet} de ${proposal.availableDays} días " +
                            "y ganaste la insignia \"Reto superado\"."
                )
                Text(
                    "¿Bajamos tu límite de ${formatMinutes(currentLimitMinutes)} a " +
                            "${formatMinutes(newLimit)} desde mañana?",
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Button(onClick = onAccept, enabled = !isSaving) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Aceptar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onKeep, enabled = !isSaving) {
                Text("Mantener")
            }
        }
    )
}

// 255 -> "4 h 15 min"
private fun formatMinutes(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> "$rest min"
        rest == 0 -> "$hours h"
        else -> "$hours h $rest min"
    }
}
