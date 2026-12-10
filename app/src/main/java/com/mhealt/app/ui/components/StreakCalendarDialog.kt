package com.mhealt.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mhealt.app.domain.model.StreakDayStatus
import com.mhealt.app.domain.model.StreakInfo
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val DoneColor = Color(0xFFFF8A1C)
private val ProtectedColor = Color(0xFF5B7FD6)
private val MissedColor = Color(0xFFE5E1E8)
private val MissedText = Color(0xFF8E8796)
private val SpanishLocale = Locale.forLanguageTag("es-CO")

/**
 * Calendario de la racha (0.13.0): marca, mes por mes, los días en que se cumplió la racha,
 * los que perdonó el protector y los que no se cumplió.
 *
 * Arriba muestra la llama con su intensidad actual ([StreakFlame]) y cuántos días faltan para
 * que crezca.
 *
 * @param info racha del usuario.
 * @param onDismiss cierra el calendario.
 * @param today día de hoy.
 * @since 0.13.0
 */
@Composable
fun StreakCalendarDialog(
    info: StreakInfo,
    onDismiss: () -> Unit,
    today: LocalDate = LocalDate.now()
) {
    val thisMonth = YearMonth.from(today)
    val firstMonth = info.firstDay?.let { YearMonth.from(it) } ?: thisMonth
    var monthText by rememberSaveable { mutableStateOf(thisMonth.toString()) }
    val month = YearMonth.parse(monthText)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StreakFlame(days = info.current, size = 84.dp)
                Text(
                    text = if (info.current == 1) "1 día de racha" else "${info.current} días de racha",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = flameMessage(info),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Mes con flechas para moverse entre el primer mes con actividad y el actual.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { monthText = month.minusMonths(1).toString() },
                        enabled = month.isAfter(firstMonth)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior")
                    }
                    Text(
                        text = month.month.getDisplayName(TextStyle.FULL_STANDALONE, SpanishLocale)
                            .replaceFirstChar { it.titlecase(SpanishLocale) } + " ${month.year}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(170.dp)
                    )
                    IconButton(
                        onClick = { monthText = month.plusMonths(1).toString() },
                        enabled = month.isBefore(thisMonth)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente")
                    }
                }

                MonthGrid(month = month, info = info, today = today)

                val doneThisMonth = (1..month.lengthOfMonth()).count {
                    info.statusOf(month.atDay(it), today) == StreakDayStatus.DONE
                }
                Text(
                    text = if (doneThisMonth == 1) "1 día cumplido este mes" else "$doneThisMonth días cumplidos este mes",
                    style = MaterialTheme.typography.labelLarge,
                    color = DoneColor
                )

                Legend()

                TextButton(onClick = onDismiss) { Text("Cerrar") }
            }
        }
    }
}

// Cuadrícula del mes, de lunes a domingo.
@Composable
private fun MonthGrid(month: YearMonth, info: StreakInfo, today: LocalDate) {
    val headers = listOf("L", "M", "X", "J", "V", "S", "D")
    val offset = month.atDay(1).dayOfWeek.value - 1
    val cells = List(offset) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            headers.forEach {
                Text(
                    text = it,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0 until 7) {
                    val day = week.getOrNull(i)
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (day != null) DayCell(day, info.statusOf(day, today), isToday = day == today)
                    }
                }
            }
        }
    }
}

// Un día: naranja si se cumplió, azul si lo perdonó el protector, gris con ✕ si no se cumplió.
@Composable
private fun DayCell(day: LocalDate, status: StreakDayStatus, isToday: Boolean) {
    val (background, textColor) = when (status) {
        StreakDayStatus.DONE -> DoneColor to Color.White
        StreakDayStatus.PROTECTED -> ProtectedColor.copy(alpha = 0.16f) to ProtectedColor
        StreakDayStatus.MISSED -> MissedColor to MissedText
        StreakDayStatus.PENDING, StreakDayStatus.NO_DATA, StreakDayStatus.FUTURE ->
            Color.Transparent to MaterialTheme.colorScheme.onSurface.copy(
                alpha = if (status == StreakDayStatus.FUTURE) 0.35f else 0.7f
            )
    }
    val description = when (status) {
        StreakDayStatus.DONE -> "racha cumplida"
        StreakDayStatus.PROTECTED -> "cubierto por el protector"
        StreakDayStatus.MISSED -> "racha no cumplida"
        StreakDayStatus.PENDING -> "hoy, todavía sin actividad"
        else -> ""
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(background, CircleShape)
            .then(
                if (isToday) Modifier.border(2.dp, DoneColor, CircleShape) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "${day.dayOfMonth}",
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (status == StreakDayStatus.DONE || isToday) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.semanticsDescription("${day.dayOfMonth}, $description")
        )
        val mark: ImageVector? = when (status) {
            StreakDayStatus.DONE -> Icons.Default.Check
            StreakDayStatus.PROTECTED -> Icons.Default.Shield
            StreakDayStatus.MISSED -> Icons.Default.Close
            else -> null
        }
        if (mark != null) {
            Icon(
                imageVector = mark,
                contentDescription = null,
                tint = textColor.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(11.dp)
            )
        }
    }
}

@Composable
private fun Legend() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        LegendRow(DoneColor, "Racha cumplida (hiciste al menos una tarea o pausa)")
        LegendRow(ProtectedColor.copy(alpha = 0.16f), "Día perdonado por el protector semanal")
        LegendRow(MissedColor, "Racha no cumplida")
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun LegendRow(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(14.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

private fun flameMessage(info: StreakInfo): String {
    if (info.current <= 0) {
        return if (info.best > 0) "Tu llama se apagó. Haz una tarea o pausa hoy para encenderla otra vez."
        else "Haz una tarea o pausa hoy para encender tu llama."
    }
    val next = FlameLevel.daysToNext(info.current)
    return if (next == null) "¡Tu llama está al máximo! Mejor racha: ${info.best} días."
    else if (next == 1) "Mañana tu llama se hace más fuerte si mantienes la racha."
    else "En $next días tu llama se hace más fuerte si mantienes la racha."
}

private fun Modifier.semanticsDescription(text: String): Modifier =
    this.semantics { contentDescription = text }
