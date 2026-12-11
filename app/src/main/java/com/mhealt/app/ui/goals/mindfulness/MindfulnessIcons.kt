package com.mhealt.app.ui.goals.mindfulness

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.KingBed
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsGymnastics
import androidx.compose.material.icons.filled.Stairs
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.mhealt.app.domain.model.mindfulness.MindfulnessCategory
import com.mhealt.app.domain.model.mindfulness.MindfulnessTask

/**
 * Colores e ícono de cada grupo de mindfulness (0.16.0).
 *
 * @property color color principal (ícono y acentos).
 * @property light fondo claro de las tarjetas del grupo.
 * @property icon ícono del grupo.
 */
data class MindfulnessStyle(val color: Color, val light: Color, val icon: ImageVector)

/** Estilo de un grupo. */
fun styleOf(category: MindfulnessCategory): MindfulnessStyle = when (category) {
    MindfulnessCategory.ESCANEO_CORPORAL ->
        MindfulnessStyle(Color(0xFF3D8FB8), Color(0xFFE2F1F8), Icons.Filled.AccessibilityNew)
    MindfulnessCategory.YOGA ->
        MindfulnessStyle(Color(0xFF8063B5), Color(0xFFEDE7F8), Icons.Filled.SelfImprovement)
    MindfulnessCategory.TAICHI ->
        MindfulnessStyle(Color(0xFF2E9E7B), Color(0xFFDFF3EC), Icons.Filled.Spa)
    MindfulnessCategory.ESTIRAMIENTOS ->
        MindfulnessStyle(Color(0xFFE0703A), Color(0xFFFCEADF), Icons.Filled.SportsGymnastics)
    MindfulnessCategory.RELAJACION_MUSCULAR ->
        MindfulnessStyle(Color(0xFF4A5AA8), Color(0xFFE4E7F6), Icons.Filled.Hotel)
    MindfulnessCategory.TAREAS_HOGAR ->
        MindfulnessStyle(Color(0xFFB7791F), Color(0xFFF8EEDB), Icons.Filled.CleaningServices)
}

/**
 * Logo de cada tarea, como el de las insignias: un ícono relacionado con lo que se hace
 * (el sol para el saludo al sol, una nube para "manos como nubes", una taza para la bebida caliente…).
 */
fun iconOf(task: MindfulnessTask): ImageVector = when (task.id) {
    1 -> Icons.Filled.AccessibilityNew
    2 -> Icons.Filled.Landscape
    3 -> Icons.Filled.Bedtime
    4 -> Icons.Filled.PanTool
    5 -> Icons.AutoMirrored.Filled.DirectionsWalk
    6 -> Icons.Filled.Psychology
    7 -> Icons.Filled.WbSunny
    8 -> Icons.Filled.Terrain
    9 -> Icons.Filled.Pets
    10 -> Icons.Filled.ChildCare
    11 -> Icons.Filled.Park
    12 -> Icons.Filled.NightsStay
    13 -> Icons.Filled.Autorenew
    14 -> Icons.Filled.Spa
    15 -> Icons.Filled.Air
    16 -> Icons.Filled.Cloud
    17 -> Icons.Filled.OpenInFull
    18 -> Icons.Filled.Stairs
    19 -> Icons.Filled.Public
    20 -> Icons.Filled.Face
    21 -> Icons.Filled.Loop
    22 -> Icons.Filled.BackHand
    23 -> Icons.Filled.Height
    24 -> Icons.Filled.ArrowDownward
    25 -> Icons.Filled.Chair
    26 -> Icons.Filled.DoorFront
    27 -> Icons.Filled.Straighten
    28 -> Icons.Filled.Hotel
    29 -> Icons.Filled.FrontHand
    30 -> Icons.Filled.SentimentSatisfied
    31 -> Icons.Filled.KeyboardDoubleArrowDown
    32 -> Icons.Filled.KingBed
    33 -> Icons.Filled.ViewModule
    34 -> Icons.Filled.Restaurant
    35 -> Icons.Filled.Bed
    36 -> Icons.Filled.LocalFlorist
    37 -> Icons.Filled.CleaningServices
    38 -> Icons.Filled.Checkroom
    39 -> Icons.Filled.Inventory2
    40 -> Icons.Filled.LocalCafe
    else -> styleOf(task.category).icon
}
