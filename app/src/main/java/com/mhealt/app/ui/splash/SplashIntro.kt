package com.mhealt.app.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhealt.app.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Fondo del ícono (`ic_launcher_background`). */
private val IntroBackground = Color(0xFF1E1B2E)
private val Hedgehog = Color.White

/** Duración total de la intro, en milisegundos. */
private const val INTRO_MILLIS = 2400f

/** Momentos de la intro, en milisegundos desde que se dibuja. */
private const val LEGS_OUT_END = 200f
private const val WALK_END = 1800f
private const val STOP_MILLIS = 200f
private const val NAME_START = 500f
private const val NAME_FADE = 600f

/**
 * Tamaño en que la pantalla de inicio del sistema dibuja el ícono sin fondo (288 dp).
 * Se usa el mismo para que la intro empiece exactamente donde quedó el erizo.
 */
private val IconBox = 288.dp

/** Pasos por segundo del erizo y cuánto avanza el suelo (en unidades del ícono). */
private const val STEPS_PER_SECOND = 2.4f
private const val GROUND_SPEED = 10f

/** Patas: posición horizontal (unidades del ícono de 108) y desfase de su paso. */
private data class Leg(val x: Float, val phase: Float, val near: Boolean)

// Paso diagonal: delantera cercana con trasera lejana, y al revés.
private val Legs = listOf(
    Leg(x = 47f, phase = PI.toFloat(), near = false),
    Leg(x = 67f, phase = 0f, near = false),
    Leg(x = 43f, phase = 0f, near = true),
    Leg(x = 63f, phase = PI.toFloat(), near = true)
)

/** Borde inferior del cuerpo en `ic_launcher_foreground.xml`. */
private const val BELLY_Y = 68.4f
private const val LEG_LENGTH = 5f
private const val LEG_WIDTH = 3.2f

/**
 * Intro al abrir la app: el erizo del ícono saca las patas y camina sobre un suelo
 * que avanza, mientras aparece el nombre *Equilibria*. Dura 2,4 s y luego llama a
 * [onFinished].
 *
 * Empieza con el erizo del mismo tamaño y en el mismo lugar que la pantalla de
 * inicio del sistema (`Theme.Equilibria.Starting`), así el paso entre las dos no se
 * nota. Si el celular tiene las animaciones desactivadas, termina de inmediato.
 * Mientras se muestra, ignora los toques para que no lleguen a la pantalla de abajo.
 *
 * @param onFinished se llama una vez, al terminar la animación.
 * @since 0.12.0
 */
@Composable
fun SplashIntro(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(
            targetValue = INTRO_MILLIS,
            animationSpec = tween(durationMillis = INTRO_MILLIS.toInt(), easing = LinearEasing)
        )
        onFinished()
    }

    val hedgehog = rememberVectorPainter(
        ImageVector.vectorResource(id = R.drawable.ic_launcher_foreground)
    )
    val nameRise = with(LocalDensity.current) { 12.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(IntroBackground)
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(IconBox)) {
            drawWalkingHedgehog(millis = clock.value, body = hedgehog)
        }

        Text(
            text = "Equilibria",
            color = Hedgehog,
            fontSize = 38.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier
                .offset(y = 84.dp)
                .graphicsLayer {
                    val shown = ((clock.value - NAME_START) / NAME_FADE).coerceIn(0f, 1f)
                    alpha = shown
                    translationY = (1f - shown) * nameRise
                }
        )
    }
}

/**
 * Dibuja el erizo en el instante [millis] de la intro: patas que salen, paso con
 * balanceo del cuerpo y suelo que se desplaza. Trabaja en las unidades del ícono
 * (108 x 108), igual que `ic_launcher_foreground.xml`.
 */
private fun DrawScope.drawWalkingHedgehog(millis: Float, body: VectorPainter) {
    val unit = size.width / 108f

    // 0 → 1 mientras salen las patas; luego el paso dura hasta WALK_END y se frena.
    val legsOut = (millis / LEGS_OUT_END).coerceIn(0f, 1f)
    val walkMillis = (millis - LEGS_OUT_END).coerceIn(0f, WALK_END - LEGS_OUT_END)
    val stride = when {
        millis < LEGS_OUT_END -> 0f
        millis < WALK_END -> 1f
        else -> (1f - (millis - WALK_END) / STOP_MILLIS).coerceIn(0f, 1f)
    }
    val phase = walkMillis / 1000f * STEPS_PER_SECOND * 2f * PI.toFloat()
    val bob = -abs(sin(phase)) * 0.9f * stride
    val tilt = sin(phase) * 1.6f * stride

    drawGround(
        scroll = walkMillis / 1000f * GROUND_SPEED,
        alpha = legsOut * (if (millis < WALK_END) 1f else stride),
        unit = unit
    )

    translate(top = bob * unit) {
        rotate(degrees = tilt, pivot = Offset(57f * unit, 57f * unit)) {
            // Patas lejanas detrás del cuerpo, más oscuras; las cercanas, encima.
            Legs.filter { !it.near }.forEach { drawLeg(it, legsOut, phase, stride, unit) }
            with(body) { draw(size) }
            Legs.filter { it.near }.forEach { drawLeg(it, legsOut, phase, stride, unit) }
        }
    }
}

private fun DrawScope.drawLeg(leg: Leg, legsOut: Float, phase: Float, stride: Float, unit: Float) {
    val top = Offset(leg.x * unit, (BELLY_Y - 1.5f) * unit)
    val swing = sin(phase + leg.phase) * 24f * stride
    rotate(degrees = swing, pivot = top) {
        drawRoundRect(
            color = if (leg.near) Hedgehog else Hedgehog.copy(alpha = 0.55f),
            topLeft = Offset(top.x - LEG_WIDTH / 2f * unit, top.y),
            size = Size(LEG_WIDTH * unit, (1.5f + LEG_LENGTH * legsOut) * unit),
            cornerRadius = CornerRadius(LEG_WIDTH / 2f * unit)
        )
    }
}

/** Rayas cortas bajo el erizo que avanzan hacia la derecha: el erizo parece caminar. */
private fun DrawScope.drawGround(scroll: Float, alpha: Float, unit: Float) {
    if (alpha <= 0f) return
    val y = (BELLY_Y + LEG_LENGTH + 1.6f) * unit
    val gap = 11f
    val shift = scroll % gap
    for (i in -4..4) {
        val x = 55f + i * gap + shift
        val fade = (1f - abs(x - 55f) / 38f).coerceIn(0f, 1f)
        drawLine(
            color = Hedgehog.copy(alpha = 0.35f * alpha * fade),
            start = Offset((x - 2.5f) * unit, y),
            end = Offset((x + 2.5f) * unit, y),
            strokeWidth = 1.1f * unit,
            cap = StrokeCap.Round
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun SplashIntroPreview() {
    SplashIntro(onFinished = {})
}
