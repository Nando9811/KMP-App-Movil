package com.mhealt.app.ui.monitoring

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Sección "Tiempo" del monitoreo.
 * Muestra el tiempo total de uso del día seleccionado, el porcentaje
 * respecto al límite diario y la evolución de los últimos 7 días.
 *
 * @since 0.2.0
 */
@Composable
fun MonitoringScreen(
    state: MonitoringUiState,
    onSelectDay: (Int) -> Unit
) {
    val usage = state.usage
    val limitMillis = state.dailyLimitMinutes * 60_000L

    if (usage == null || !usage.hasRecords) {
        NoDataBlock(
            title = "Sin registros para este día",
            message = "No hay información disponible de ${dayShort(state.dayOffset)}. " +
                    "Eso no significa que hayas usado 0 minutos."
        )
    } else {
        val ratio = if (limitMillis > 0) usage.totalUsageMillis.toFloat() / limitMillis else 0f

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Tiempo total de uso", fontSize = 12.sp, color = MonMuted)
            Text(
                text = formatDuration(usage.totalUsageMillis),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MonInk
            )
        }

        ProgressLine(fraction = ratio, color = usageColor(ratio))

        Text(
            text = "${(ratio * 100).toInt()}% de tu límite de " +
                    formatDuration(limitMillis) +
                    if (ratio > 1f) " · superado" else "",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            fontSize = 12.sp,
            color = if (ratio > 1f) MonCoral else MonMuted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }

    SectionTitle(weekTitle(state.weekDays.map { it.dayOffset }))
    DayBarChart(
        bars = state.weekDays.map { day ->
            // Cada día se colorea con el límite que regía ese día.
            val dayLimitMillis = day.limitMinutes * 60_000L
            BarItem(
                dayOffset = day.dayOffset,
                label = dayLetter(day.dayOffset),
                value = day.usageMillis.toFloat(),
                color = usageColor(
                    if (dayLimitMillis > 0) day.usageMillis.toFloat() / dayLimitMillis else 0f
                ),
                selected = day.dayOffset == state.dayOffset,
                hasData = day.hasUsageRecords,
                enabled = day.dayOffset in 0..MonitoringViewModel.MAX_DAY_OFFSET
            )
        },
        onBarClick = onSelectDay
    )
    UsageLegend()
    Text(
        text = "Toca una barra para ver ese día.",
        modifier = Modifier.padding(top = 8.dp),
        fontSize = 11.sp,
        color = MonMuted
    )
}
