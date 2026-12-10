package com.mhealt.app.ui.components

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.mhealt.app.data.local.preferences.PetAppearanceStore
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhealt.app.domain.model.PetMood
import com.mhealt.app.domain.model.UserProfile

private val Ink = Color(0xFF16303A)
private val Muted = Color(0xFF6B7680)
private val CardBg = Color(0xFFF6F5F1)
private val Border = Color(0xFFE3E1DA)
private val Teal = Color(0xFF2E9E7B)
private val TealLight = Color(0xFFE4F4EE)
private val Amber = Color(0xFFB07A1F)
private val AmberLight = Color(0xFFFCF1DE)
private val Coral = Color(0xFFC4452D)
private val CoralLight = Color(0xFFFBEAE6)

/**
 * Tarjeta de la mascota virtual en Inicio.
 * Muestra la mascota elegida (con sus accesorios y fondo, 0.13.0) con la animación y la pose de su ánimo
 * ([AnimatedPet]), un mensaje, el uso de hoy frente al límite diario
 * y los puntos acumulados.
 *
 * Antes de la 0.13.0 se llamaba `MichiCard` y mostraba al gato Michi.
 *
 * @since 0.2.0
 */
@Composable
fun PetCard(
    mood: PetMood,
    usageMinutes: Int,
    dailyLimitMinutes: Int,
    hasUsageData: Boolean,
    totalPoints: Int,
    modifier: Modifier = Modifier,
    petName: String = UserProfile.DEFAULT_PET_NAME,
    statusMessage: String? = null
) {
    val appearance by PetAppearanceStore.appearance(LocalContext.current).collectAsState()
    val (halo, tagBg, tagFg) = when (mood) {
        PetMood.FELIZ -> MoodStyle(TealLight, TealLight, Teal)
        PetMood.NORMAL -> MoodStyle(AmberLight, AmberLight, Amber)
        PetMood.TRISTE -> MoodStyle(CoralLight, CoralLight, Coral)
        PetMood.PREOCUPADO -> MoodStyle(Color(0xFFFFE2C7), Color(0xFFFFE2C7), Color(0xFFD9822B))
        PetMood.CONFUNDIDO -> MoodStyle(Color(0xFFE6ECFA), Color(0xFFE6ECFA), Color(0xFF5B7FD6))
    }
    val ratio = if (dailyLimitMinutes > 0) usageMinutes.toFloat() / dailyLimitMinutes else 0f
    val barColor = when {
        ratio < PetMood.COMFORTABLE_RATIO -> Teal
        ratio <= 1f -> Color(0xFFE8A23D)
        else -> Coral
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .padding(14.dp)
    ) {
        // Nombre y ánimo.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = petName,
                modifier = Modifier.weight(1f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            Text(
                text = "★ $totalPoints pts",
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberLight)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Amber
            )
            Text(
                text = mood.label,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tagBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = tagFg
            )
        }

        // El erizo con su animación de entrada.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            PetPortrait(
                mood = mood,
                appearance = appearance,
                size = 150.dp,
                halo = halo,
                contentDescription = "$petName ${mood.label.lowercase()}"
            )
        }

        // Mensaje del erizo.
        Text(
            text = statusMessage ?: mood.message,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            fontSize = 13.sp,
            color = Ink,
            textAlign = TextAlign.Center
        )

        // Uso de hoy frente al límite.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 4.dp)
        ) {
            Text(
                text = "Uso de tu límite diario",
                modifier = Modifier.weight(1f),
                fontSize = 12.sp,
                color = Ink
            )
            Text(
                text = if (hasUsageData) "${(ratio * 100).toInt()}%" else "—",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Border)
        ) {
            if (hasUsageData) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(barColor)
                )
            }
        }
        Text(
            text = if (hasUsageData) {
                "${formatMinutes(usageMinutes)} de ${formatMinutes(dailyLimitMinutes)}" +
                        if (ratio > 1f) " · límite superado" else ""
            } else {
                "Límite diario: ${formatMinutes(dailyLimitMinutes)}"
            },
            modifier = Modifier.padding(top = 4.dp),
            fontSize = 11.sp,
            color = if (ratio > 1f && hasUsageData) Coral else Muted
        )

        // Cómo se decide el ánimo.
        Text(
            text = "Feliz: menos del 80% del límite · Normal: 80–100% · Triste: límite superado",
            modifier = Modifier.padding(top = 8.dp),
            fontSize = 10.sp,
            color = Muted,
            lineHeight = 13.sp
        )
    }
}

private data class MoodStyle(
    val halo: Color,
    val tagBackground: Color,
    val tagColor: Color
)

// 135 -> "2 h 15 min", 240 -> "4 h", 45 -> "45 min"
private fun formatMinutes(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "$h h $m min"
        h > 0 -> "$h h"
        else -> "$m min"
    }
}
