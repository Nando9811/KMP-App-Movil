package com.mhealt.app.ui.monitoring

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import kotlin.math.pow

/* ---------- colores del prototipo ---------- */

internal val MonTeal = Color(0xFF2E9E7B)
internal val MonTealLight = Color(0xFFE4F4EE)
internal val MonInk = Color(0xFF16303A)
internal val MonMuted = Color(0xFF6B7680)
internal val MonCard = Color(0xFFF6F5F1)
internal val MonBorder = Color(0xFFECEAE3)
internal val MonBlue = Color(0xFF4C8DDE)
internal val MonBlueLight = Color(0xFFEAF1FC)
internal val MonAmber = Color(0xFFE8A23D)
internal val MonAmberLight = Color(0xFFFCF1DE)
internal val MonCoral = Color(0xFFC4452D)
internal val MonCoralLight = Color(0xFFFBEAE6)

// Verde cuando hay poco uso y rojo al acercarse al límite (como en el prototipo).
/**
 * Componentes, colores y utilidades compartidas por las tres
 * secciones de monitoreo (tiempo, activaciones y apps y horarios),
 * basados en el prototipo Equilibria v8.
 *
 * @since 0.7.0
 */
internal fun usageColor(ratio: Float): Color {
    val t = ratio.coerceIn(0f, 1f).toDouble().pow(1.4).toFloat()
    return Color.hsl(
        hue = 140f * (1f - t),
        saturation = 0.62f,
        lightness = if (t < 0.5f) 0.42f else 0.44f
    )
}

/* ---------- fechas y formatos ---------- */

private val WEEK_DAYS = listOf("dom", "lun", "mar", "mié", "jue", "vie", "sáb")
private val WEEK_LETTERS = listOf("D", "L", "M", "X", "J", "V", "S")
private val MONTHS = listOf(
    "ene", "feb", "mar", "abr", "may", "jun",
    "jul", "ago", "sep", "oct", "nov", "dic"
)

private fun calendarFor(dayOffset: Int): Calendar =
    Calendar.getInstance().apply {
        timeInMillis = MonitoringViewModel.dateMillisFor(dayOffset)
    }

// "lun 30 nov"
internal fun dayShort(dayOffset: Int): String {
    val c = calendarFor(dayOffset)
    return "${WEEK_DAYS[c.get(Calendar.DAY_OF_WEEK) - 1]} " +
            "${c.get(Calendar.DAY_OF_MONTH)} ${MONTHS[c.get(Calendar.MONTH)]}"
}

// "Hoy", "Ayer" o "lun 30 nov"
internal fun dayLabel(dayOffset: Int): String = when (dayOffset) {
    0 -> "Hoy"
    1 -> "Ayer"
    else -> dayShort(dayOffset)
}

// "Esta semana", "Semana pasada" o "Semana del 23 al 29 nov" (0.13.0).
internal fun weekTitle(offsets: List<Int>): String {
    if (offsets.isEmpty()) return "Semana"
    if (0 in offsets) return "Esta semana"
    if (7 in offsets) return "Semana pasada"
    val monday = calendarFor(offsets.first())
    val sunday = calendarFor(offsets.last())
    val sameMonth = monday.get(Calendar.MONTH) == sunday.get(Calendar.MONTH)
    return "Semana del ${monday.get(Calendar.DAY_OF_MONTH)}" +
            (if (sameMonth) "" else " ${MONTHS[monday.get(Calendar.MONTH)]}") +
            " al ${sunday.get(Calendar.DAY_OF_MONTH)} ${MONTHS[sunday.get(Calendar.MONTH)]}"
}

// "L", "M", "X"...
internal fun dayLetter(dayOffset: Int): String =
    WEEK_LETTERS[calendarFor(dayOffset).get(Calendar.DAY_OF_WEEK) - 1]

// "2 h 51 min", "3 h", "45 min", "< 1 min"
internal fun formatDuration(millis: Long): String {
    if (millis in 1L until 60_000L) return "< 1 min"
    val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "$hours h $minutes min"
        hours > 0 -> "$hours h"
        else -> "$minutes min"
    }
}

/* ---------- navegador de fecha ---------- */

@Composable
internal fun DateNavigator(
    dayOffset: Int,
    enabled: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit,
    onToday: () -> Unit = {}
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MonCard)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavArrow(
                text = "‹",
                enabled = enabled && dayOffset < MonitoringViewModel.MAX_DAY_OFFSET,
                description = "Día anterior",
                onClick = onPrevious
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = enabled, onClick = onOpenPicker),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = dayLabel(dayOffset),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonInk
                )
                Text(text = dayShort(dayOffset), fontSize = 11.sp, color = MonMuted)
            }
            NavArrow(
                text = "›",
                enabled = enabled && dayOffset > 0,
                description = "Día siguiente",
                onClick = onNext
            )
        }
        Row(
            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Consultar otro día",
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = enabled, onClick = onOpenPicker)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                color = MonTeal,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            // Desde cualquier día se puede volver a hoy de un toque (0.13.0).
            if (dayOffset > 0) {
                Text(
                    text = "Volver a hoy",
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MonTeal)
                        .clickable(enabled = enabled, onClick = onToday)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun NavArrow(
    text: String,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .clickable(enabled = enabled, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 22.sp,
            color = if (enabled) MonTeal else MonTeal.copy(alpha = 0.3f)
        )
    }
}

// Hoja inferior para elegir uno de los últimos 14 días.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DayPickerSheet(
    selectedOffset: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            Text(
                text = "Consultar otro día",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MonInk
            )
            Text(
                text = "Elige el día que quieres ver.",
                fontSize = 12.sp,
                color = MonMuted,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            for (offset in 0 until 14) {
                val selected = offset == selectedOffset
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) MonTealLight else Color.Transparent)
                        .clickable { onSelect(offset) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dayLabel(offset),
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MonTeal else MonInk
                    )
                    Text(text = dayShort(offset), fontSize = 12.sp, color = MonMuted)
                }
            }
            Text(
                text = "Android solo conserva registros de los últimos días; " +
                        "si un día no tiene información, te lo indicaremos.",
                fontSize = 11.sp,
                color = MonMuted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

/* ---------- gráfico de barras ---------- */

/**
 * Una barra del gráfico de los últimos 7 días en Monitoreo.
 *
 * @property dayOffset día que representa: 0 = hoy, 1 = ayer.
 * @property label letra del día que se muestra debajo de la barra.
 * @property value valor de la barra (milisegundos de uso o número de encendidos).
 * @property color color de la barra.
 * @property selected `true` si es el día que se está viendo.
 * @property hasData `false` si Android no tiene registros de ese día; la barra se dibuja vacía.
 * @property enabled `false` para días que aún no llegan o fuera del rango consultable (0.13.0).
 * @since 0.7.0
 */
data class BarItem(
    val dayOffset: Int,
    val label: String,
    val value: Float,
    val color: Color,
    val selected: Boolean,
    val hasData: Boolean,
    val enabled: Boolean = true
)

@Composable
internal fun DayBarChart(
    bars: List<BarItem>,
    onBarClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val max = bars.maxOfOrNull { it.value }?.takeIf { it > 0f } ?: 1f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        bars.forEach { bar ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(enabled = bar.enabled) { onBarClick(bar.dayOffset) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val fraction = if (bar.hasData) {
                        (bar.value / max).coerceIn(0.04f, 1f)
                    } else {
                        0.04f
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(fraction)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(
                                if (bar.hasData) bar.color else MonBorder
                            )
                    )
                }
                Text(
                    text = bar.label,
                    modifier = Modifier.padding(top = 4.dp),
                    fontSize = 10.sp,
                    fontWeight = if (bar.selected) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        bar.selected -> MonTeal
                        bar.enabled -> MonMuted
                        else -> MonBorder
                    }
                )
            }
        }
    }
}

// Leyenda de colores: de poco uso (verde) a cerca del límite (rojo).
@Composable
internal fun UsageLegend() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "Poco uso", fontSize = 10.sp, color = MonMuted)
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).map { usageColor(it) }
                    )
                )
        )
        Text(text = "Cerca del límite", fontSize = 10.sp, color = MonMuted)
    }
}

/* ---------- barra horizontal ---------- */

@Composable
internal fun ProgressLine(fraction: Float, color: Color, height: Int = 10) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MonBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(color)
        )
    }
}

/* ---------- títulos y estados ---------- */

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MonMuted,
        letterSpacing = 0.4.sp
    )
}

@Composable
private fun HeroIcon(icon: ImageVector, background: Color, tint: Color) {
    Box(
        modifier = Modifier
            .padding(top = 16.dp, bottom = 10.dp)
            .size(64.dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(30.dp))
    }
}

@Composable
internal fun LoadingBlock() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = MonTeal)
        Text(
            text = "Consultando estadísticas...",
            fontSize = 13.sp,
            color = MonMuted,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

// Sin registros: no es lo mismo que 0 minutos de uso.
@Composable
internal fun NoDataBlock(title: String, message: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroIcon(Icons.Outlined.Schedule, MonBlueLight, MonBlue)
        Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MonInk)
        Text(
            text = message,
            fontSize = 12.sp,
            color = MonMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )
    }
}

@Composable
internal fun ErrorBlock(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroIcon(Icons.Outlined.ErrorOutline, MonCoralLight, MonCoral)
        Text(
            text = "No pudimos cargar tus datos",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MonInk
        )
        Text(
            text = message,
            fontSize = 12.sp,
            color = MonMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MonTeal)
        ) {
            Text(text = "Reintentar")
        }
    }
}

// Falta el permiso especial de acceso al uso.
@Composable
internal fun PermissionBlock(onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroIcon(Icons.Outlined.Lock, MonAmberLight, MonAmber)
        Text(
            text = "Falta el permiso de acceso al uso",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MonInk
        )
        Text(
            text = "Equilibria necesita leer las estadísticas de uso de tu dispositivo " +
                    "para mostrarte tu tiempo, activaciones y aplicaciones.",
            fontSize = 12.sp,
            color = MonMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
    }
    listOf(
        "Toca “Abrir ajustes”.",
        "Busca Equilibria en “Acceso a datos de uso”.",
        "Activa el permiso y vuelve a la app: los datos se cargan solos."
    ).forEachIndexed { index, step ->
        Row(
            modifier = Modifier.padding(bottom = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(MonTealLight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonTeal
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = step, fontSize = 12.sp, color = MonInk)
        }
    }
    Button(
        onClick = onOpenSettings,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MonTeal)
    ) {
        Text(text = "Abrir ajustes")
    }
}

/* ---------- ícono real de la aplicación ---------- */

@Composable
internal fun AppIcon(packageName: String, context: Context, size: Int = 34) {
    val iconBitmap = remember(packageName) {
        try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val width = drawable.intrinsicWidth.coerceAtLeast(1)
            val height = drawable.intrinsicHeight.coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        } catch (exception: Exception) {
            null
        }
    }

    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap,
            contentDescription = null,
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape(9.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(MonBlueLight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Android,
                contentDescription = null,
                tint = MonBlue,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun RowDivider() {
    HorizontalDivider(color = MonBorder)
}
