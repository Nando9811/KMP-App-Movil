package com.mhealt.app.ui.monitoring

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
 * Sección "Activaciones" del monitoreo.
 * Muestra cuántas veces se activó la pantalla en el día seleccionado
 * y la evolución de los últimos 7 días.
 *
 * @since 0.2.0
 */
@Composable
fun ScreenFrequencyScreen(
    state: MonitoringUiState,
    onSelectDay: (Int) -> Unit
) {
    val frequency = state.frequency

    if (frequency == null || !frequency.hasRecords) {
        NoDataBlock(
            title = "Sin registros para este día",
            message = "No hay activaciones registradas de ${dayShort(state.dayOffset)}. " +
                    "Eso no significa que la pantalla no se haya encendido."
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Activaciones de pantalla", fontSize = 12.sp, color = MonMuted)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${frequency.activationCount}",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MonInk
                )
                Text(
                    text = if (frequency.activationCount == 1) " vez" else " veces",
                    modifier = Modifier.padding(bottom = 6.dp),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MonMuted
                )
            }
        }
    }

    SectionTitle(weekTitle(state.weekDays.map { it.dayOffset }))
    DayBarChart(
        bars = state.weekDays.map { day ->
            BarItem(
                dayOffset = day.dayOffset,
                label = dayLetter(day.dayOffset),
                value = day.activations.toFloat(),
                color = MonBlue,
                selected = day.dayOffset == state.dayOffset,
                hasData = day.hasActivationRecords,
                enabled = day.dayOffset in 0..MonitoringViewModel.MAX_DAY_OFFSET
            )
        },
        onBarClick = onSelectDay
    )
    Text(
        text = "Cuenta las veces que Android registra que la pantalla se enciende " +
                "y queda lista para usarse. Toca una barra para ver ese día.",
        modifier = Modifier.padding(top = 10.dp),
        fontSize = 11.sp,
        color = MonMuted
    )
}
