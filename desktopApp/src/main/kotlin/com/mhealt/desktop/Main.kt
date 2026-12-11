package com.mhealt.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.loadXmlImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.PetMood
import com.mhealt.app.domain.model.pet.PetType
import kotlinx.coroutines.launch
import org.xml.sax.InputSource

// ---------- Colores de Equilibria ----------
private val Ink = Color(0xFF1D2B2A)
private val Teal = Color(0xFF2F7A6D)
private val TealDark = Color(0xFF1F5E52)
private val TealSoft = Color(0xFFE3F1EC)
private val Ground = Color(0xFFF4F5F1)
private val Muted = Color(0xFF5C6664)
private val Amber = Color(0xFFE8B04B)
private val Red = Color(0xFFC0392B)

private val EquilibriaColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = TealSoft,
    onPrimaryContainer = TealDark,
    secondary = Amber,
    background = Ground,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = Muted
)

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Equilibria",
        state = rememberWindowState(width = 1120.dp, height = 780.dp)
    ) {
        MaterialTheme(colorScheme = EquilibriaColors) { EquilibriaApp() }
    }
}

private enum class Section(val label: String, val letter: String) {
    INICIO("Inicio", "I"),
    TAREAS("Tareas", "T"),
    PROGRESO("Progreso", "P"),
    PERFIL("Perfil", "Y")
}

@Composable
fun EquilibriaApp() {
    val state = remember { AppState() }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var section by remember { mutableStateOf(Section.INICIO) }

    LaunchedEffect(Unit) { state.start() }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); state.message = null }
    }

    Row(Modifier.fillMaxSize().background(Ground)) {
        NavigationRail(containerColor = Ink, modifier = Modifier.fillMaxHeight()) {
            Text(
                "Equilibria",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier.padding(vertical = 20.dp)
            )
            Section.entries.forEach { item ->
                NavigationRailItem(
                    selected = section == item,
                    onClick = { section = item },
                    icon = {
                        Box(
                            Modifier.size(30.dp).clip(CircleShape)
                                .background(if (section == item) Teal else Color(0xFF2F4A45)),
                            contentAlignment = Alignment.Center
                        ) { Text(item.letter, color = Color.White, fontWeight = FontWeight.Bold) }
                    },
                    label = { Text(item.label, color = Color(0xFFD3DDD9)) }
                )
            }
        }
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                when (section) {
                    Section.INICIO -> HomeScreen(state) { scope.launch { it() } }
                    Section.TAREAS -> TasksScreen(state) { scope.launch { it() } }
                    Section.PROGRESO -> ProgressScreen(state)
                    Section.PERFIL -> ProfileScreen(state)
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
        }
    }
}

// ---------- Inicio ----------

@Composable
private fun HomeScreen(state: AppState, run: (suspend () -> Unit) -> Unit) {
    Title("Hola", "Así va tu día con ${state.petName}")
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Panel(Modifier.weight(1f)) {
            PetPicture(state.petType, state.mood, Modifier.fillMaxWidth().height(220.dp))
            Text("${state.petName} está ${state.mood.label.lowercase()}", fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
            Text(state.mood.message, color = Muted)
        }
        Panel(Modifier.weight(1f)) {
            Text("Uso de hoy", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(hours(state.usageMinutes) + " de " + hours(state.limitMinutes), fontSize = 30.sp, fontWeight = FontWeight.Bold)
            val ratio = state.usageMinutes.toFloat() / state.limitMinutes
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                color = usageColor(ratio),
                trackColor = Color(0xFFEEF0EC),
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
            )
            Text(
                "En escritorio no se puede medir el celular: mueve el control para simular el uso de hoy.",
                color = Muted, fontSize = 13.sp
            )
            Slider(
                value = state.usageMinutes.toFloat(),
                onValueChange = { state.updateUsage(it.toInt()) },
                valueRange = 0f..720f
            )
            Button(onClick = { run { state.claimLimitBonus() } }, enabled = !state.progress.limitMet) {
                Text(if (state.progress.limitMet) "Bono de hoy reclamado" else "Reclamar bono por cumplir el límite")
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Stat(Modifier.weight(1f), "Puntos de hoy", "${state.progress.points} / 100")
        Stat(Modifier.weight(1f), "Nivel", "${state.level.level.number} · ${state.level.level.title}")
        Stat(Modifier.weight(1f), "Racha", "${state.streak.current} días")
        Stat(Modifier.weight(1f), "Insignias", "${state.earnedBadges.size} de ${Badge.entries.size}")
    }
    Panel {
        Text("Últimos 7 días", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        UsageChart(state.usageWeek, state.limitMinutes)
    }
}

@Composable
private fun UsageChart(values: List<Int>, limit: Int) {
    val max = (values + limit).max().coerceAtLeast(1) * 1.1f
    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        val gap = 16.dp.toPx()
        val barWidth = (size.width - gap * (values.size - 1)) / values.size
        values.forEachIndexed { i, v ->
            val h = size.height * v / max
            drawRoundRect(
                color = usageColor(v.toFloat() / limit),
                topLeft = Offset(i * (barWidth + gap), size.height - h),
                size = androidx.compose.ui.geometry.Size(barWidth, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
            )
        }
        val y = size.height - size.height * limit / max
        drawLine(Red, Offset(0f, y), Offset(size.width, y), strokeWidth = 3f)
    }
    Text("La línea roja es tu límite diario. El último día es hoy.", color = Muted, fontSize = 13.sp)
}

// ---------- Tareas ----------

private enum class TaskFilter(val label: String) {
    TODAS("Todas"),
    MINDFULNESS("Mindfulness"),
    OTRAS("Otras tareas");

    fun matches(task: ActivityTask): Boolean {
        val isMindfulness = task.category.equals("Mindfulness", ignoreCase = true)
        return when (this) {
            TODAS -> true
            MINDFULNESS -> isMindfulness
            OTRAS -> !isMindfulness
        }
    }
}

@Composable
private fun TasksScreen(state: AppState, run: (suspend () -> Unit) -> Unit) {
    Title("Tareas del día", "2 fáciles, 2 medias y 1 difícil para descansar del celular")
    var filter by remember { mutableStateOf(TaskFilter.TODAS) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TaskFilter.entries.forEach { f ->
            val count = state.tasks.count { f.matches(it) }
            FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text("${f.label} ($count)") })
        }
    }
    val visible = state.tasks.filter { filter.matches(it) }
    if (visible.isEmpty()) Text("No hay tareas en esta categoría hoy.", color = Muted)
    visible.forEach { task -> TaskRow(task, task.id in state.progress.completedTaskIds) { run { state.completeTask(task) } } }

    Panel {
        Text("Pausas y respiración", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { run { state.pause(5) } }) { Text("Pausa de 5 min") }
            OutlinedButton(onClick = { run { state.pause(10) } }) { Text("Pausa de 10 min") }
            OutlinedButton(onClick = { run { state.breathing() } }) { Text("Respiración guiada") }
        }
        Text("Pausas hoy: ${state.progress.pauses}", color = Muted, fontSize = 13.sp)
    }

    Panel {
        Text("Tarea personal (5 puntos)", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        var title by remember { mutableStateOf("") }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("¿Qué hiciste sin el celular?") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { val t = title; title = ""; run { state.personalTask(t) } }) { Text("Registrar") }
        }
        state.progress.personalTaskTitles.forEach { Text("• $it", color = Muted) }
    }
}

@Composable
private fun TaskRow(task: ActivityTask, done: Boolean, onDone: () -> Unit) {
    val totalSeconds = task.durationMinutes * 60
    var started by remember(task.id) { mutableStateOf(false) }
    var running by remember(task.id) { mutableStateOf(false) }
    var elapsed by remember(task.id) { mutableStateOf(0) }

    LaunchedEffect(running, task.id) {
        while (running && elapsed < totalSeconds) {
            kotlinx.coroutines.delay(1000)
            elapsed++
        }
        if (elapsed >= totalSeconds) running = false
    }

    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(difficultyLabel(task))
                    Chip("${task.category} · ${task.durationMinutes} min")
                }
                Text(task.title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(task.instruction, color = Muted, fontSize = 14.sp)
            }
            if (done) {
                Text("Hecha", color = TealDark, fontWeight = FontWeight.SemiBold)
            } else if (!started) {
                Button(onClick = { started = true; running = true }) { Text("Iniciar tarea") }
            } else {
                Button(onClick = onDone) { Text("Completar +${task.points}") }
            }
        }
        if (started && !done) {
            val finished = elapsed >= totalSeconds
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                TimerDial(elapsed, totalSeconds, Modifier.size(130.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (finished) "¡Tiempo cumplido!" else if (running) "Tarea en curso" else "En pausa",
                        fontWeight = FontWeight.SemiBold, color = TealDark
                    )
                    Text("Transcurrido: ${clock(elapsed)} de ${clock(totalSeconds)}", color = Muted, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!finished) {
                            OutlinedButton(onClick = { running = !running }) { Text(if (running) "Pausar" else "Reanudar") }
                        }
                        OutlinedButton(onClick = { elapsed = 0; running = true }) { Text("Reiniciar") }
                    }
                }
            }
        }
    }
}

/** Cronómetro circular: el arco se llena con el tiempo y al centro va el tiempo restante. */
@Composable
private fun TimerDial(elapsed: Int, total: Int, modifier: Modifier) {
    val fraction = if (total == 0) 1f else (elapsed.toFloat() / total).coerceIn(0f, 1f)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = TealSoft, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke)
            )
            drawArc(
                color = if (fraction >= 1f) Amber else Teal, startAngle = -90f, sweepAngle = 360f * fraction, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(clock((total - elapsed).coerceAtLeast(0)), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("restante", fontSize = 11.sp, color = Muted)
        }
    }
}

private fun clock(seconds: Int): String = "%02d:%02d".format(seconds / 60, seconds % 60)

// ---------- Progreso ----------

@Composable
private fun ProgressScreen(state: AppState) {
    Title("Progreso", "Nivel, racha e insignias")
    Panel {
        val lv = state.level
        Text("Nivel ${lv.level.number}: ${lv.level.title}", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        LinearProgressIndicator(
            progress = { lv.fraction },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
        )
        Text(
            if (lv.isMaxLevel) "Nivel máximo alcanzado" else "${lv.totalPoints} puntos · faltan ${lv.pointsToNext} para el siguiente",
            color = Muted
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Stat(Modifier.weight(1f), "Racha actual", "${state.streak.current} días")
        Stat(Modifier.weight(1f), "Mejor racha", "${state.streak.best} días")
        Stat(Modifier.weight(1f), "Hoy", if (state.streak.activeToday) "Activa" else "Pendiente")
    }
    Panel {
        Text("Insignias", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Badge.entries.filter { it.isAvailable }.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { badge -> BadgeTile(badge, badge in state.earnedBadges, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BadgeTile(badge: Badge, earned: Boolean, modifier: Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).background(if (earned) TealSoft else Color(0xFFF4F5F1)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(if (earned) Teal else Color(0xFFCBD2CC)),
            contentAlignment = Alignment.Center
        ) { Text("${badge.number}", color = Color.White, fontWeight = FontWeight.Bold) }
        Column {
            Text(badge.title, fontWeight = FontWeight.SemiBold, color = if (earned) TealDark else Ink)
            Text(badge.requirement, fontSize = 12.sp, color = Muted)
        }
    }
}

// ---------- Perfil ----------

@Composable
private fun ProfileScreen(state: AppState) {
    Title("Perfil", "Tu mascota y tu límite diario")
    Panel {
        Text("Mascota", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PetType.entries.forEach { type ->
                FilterChip(selected = state.petType == type, onClick = { state.choosePet(type) }, label = { Text(type.label) })
            }
        }
        OutlinedTextField(
            value = state.petName,
            onValueChange = { if (it.length <= 15) state.petName = it },
            label = { Text("Nombre de la mascota") },
            singleLine = true,
            modifier = Modifier.widthIn(max = 360.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PetMood.entries.forEach { m -> PetPicture(state.petType, m, Modifier.size(120.dp)) }
        }
    }
    Panel {
        Text("Límite diario: ${hours(state.limitMinutes)}", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Slider(
            value = state.limitMinutes.toFloat(),
            onValueChange = { state.limitMinutes = (it / 30).toInt().coerceAtLeast(2) * 30 },
            valueRange = 60f..720f
        )
        Text("Entre 1 y 12 horas, en pasos de 30 minutos.", color = Muted, fontSize = 13.sp)
    }
}

// ---------- Piezas comunes ----------

@Composable
private fun Title(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Text(subtitle, color = Muted)
    }
}

@Composable
private fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun Stat(modifier: Modifier, label: String, value: String) {
    Panel(modifier) {
        Text(label, color = Muted, fontSize = 13.sp)
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Chip(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        color = TealDark,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(TealSoft).padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

/** Dibujo de la mascota: usa los mismos vectores de Android (res/drawable). */
@Composable
private fun PetPicture(type: PetType, mood: PetMood, modifier: Modifier) {
    val density = LocalDensity.current
    val vector = remember(type, mood) { loadPet(type, mood, density) }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (vector != null) {
            Image(rememberVectorPainter(vector), contentDescription = "${type.label} ${mood.label}", modifier = Modifier.fillMaxSize())
        } else {
            Box(Modifier.size(96.dp).clip(CircleShape).background(TealSoft))
        }
    }
}

private fun loadPet(type: PetType, mood: PetMood, density: Density): ImageVector? = runCatching {
    val path = "drawable/${type.name.lowercase()}_${mood.name.lowercase()}.xml"
    val stream = Thread.currentThread().contextClassLoader.getResourceAsStream(path) ?: return null
    stream.use { loadXmlImageVector(InputSource(it), density) }
}.getOrNull()

private fun difficultyLabel(task: ActivityTask) = when (task.difficulty.name) {
    "EASY" -> "Fácil +${task.points}"
    "MEDIUM" -> "Media +${task.points}"
    else -> "Difícil +${task.points}"
}

private fun usageColor(ratio: Float): Color = when {
    ratio >= 1f -> Red
    ratio >= 0.8f -> Amber
    else -> Teal
}

private fun hours(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (m == 0) "$h h" else "$h h $m min"
}
