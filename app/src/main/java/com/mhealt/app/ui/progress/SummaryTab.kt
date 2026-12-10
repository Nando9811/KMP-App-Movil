package com.mhealt.app.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mhealt.app.domain.model.DayStats
import com.mhealt.app.domain.model.GoalStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SpanishLocale = Locale("es", "CO")
private val Green = Color(0xFF2E9B6B)
private val Amber = Color(0xFFE0A100)
private val Coral = Color(0xFFD9534F)
private val NoData = Color(0xFFD9D4DE)

// Días con uso dentro del límite que se esperan en una semana (regla del reto semanal).
private const val WEEK_GOAL_DAYS = 5

/**
 * Progreso > Resumen.
 * Día: tiempo total, activaciones, actividades, puntos y objetivo diario.
 * Semana: totales, promedio, días dentro del objetivo y gráfico de barras.
 *
 * @since 0.9.0
 */
@Composable
fun SummaryTab(
    summaryViewModel: SummaryViewModel = viewModel()
) {
    val uiState by summaryViewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { summaryViewModel.refresh() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = uiState.mode == SummaryMode.DAY,
                onClick = { summaryViewModel.selectMode(SummaryMode.DAY) },
                label = { Text("Día") }
            )
            FilterChip(
                selected = uiState.mode == SummaryMode.WEEK,
                onClick = { summaryViewModel.selectMode(SummaryMode.WEEK) },
                label = { Text("Semana") }
            )
        }

        PeriodNavigator(
            uiState = uiState,
            onPrevious = summaryViewModel::previous,
            onNext = summaryViewModel::next
        )

        when {
            uiState.isLoading -> InfoText("Cargando tu resumen…")
            uiState.loadError -> InfoText("No pude cargar tu resumen. Revisa tu conexión.")
            uiState.mode == SummaryMode.DAY -> DaySummary(uiState)
            else -> WeekSummary(uiState)
        }
    }
}

@Composable
private fun PeriodNavigator(
    uiState: SummaryUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val (title, subtitle) = if (uiState.mode == SummaryMode.DAY) {
        val date = uiState.selectedDay?.date ?: LocalDate.now()
        dayTitle(date) to date.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", SpanishLocale))
    } else {
        val week = uiState.weekDays
        val title = when (uiState.weekOffset) {
            0 -> "Últimos 7 días"
            1 -> "Semana anterior"
            else -> "Hace ${uiState.weekOffset} semanas"
        }
        val range = if (week.isEmpty()) "" else
            "${shortDate(week.first().date)} – ${shortDate(week.last().date)}"
        title to range
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevious, enabled = uiState.canGoBack) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Anterior")
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onNext, enabled = uiState.canGoForward) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Siguiente")
            }
        }
    }
}

@Composable
private fun DaySummary(uiState: SummaryUiState) {
    val day = uiState.selectedDay ?: return
    val summary = uiState.summary

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(
            value = day.usageMinutes?.let { formatMinutes(it) } ?: "Sin datos",
            label = "Tiempo total",
            modifier = Modifier.weight(1f)
        )
        StatTile(
            value = day.screenActivations?.toString() ?: "—",
            label = "Activaciones",
            modifier = Modifier.weight(1f)
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(summary.activities.toString(), "Actividades", Modifier.weight(1f))
        StatTile("+${summary.points}", "Puntos", Modifier.weight(1f))
    }

    DailyGoalCard(day = day, limitMinutes = day.limitMinutes ?: uiState.limitMinutes)
}

@Composable
private fun DailyGoalCard(day: DayStats, limitMinutes: Int) {
    val status = GoalStatus.from(day.usageMinutes, limitMinutes)
    val minutes = day.usageMinutes ?: 0
    val percent = if (limitMinutes > 0) minutes * 100 / limitMinutes else 0
    val isToday = day.date == LocalDate.now()

    Card(colors = CardDefaults.cardColors(containerColor = statusColor(status).copy(alpha = 0.12f))) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Objetivo diario",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(status)
            }

            if (status == GoalStatus.NO_DATA) {
                Text("No hay registros de uso de este día.", style = MaterialTheme.typography.bodyMedium)
                return@Column
            }

            Text(
                text = "Resultado: ${formatMinutes(minutes)} de ${formatMinutes(limitMinutes)} ($percent %)",
                style = MaterialTheme.typography.bodyMedium
            )
            LinearProgressIndicator(
                progress = { (minutes.toFloat() / limitMinutes).coerceIn(0f, 1f) },
                color = statusColor(status),
                trackColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            val remaining = limitMinutes - minutes
            Text(
                text = when {
                    remaining < 0 -> "Te pasaste por ${formatMinutes(-remaining)}."
                    isToday -> "Te quedan ${formatMinutes(remaining)} dentro de tu objetivo."
                    else -> "Quedaste ${formatMinutes(remaining)} por debajo de tu límite. ¡Bien!"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeekSummary(uiState: SummaryUiState) {
    val summary = uiState.summary

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(formatMinutes(summary.totalMinutes), "Tiempo total", Modifier.weight(1f))
        StatTile(formatMinutes(summary.averageMinutes), "Promedio diario", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(summary.screenActivations.toString(), "Activaciones", Modifier.weight(1f))
        StatTile(summary.activities.toString(), "Actividades", Modifier.weight(1f))
        StatTile("+${summary.points}", "Puntos", Modifier.weight(1f))
    }

    // Días dentro del objetivo.
    val reached = summary.daysWithinLimit >= WEEK_GOAL_DAYS
    Card(
        colors = CardDefaults.cardColors(
            containerColor = (if (reached) Green else Amber).copy(alpha = 0.12f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Días dentro del objetivo: ${summary.daysWithinLimit} de ${summary.daysWithUsage}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            LinearProgressIndicator(
                progress = {
                    if (summary.daysWithUsage == 0) 0f
                    else summary.daysWithinLimit.toFloat() / summary.daysWithUsage
                },
                color = if (reached) Green else Amber,
                trackColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Text(
                text = "Tu objetivo diario es de ${formatMinutes(uiState.limitMinutes)}. " +
                        if (reached) "¡Semana cumplida!" else "Meta: al menos $WEEK_GOAL_DAYS de 7 días.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Text(
        text = "EVOLUCIÓN DE LA SEMANA",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    WeekBarChart(days = uiState.weekDays, limitMinutes = uiState.limitMinutes)
}

// Barras por día; la línea marca el límite diario. Si el límite cambió en la
// semana, cada barra lleva una marca con el límite de su día (0.13.0).
@Composable
private fun WeekBarChart(days: List<DayStats>, limitMinutes: Int) {
    val chartHeight = 140.dp
    val maxUsage = days.maxOfOrNull { it.usageMinutes ?: 0 } ?: 0
    val maxLimit = days.maxOfOrNull { it.limitMinutes ?: limitMinutes } ?: limitMinutes
    val scale = maxOf(maxUsage, (maxLimit * 1.2f).toInt(), 1)
    val limitFraction = limitMinutes.toFloat() / scale
    val sameLimit = days.all { (it.limitMinutes ?: limitMinutes) == limitMinutes }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEach { day ->
                    val minutes = day.usageMinutes
                    val dayLimit = day.limitMinutes ?: limitMinutes
                    val fraction = if (minutes == null) 0.03f
                    else (minutes.toFloat() / scale).coerceIn(0.03f, 1f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(chartHeight),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(chartHeight * fraction)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(statusColor(GoalStatus.from(minutes, dayLimit)))
                        )
                        if (!sameLimit) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = chartHeight * (1f - dayLimit.toFloat() / scale))
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                            )
                        }
                    }
                }
            }

            // Línea del límite diario (si fue el mismo toda la semana).
            if (sameLimit) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = chartHeight * (1f - limitFraction))
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { day ->
                Text(
                    text = day.date.format(DateTimeFormatter.ofPattern("EEEEE\nd", SpanishLocale))
                        .uppercase(SpanishLocale),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant)
            )
            Text(
                text = (if (sameLimit) "  Límite diario (${formatMinutes(limitMinutes)}) · " else "  Límite de cada día · ") +
                        "verde: cómodo · amarillo: justo · rojo: superado",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StatusChip(status: GoalStatus) {
    Text(
        text = status.label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = statusColor(status),
        modifier = Modifier
            .background(Color.White, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp)
    )
}

@Composable
private fun InfoText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private fun statusColor(status: GoalStatus): Color = when (status) {
    GoalStatus.COMFORTABLE -> Green
    GoalStatus.TIGHT -> Amber
    GoalStatus.EXCEEDED -> Coral
    GoalStatus.NO_DATA -> NoData
}

// 204 -> "3 h 24 min", 45 -> "45 min", 240 -> "4 h"
private fun formatMinutes(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> "$rest min"
        rest == 0 -> "$hours h"
        else -> "$hours h $rest min"
    }
}

private fun dayTitle(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        else -> date.format(DateTimeFormatter.ofPattern("EEE d MMM", SpanishLocale))
            .replace(".", "")
            .replaceFirstChar { it.titlecase(SpanishLocale) }
    }
}

// "26 nov"
private fun shortDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("d MMM", SpanishLocale)).replace(".", "")