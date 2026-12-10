package com.mhealt.app.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SpanishLocale = Locale("es", "CO")

/**
 * Subpestaña Actividades de Progreso: historial agrupado por día,
 * con filtros Todo, Tareas, Pausas y Recompensas (como en el prototipo).
 *
 * @since 0.8.0
 */
@Composable
fun ActivitiesTab(
    uiState: ProgressUiState,
    onFilterSelected: (HistoryFilter) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryFilter.entries.forEach { filter ->
                FilterChip(
                    selected = uiState.filter == filter,
                    onClick = { onFilterSelected(filter) },
                    label = { Text(filter.label) }
                )
            }
        }

        val items = uiState.filteredHistory

        if (items.isEmpty()) {
            Text(
                text = if (uiState.isLoading) "Cargando tu historial…"
                else "Aún no hay actividades aquí. Realiza tu primera tarea en Inicio.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
            return
        }

        val grouped = items.groupBy { it.date }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            grouped.forEach { (date, dayItems) ->
                item(key = "header_$date") {
                    Text(
                        text = dayLabel(date),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)
                    )
                }
                items(dayItems, key = { it.id }) { item ->
                    HistoryRow(item)
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(item: HistoryItem) {
    val (icon, tint, background) = kindStyle(item.kind)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(40.dp)
                .background(background, RoundedCornerShape(12.dp))
                .padding(8.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item.points?.let { points ->
            Text(
                text = if (points > 0) "+$points" else "0 pts",
                style = MaterialTheme.typography.labelLarge,
                color = if (points > 0) Color(0xFF27977C) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .background(Color(0xFFDDF3EB), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

private data class KindStyle(val icon: ImageVector, val tint: Color, val background: Color)

private fun kindStyle(kind: HistoryKind): KindStyle = when (kind) {
    HistoryKind.TASK -> KindStyle(Icons.Filled.Checklist, Color(0xFF27977C), Color(0xFFDDF3EB))
    HistoryKind.PERSONAL -> KindStyle(Icons.Filled.Person, Color(0xFF27977C), Color(0xFFDDF3EB))
    HistoryKind.PAUSE -> KindStyle(Icons.Filled.Pause, Color(0xFF8063B5), Color(0xFFEDE7F6))
    HistoryKind.BREATHING -> KindStyle(Icons.Filled.Air, Color(0xFF3D8FB8), Color(0xFFE1F2FA))
    HistoryKind.LIMIT -> KindStyle(Icons.Filled.Flag, Color(0xFFE0A100), Color(0xFFFFF3D6))
    HistoryKind.BADGE -> KindStyle(Icons.Filled.EmojiEvents, Color(0xFFE0A100), Color(0xFFFFF3D6))
}

// "2026-12-02" -> "HOY", "AYER" o "LUN 30 NOV"
private fun dayLabel(date: String): String {
    val day = runCatching { LocalDate.parse(date) }.getOrNull() ?: return date
    val today = LocalDate.now()
    return when (day) {
        today -> "HOY"
        today.minusDays(1) -> "AYER"
        else -> day.format(DateTimeFormatter.ofPattern("EEE d MMM", SpanishLocale))
            .replace(".", "")
            .uppercase(SpanishLocale)
    }
}