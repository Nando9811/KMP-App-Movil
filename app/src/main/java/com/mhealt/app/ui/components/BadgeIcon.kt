package com.mhealt.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.PetMood
import com.mhealt.app.domain.model.pet.PetType

/**
 * Ícono de una insignia, relacionado con lo que premia: caminar para el primer paso,
 * una bandera para la primera meta, aire para respirar, el sol para la mañana, la luna
 * para la noche, fuego para las rachas, etc. Las insignias que desbloquean una mascota
 * (*Semana perfecta* y *Cuerpo y mente*) muestran al gato y al perro.
 *
 * Bloqueada, se ve en gris.
 *
 * @param badge insignia.
 * @param earned `true` si ya se ganó (en color).
 * @since 0.13.0
 */
@Composable
fun BadgeIcon(badge: Badge, earned: Boolean, modifier: Modifier = Modifier) {
    val pet = PetType.entries.firstOrNull { it.unlockBadge == badge }
    if (pet != null) {
        Image(
            painter = painterResource(petImage(PetMood.FELIZ, pet)),
            contentDescription = null,
            colorFilter = if (earned) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }),
            modifier = modifier.alpha(if (earned) 1f else 0.55f)
        )
        return
    }
    val (icon, color) = badgeIconOf(badge)
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (earned) color else MaterialTheme.colorScheme.outline,
        modifier = modifier
    )
}

/** Ícono y color de cada insignia (las de mascota usan su dibujo). */
private fun badgeIconOf(badge: Badge): Pair<ImageVector, Color> = when (badge) {
    Badge.PRIMER_PASO -> Icons.AutoMirrored.Filled.DirectionsWalk to Color(0xFF2E9E7B)
    Badge.PRIMERA_META -> Icons.Filled.Flag to Color(0xFFD9534F)
    Badge.RESPIRA_HONDO -> Icons.Filled.Air to Color(0xFF3D8FB8)
    Badge.PAUSA_ACTIVA -> Icons.Filled.AccessibilityNew to Color(0xFF8063B5)
    Badge.MANANA_TRANQUILA -> Icons.Filled.WbSunny to Color(0xFFE8A23D)
    Badge.NOCHE_DESCONECTADA -> Icons.Filled.Bedtime to Color(0xFF4A5AA8)
    Badge.ENFOCADO -> Icons.Filled.CenterFocusStrong to Color(0xFFC4452D)
    Badge.SEMANA_CONSTANTE -> Icons.Filled.LocalFireDepartment to Color(0xFFE8703D)
    Badge.MENTE_EN_CALMA -> Icons.Filled.SelfImprovement to Color(0xFF5FA36B)
    Badge.RETO_SUPERADO -> Icons.Filled.EmojiEvents to Color(0xFFE0A100)
    Badge.IMPARABLE -> Icons.Filled.Bolt to Color(0xFFF2B705)
    Badge.MIRA_CUANTO_AVANZASTE -> Icons.AutoMirrored.Filled.TrendingUp to Color(0xFF2E7DB0)
    Badge.SEMANA_PERFECTA, Badge.CUERPO_Y_MENTE -> Icons.Filled.EmojiEvents to Color(0xFFE0A100)
}
