package com.mhealt.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.mhealt.app.domain.model.ActivityTask

/**
 * Ícono y color de una tarea del día, según de qué trata (se busca en su título e instrucción).
 *
 * @property icon dibujo del ícono.
 * @property color color del ícono.
 * @since 0.13.0
 */
data class TaskIconStyle(val icon: ImageVector, val color: Color)

// Reglas en orden: gana la primera palabra que aparezca.
private val TaskIconRules: List<Pair<Regex, TaskIconStyle>> = listOf(
    Regex("camin|paseo") to TaskIconStyle(Icons.AutoMirrored.Filled.DirectionsWalk, Color(0xFF2E9E7B)),
    Regex("comida|bocado") to TaskIconStyle(Icons.Filled.Restaurant, Color(0xFFE8703D)),
    Regex("yoga|estira|hombros") to TaskIconStyle(Icons.Filled.AccessibilityNew, Color(0xFF8063B5)),
    Regex("dormir|noche|terminar el día") to TaskIconStyle(Icons.Filled.Bedtime, Color(0xFF4A5AA8)),
    Regex("escrib|anot|apunt|dibuj") to TaskIconStyle(Icons.Filled.EditNote, Color(0xFFB07A1F)),
    Regex("equipo|conversa|disculpa|decir que no|lo que necesitas|tono de un mensaje|responder") to
        TaskIconStyle(Icons.Filled.Forum, Color(0xFF2E7DB0)),
    Regex("amabilidad|emoción") to TaskIconStyle(Icons.Filled.Favorite, Color(0xFFD9534F)),
    Regex("escucha") to TaskIconStyle(Icons.Filled.Headphones, Color(0xFF3D8FB8)),
    Regex("naturaleza|colores|alrededor|entorno|mira") to TaskIconStyle(Icons.Filled.Park, Color(0xFF5FA36B)),
    Regex("métricas|revisa tus pausas|patrón") to TaskIconStyle(Icons.Filled.Insights, Color(0xFF2E7DB0)),
    Regex("estudi") to TaskIconStyle(Icons.AutoMirrored.Filled.MenuBook, Color(0xFF6A5ACD)),
    Regex("plan|meta|priori|criterio|problema|opciones|elige") to TaskIconStyle(Icons.Filled.Checklist, Color(0xFF00897B)),
    Regex("cuerpo|sensación|silla") to TaskIconStyle(Icons.Filled.Weekend, Color(0xFFA0522D)),
    Regex("respir") to TaskIconStyle(Icons.Filled.Air, Color(0xFF3D8FB8)),
    Regex("teléfono|app|mensaje|pantalla|digital") to TaskIconStyle(Icons.Filled.Smartphone, Color(0xFF5B6B7A)),
    Regex("espera|pausa") to TaskIconStyle(Icons.Filled.HourglassBottom, Color(0xFF8063B5)),
    Regex("atención|observa|nota|presta") to TaskIconStyle(Icons.Filled.Visibility, Color(0xFF5FA36B))
)

private val DefaultTaskIcon = TaskIconStyle(Icons.Filled.SelfImprovement, Color(0xFF2E9E7B))
private val SoftSkillsIcon = TaskIconStyle(Icons.Filled.Forum, Color(0xFF2E7DB0))

/**
 * Ícono de [task]: el de la primera regla que coincida con su título (y luego su instrucción);
 * si ninguna coincide, el de su categoría.
 *
 * @since 0.13.0
 */
fun taskIconOf(task: ActivityTask): TaskIconStyle {
    val title = task.title.lowercase()
    val instruction = task.instruction.lowercase()
    return TaskIconRules.firstOrNull { (regex, _) -> regex.containsMatchIn(title) }?.second
        ?: TaskIconRules.firstOrNull { (regex, _) -> regex.containsMatchIn(instruction) }?.second
        ?: if (task.category.equals("Habilidades blandas", ignoreCase = true)) SoftSkillsIcon else DefaultTaskIcon
}
