package com.mhealt.app.ui.monitoring

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val MAX_APPS = 10

/**
 * Sección "Apps y horarios" del monitoreo.
 * Muestra las aplicaciones usadas en el día seleccionado, su tiempo,
 * la franja en la que más se usaron y el resumen por franjas horarias.
 *
 * @since 0.2.0
 */
@Composable
fun AppUsageScreen(state: MonitoringUiState) {
    val context = LocalContext.current
    val apps = state.apps

    if (apps == null || !apps.hasRecords) {
        NoDataBlock(
            title = "Sin registros para este día",
            message = "No hay aplicaciones registradas de ${dayShort(state.dayOffset)}."
        )
        return
    }

    SectionTitle("Aplicaciones utilizadas")

    val shown = apps.applications.take(MAX_APPS)
    shown.forEachIndexed { index, app ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(packageName = app.packageName, context = context)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    fontSize = 14.sp,
                    color = MonInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (app.mainPeriodName != null) {
                    Text(
                        text = "Más uso por la ${app.mainPeriodName.lowercase()}",
                        fontSize = 11.sp,
                        color = MonMuted
                    )
                }
            }
            Text(
                text = formatDuration(app.usageMillis),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MonInk
            )
        }
        if (index < shown.lastIndex) RowDivider()
    }

    val hidden = apps.applications.size - shown.size
    if (hidden > 0) {
        Text(
            text = if (hidden == 1) {
                "y 1 aplicación más con menos uso."
            } else {
                "y $hidden aplicaciones más con menos uso."
            },
            modifier = Modifier.padding(top = 6.dp),
            fontSize = 11.sp,
            color = MonMuted
        )
    }

    SectionTitle("Resumen por franjas")

    val maxPeriod = apps.periods.maxOfOrNull { it.usageMillis }?.takeIf { it > 0 } ?: 1L
    val busiest = apps.periods.maxByOrNull { it.usageMillis }

    apps.periods.forEach { period ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = period.periodName,
                modifier = Modifier.width(78.dp),
                fontSize = 12.sp,
                color = MonInk
            )
            Column(modifier = Modifier.weight(1f)) {
                ProgressLine(
                    fraction = period.usageMillis.toFloat() / maxPeriod,
                    color = MonTeal,
                    height = 8
                )
            }
            Text(
                text = formatDuration(period.usageMillis),
                modifier = Modifier
                    .width(78.dp)
                    .padding(start = 8.dp),
                fontSize = 11.sp,
                color = MonMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.End
            )
        }
    }

    Text(
        text = "Madrugada 0–6 h · Mañana 6–12 h · Tarde 12–18 h · Noche 18–24 h",
        modifier = Modifier.padding(top = 6.dp),
        fontSize = 10.sp,
        color = MonMuted
    )

    if (busiest != null && busiest.usageMillis > 0) {
        Text(
            text = "Usas más el teléfono en la ${busiest.periodName.lowercase()}.",
            modifier = Modifier.padding(top = 10.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MonTeal
        )
    }
}
