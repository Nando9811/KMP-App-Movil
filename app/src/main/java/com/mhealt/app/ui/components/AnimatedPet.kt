package com.mhealt.app.ui.components

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.mhealt.app.data.local.preferences.PetAppearanceStore
import com.mhealt.app.domain.model.pet.PetAppearance
import com.mhealt.app.domain.model.pet.PetType
import com.mhealt.app.data.local.preferences.PetAnimationPreference
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.mhealt.app.domain.model.PetMood
import kotlin.math.PI
import kotlin.math.sin

/**
 * Imagen fija de la mascota para cada ánimo (por defecto, el erizo).
 *
 * - Feliz: sentado de frente, riendo.
 * - Normal: de pie, de perfil.
 * - Triste: tumbado de perfil, con cara de aburrido.
 * - Confundido: sentado de frente, con signos de pregunta (0.13.0).
 *
 * @since 0.13.0
 */
@DrawableRes
fun petImage(mood: PetMood, pet: PetType = PetType.ERIZO): Int = spritesOf(pet).pose(mood)

/**
 * Ánimos cuya entrada ya se mostró desde que se abrió la app. La
 * animación se ve una vez por ánimo; al volver a Inicio el erizo
 * aparece quieto.
 */
private val playedMoods = mutableSetOf<PetMood>()

/**
 * El erizo con una animación corta de entrada según su ánimo, que
 * termina en su pose fija ([petImage]):
 *
 * - Feliz: entra dando saltitos y se sienta de frente.
 * - Normal: entra caminando y se queda de pie.
 * - Triste: entra caminando despacio y se tumba, aburrido.
 * - Confundido: entra caminando, se sienta de frente y se balancea.
 *
 * El dibujo mantiene la proporción 240 × 200 de los vectores
 * `res/drawable/erizo_*.xml`. Lo que sale de su caja se dibuja igual,
 * así que conviene ponerlo dentro de un contenedor recortado (por
 * ejemplo un círculo) para que parezca que entra desde un lado.
 *
 * @param mood ánimo que decide la animación y la pose final.
 * @param contentDescription texto para lectores de pantalla.
 * Si en Perfil se eligió la mascota quieta ([PetAnimationPreference]), siempre
 * se muestra la pose fija (0.13.0).
 *
 * El gato y el perro (0.13.0) entran con su pose de perfil. Los accesorios
 * puestos se dibujan sobre las poses fijas, no sobre los cuadros de la caminata.
 *
 * @param animate `false` muestra directamente la pose fija.
 * @param appearance mascota y accesorios; `null` usa la apariencia guardada de la cuenta ([PetAppearanceStore]).
 * @since 0.13.0
 */
@Composable
fun AnimatedPet(
    mood: PetMood,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    appearance: PetAppearance? = null
) {
    val context = LocalContext.current
    val stored by PetAppearanceStore.appearance(context).collectAsState()
    val look = appearance ?: stored
    val sprites = spritesOf(look.pet)
    val animationsOn by PetAnimationPreference.animated(context).collectAsState()
    val play = animate && animationsOn && mood !in playedMoods
    val duration = durationFor(mood)
    val clock = remember(mood) { Animatable(if (play) 0f else duration.toFloat()) }
    LaunchedEffect(mood) {
        if (clock.value < duration) {
            clock.animateTo(
                duration.toFloat(),
                tween(durationMillis = (duration - clock.value).toInt(), easing = LinearEasing)
            )
        }
        playedMoods += mood
    }

    BoxWithConstraints(modifier = modifier.aspectRatio(240f / 200f)) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val frame = frameAt(sprites, mood, clock.value)
        Box(Modifier.fillMaxSize()) {
            frame.layers.forEachIndexed { index, layer ->
                if (layer.alpha > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = frame.x * widthPx
                                translationY = frame.y * widthPx
                                scaleX = layer.scaleX
                                scaleY = layer.scaleY
                                alpha = layer.alpha
                                transformOrigin = TransformOrigin(0.5f, 0.88f)
                            }
                    ) {
                        Image(
                            painter = painterResource(layer.image),
                            contentDescription = if (index == 0) contentDescription else null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        sprites.moodOf(layer.image)?.let { pose ->
                            CosmeticOverlay(look.pet, pose, look)
                        }
                    }
                }
            }
        }
    }
}

/** Duración total de la entrada de cada ánimo, en milisegundos. */
private fun durationFor(mood: PetMood): Int = when (mood) {
    PetMood.FELIZ -> 2300
    PetMood.NORMAL -> 1700
    PetMood.TRISTE -> 2700
    PetMood.CONFUNDIDO -> 2200
    PetMood.PREOCUPADO -> 2000
}

/** Una imagen del cuadro con su escala y opacidad. */
private data class Layer(
    @DrawableRes val image: Int,
    val alpha: Float = 1f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f
)

/**
 * Lo que se dibuja en un instante: desplazamiento (en fracciones del
 * ancho) y una o dos imágenes superpuestas durante los fundidos.
 */
private class Frame(val x: Float, val y: Float, val layers: List<Layer>)

/** Distancia desde donde entra el erizo, en fracciones del ancho. */
private const val START_X = -0.85f

private fun frameAt(sprites: PetSprites, mood: PetMood, t: Float): Frame = when (mood) {
    PetMood.NORMAL -> sprites.normalFrame(t)
    PetMood.TRISTE -> sprites.sadFrame(t)
    PetMood.FELIZ -> sprites.happyFrame(t)
    PetMood.CONFUNDIDO -> sprites.confusedFrame(t)
    PetMood.PREOCUPADO -> sprites.worriedFrame(t)
}

/** Llega deprisa, se sienta de frente y tiembla un poco, como quien está nervioso (0.13.0). */
private fun PetSprites.worriedFrame(t: Float): Frame {
    val walk = 1000f
    if (t < walk) {
        val p = t / walk
        val step = this.walk[((t / 90f).toInt()) % this.walk.size]
        return Frame(START_X * (1f - easeOut(p)), 0f, listOf(Layer(step)))
    }
    val turn = 250f
    val q = ((t - walk) / turn).coerceIn(0f, 1f)
    val shake = ((t - walk) / (2000f - walk)).coerceIn(0f, 1f)
    val jitter = 0.008f * sin(shake * 14f * PI.toFloat()) * (1f - shake)
    return Frame(
        jitter, 0f,
        listOf(
            Layer(stand, alpha = 1f - q),
            Layer(preocupado, alpha = q)
        )
    )
}

/** Camina, se sienta de frente y se balancea un poco, como quien no entiende algo. */
private fun PetSprites.confusedFrame(t: Float): Frame {
    val walk = 1300f
    if (t < walk) {
        val p = t / walk
        val step = this.walk[((t / 130f).toInt()) % this.walk.size]
        return Frame(START_X * (1f - easeOut(p)), 0f, listOf(Layer(step)))
    }
    val turn = 300f
    val q = ((t - walk) / turn).coerceIn(0f, 1f)
    val sway = ((t - walk) / (2200f - walk)).coerceIn(0f, 1f)
    val tilt = 0.03f * sin(sway * 3f * PI.toFloat()) * (1f - sway)
    return Frame(
        tilt, 0f,
        listOf(
            Layer(stand, alpha = 1f - q),
            Layer(confundido, alpha = q)
        )
    )
}

/** Camina 1,4 s con un leve rebote y se queda de pie. */
private fun PetSprites.normalFrame(t: Float): Frame {
    val walk = 1400f
    if (t >= walk) return Frame(0f, 0f, listOf(Layer(normal)))
    val p = t / walk
    val step = this.walk[((t / 110f).toInt()) % this.walk.size]
    val bob = -0.012f * kotlin.math.abs(sin(t / 110f * PI.toFloat() / 2f))
    return Frame(START_X * (1f - easeOut(p)), bob, listOf(Layer(step)))
}

/** Camina despacio 1,9 s, luego se aplasta contra el suelo y queda tumbado. */
private fun PetSprites.sadFrame(t: Float): Frame {
    val walk = 1900f
    val lie = 450f
    if (t < walk) {
        val p = t / walk
        val step = sadWalk[((t / 170f).toInt()) % sadWalk.size]
        return Frame(START_X * (1f - easeOut(p)), 0f, listOf(Layer(step)))
    }
    val q = ((t - walk) / lie).coerceIn(0f, 1f)
    // Fundido de la última pose de pie a la tumbada, con un pequeño aplaste.
    val squash = 1f - 0.08f * sin(q * PI.toFloat())
    return Frame(
        0f, 0f,
        listOf(
            Layer(sadWalk[1 % sadWalk.size], alpha = 1f - q, scaleY = squash),
            Layer(triste, alpha = q, scaleY = squash)
        )
    )
}

/** Tres saltitos hacia el centro y luego se sienta de frente con un rebote. */
private fun PetSprites.happyFrame(t: Float): Frame {
    val hop = 450f
    val hops = 3
    val travel = hop * hops
    if (t < travel) {
        val p = (t % hop) / hop
        val height = sin(p * PI.toFloat())
        val image = if (p in 0.12f..0.88f) jump else stand
        val squash = if (p < 0.12f || p > 0.88f) 0.94f else 1f
        return Frame(
            START_X * (1f - t / travel), -0.16f * height,
            listOf(Layer(image, scaleX = 2f - squash, scaleY = squash))
        )
    }
    val turn = 300f
    val q = ((t - travel) / turn).coerceIn(0f, 1f)
    val pop = ((t - travel) / (2300f - travel)).coerceIn(0f, 1f)
    // Crece un poco más de la cuenta y vuelve a su tamaño.
    val scale = 0.8f + 0.2f * pop + 0.12f * sin(pop * PI.toFloat())
    return Frame(
        0f, 0f,
        listOf(
            Layer(stand, alpha = 1f - q),
            Layer(feliz, alpha = q, scaleX = scale, scaleY = scale)
        )
    )
}

private fun easeOut(p: Float): Float = 1f - (1f - p) * (1f - p)

@Preview(showBackground = true, widthDp = 160)
@Composable
private fun AnimatedPetPreview() {
    AnimatedPet(mood = PetMood.FELIZ, contentDescription = null, animate = false)
}
