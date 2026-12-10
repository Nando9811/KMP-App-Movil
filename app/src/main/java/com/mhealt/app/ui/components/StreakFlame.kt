package com.mhealt.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Intensidad de la llama según los días seguidos de racha (0.13.0).
 *
 * @property scale tamaño de la llama frente al máximo.
 * @property outer color de afuera.
 * @property middle color del medio.
 * @property inner color del centro.
 * @property glow brillo alrededor (0 = sin brillo).
 * @property flickerMillis duración de un parpadeo; más corta = más viva.
 * @since 0.13.0
 */
enum class FlameLevel(
    val scale: Float,
    val outer: Color,
    val middle: Color,
    val inner: Color,
    val glow: Float,
    val flickerMillis: Int
) {
    /** Sin racha: la llama está apagada. */
    APAGADA(0.62f, Color(0xFFB9B3BE), Color(0xFFD3CED6), Color(0xFFE7E3EA), 0f, 0),
    /** 1–2 días. */
    CHISPA(0.68f, Color(0xFFFFB25B), Color(0xFFFFC978), Color(0xFFFFE6A8), 0f, 1100),
    /** 3–6 días. */
    LLAMA(0.80f, Color(0xFFFF9A2E), Color(0xFFFFB648), Color(0xFFFFDE6B), 0.18f, 950),
    /** 7–13 días. */
    FUEGO(0.90f, Color(0xFFFF7A1A), Color(0xFFFFA22E), Color(0xFFFFD23F), 0.30f, 800),
    /** 14–29 días. */
    HOGUERA(0.97f, Color(0xFFF2551D), Color(0xFFFF8A1C), Color(0xFFFFC531), 0.42f, 650),
    /** 30 días o más. */
    INFERNO(1f, Color(0xFFE0331E), Color(0xFFFF7300), Color(0xFFFFE14D), 0.55f, 520);

    /** Funciones de apoyo de [FlameLevel]. */
    companion object {
        /**
         * Nivel de la llama para [days] días seguidos.
         *
         * @param days racha actual.
         */
        fun of(days: Int): FlameLevel = when {
            days <= 0 -> APAGADA
            days < 3 -> CHISPA
            days < 7 -> LLAMA
            days < 14 -> FUEGO
            days < 30 -> HOGUERA
            else -> INFERNO
        }

        /** Días que faltan para el siguiente nivel, o `null` si ya es el máximo. */
        fun daysToNext(days: Int): Int? = when {
            days < 1 -> 1 - days
            days < 3 -> 3 - days
            days < 7 -> 7 - days
            days < 14 -> 14 - days
            days < 30 -> 30 - days
            else -> null
        }
    }
}

/**
 * Llama de la racha, dibujada y animada (0.13.0).
 *
 * Se vuelve más grande, más roja y más viva a medida que la racha crece ([FlameLevel]). Con
 * racha 0 queda apagada, gris y con un hilo de humo. Si [justLost] es `true` se ve cómo se
 * apaga: la llama se encoge y se vuelve humo.
 *
 * @param days racha actual.
 * @param modifier modificador.
 * @param size tamaño del dibujo.
 * @param justLost `true` para animar que la racha se acaba de perder.
 * @param animate `false` para un dibujo quieto (por ejemplo, en el calendario).
 * @since 0.13.0
 */
@Composable
fun StreakFlame(
    days: Int,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    justLost: Boolean = false,
    animate: Boolean = true
) {
    val level = FlameLevel.of(days)

    // Parpadeo continuo mientras está encendida.
    val transition = rememberInfiniteTransition(label = "llama")
    val flicker by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = level.flickerMillis.coerceAtLeast(600), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "parpadeo"
    )

    // Al perder la racha: de llama encendida (1) a apagada (0).
    val extinguish = remember(justLost) { Animatable(if (justLost) 1f else 0f) }
    LaunchedEffect(justLost) {
        if (justLost) extinguish.animateTo(0f, tween(durationMillis = 1600))
    }

    Canvas(modifier = modifier.size(size)) {
        val phase = if (animate && level != FlameLevel.APAGADA) flicker else 0f
        val burning = extinguish.value
        if (level == FlameLevel.APAGADA && burning > 0f) {
            // Se está apagando: llama naranja que se encoge sobre la apagada.
            drawOffFlame(alpha = 1f - burning, smoke = 1f - burning)
            drawLitFlame(FlameLevel.LLAMA, phase = 0f, shrink = burning)
        } else if (level == FlameLevel.APAGADA) {
            drawOffFlame(alpha = 1f, smoke = 1f)
        } else {
            drawLitFlame(level, phase, shrink = 1f)
        }
    }
}

// Llama encendida: brillo, tres capas de color y una chispa en los niveles altos.
private fun DrawScope.drawLitFlame(level: FlameLevel, phase: Float, shrink: Float) {
    val w = size.width
    val h = size.height
    val wave = sin(phase * 2f * PI.toFloat())
    val wave2 = sin(phase * 4f * PI.toFloat() + 1f)
    val strength = level.ordinal / 5f
    val scale = level.scale * shrink * (1f + 0.035f * (0.5f + strength) * wave2)
    val sway = w * 0.05f * (0.4f + strength) * wave

    if (level.glow > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(level.middle.copy(alpha = level.glow * shrink), Color.Transparent),
                center = Offset(w / 2f, h * 0.68f),
                radius = w * 0.55f
            ),
            radius = w * 0.55f,
            center = Offset(w / 2f, h * 0.68f)
        )
    }
    drawPath(flamePath(w, h, scale, sway, 1f), level.outer)
    drawPath(flamePath(w, h, scale * 0.72f, sway * 0.7f, 1f), level.middle)
    drawPath(flamePath(w, h, scale * 0.44f, sway * 0.4f, 1f), level.inner)
    if (level == FlameLevel.INFERNO) {
        drawPath(flamePath(w, h, scale * 0.22f, sway * 0.2f, 1f), Color.White.copy(alpha = 0.85f))
    }
    // Chispas que suben en los niveles altos.
    if (level.ordinal >= FlameLevel.FUEGO.ordinal && shrink >= 1f) {
        val rise = phase
        drawCircle(
            color = level.inner.copy(alpha = 1f - rise),
            radius = w * 0.035f,
            center = Offset(w * (0.70f + 0.05f * wave), h * (0.30f - 0.25f * rise))
        )
        if (level.ordinal >= FlameLevel.HOGUERA.ordinal) {
            val rise2 = (phase + 0.5f) % 1f
            drawCircle(
                color = level.middle.copy(alpha = 1f - rise2),
                radius = w * 0.03f,
                center = Offset(w * (0.30f - 0.05f * wave), h * (0.38f - 0.28f * rise2))
            )
        }
    }
}

// Llama apagada: silueta gris y un hilo de humo.
private fun DrawScope.drawOffFlame(alpha: Float, smoke: Float) {
    val w = size.width
    val h = size.height
    val level = FlameLevel.APAGADA
    drawPath(flamePath(w, h, level.scale, 0f, 1f), level.outer.copy(alpha = alpha))
    drawPath(flamePath(w, h, level.scale * 0.6f, 0f, 1f), level.middle.copy(alpha = alpha))
    if (smoke > 0f) {
        val top = h * (1f - level.scale)
        val curl = Path().apply {
            moveTo(w * 0.5f, top + h * 0.02f)
            cubicTo(w * 0.36f, top - h * 0.08f, w * 0.64f, top - h * 0.14f, w * 0.5f, top - h * 0.24f)
        }
        drawPath(
            curl,
            color = Color(0xFF9E98A6).copy(alpha = 0.8f * smoke),
            style = Stroke(width = w * 0.05f, cap = StrokeCap.Round)
        )
    }
}

// Forma de gota de fuego apoyada abajo del lienzo; scale = alto frente al lienzo.
private fun flamePath(w: Float, h: Float, scale: Float, sway: Float, widthFactor: Float): Path {
    val fh = h * scale
    val fw = w * 0.78f * scale * widthFactor
    val cx = w / 2f
    val bottom = h * 0.98f
    val top = bottom - fh
    val left = cx - fw / 2f
    val right = cx + fw / 2f
    return Path().apply {
        moveTo(cx + sway, top)
        cubicTo(cx + fw * 0.12f + sway * 0.6f, top + fh * 0.22f, right, top + fh * 0.36f, right, top + fh * 0.62f)
        cubicTo(right, top + fh * 0.88f, cx + fw * 0.26f, bottom, cx, bottom)
        cubicTo(cx - fw * 0.26f, bottom, left, top + fh * 0.88f, left, top + fh * 0.62f)
        cubicTo(left, top + fh * 0.42f, cx - fw * 0.06f + sway * 0.4f, top + fh * 0.30f, cx + sway, top)
        close()
    }
}
