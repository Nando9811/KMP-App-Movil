package com.mhealt.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withRotation
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mhealt.app.R
import com.mhealt.app.domain.model.PetMood
import com.mhealt.app.domain.model.pet.Cosmetic
import com.mhealt.app.domain.model.pet.CosmeticSlot
import com.mhealt.app.domain.model.pet.PetAppearance
import com.mhealt.app.domain.model.pet.PetType

/**
 * Dibujos de una mascota: una pose fija por ánimo y los cuadros de su entrada.
 *
 * El erizo tiene ciclo de caminata y salto; el gato y el perro entran con su pose
 * de perfil, con un leve rebote.
 *
 * @since 0.13.0
 */
class PetSprites(
    @DrawableRes val feliz: Int,
    @DrawableRes val normal: Int,
    @DrawableRes val triste: Int,
    @DrawableRes val confundido: Int,
    @DrawableRes val preocupado: Int,
    val walk: List<Int>,
    val sadWalk: List<Int>,
    @DrawableRes val jump: Int,
    @DrawableRes val stand: Int
) {
    /** Pose fija de [mood]. */
    @DrawableRes
    fun pose(mood: PetMood): Int = when (mood) {
        PetMood.FELIZ -> feliz
        PetMood.NORMAL -> normal
        PetMood.TRISTE -> triste
        PetMood.CONFUNDIDO -> confundido
        PetMood.PREOCUPADO -> preocupado
    }

    /** Ánimo cuya pose es [image], o `null` si es un cuadro intermedio (sin accesorios). */
    fun moodOf(@DrawableRes image: Int): PetMood? = when (image) {
        feliz -> PetMood.FELIZ
        normal -> PetMood.NORMAL
        triste -> PetMood.TRISTE
        confundido -> PetMood.CONFUNDIDO
        preocupado -> PetMood.PREOCUPADO
        else -> null
    }
}

/**
 * Dibujos de cada mascota.
 *
 * @since 0.13.0
 */
fun spritesOf(pet: PetType): PetSprites = when (pet) {
    PetType.ERIZO -> ErizoSprites
    PetType.GATO -> GatoSprites
    PetType.PERRO -> PerroSprites
}

private val ErizoSprites = PetSprites(
    feliz = R.drawable.erizo_feliz,
    normal = R.drawable.erizo_normal,
    triste = R.drawable.erizo_triste,
    confundido = R.drawable.erizo_confundido,
    preocupado = R.drawable.erizo_preocupado,
    walk = listOf(R.drawable.erizo_paso_1, R.drawable.erizo_paso_2, R.drawable.erizo_paso_3, R.drawable.erizo_paso_4),
    sadWalk = listOf(
        R.drawable.erizo_paso_triste_1, R.drawable.erizo_paso_triste_2,
        R.drawable.erizo_paso_triste_3, R.drawable.erizo_paso_triste_4
    ),
    jump = R.drawable.erizo_salto,
    stand = R.drawable.erizo_paso_2
)

private val GatoSprites = PetSprites(
    feliz = R.drawable.gato_feliz,
    normal = R.drawable.gato_normal,
    triste = R.drawable.gato_triste,
    confundido = R.drawable.gato_confundido,
    preocupado = R.drawable.gato_preocupado,
    walk = listOf(R.drawable.gato_normal),
    sadWalk = listOf(R.drawable.gato_normal),
    jump = R.drawable.gato_normal,
    stand = R.drawable.gato_normal
)

private val PerroSprites = PetSprites(
    feliz = R.drawable.perro_feliz,
    normal = R.drawable.perro_normal,
    triste = R.drawable.perro_triste,
    confundido = R.drawable.perro_confundido,
    preocupado = R.drawable.perro_preocupado,
    walk = listOf(R.drawable.perro_normal),
    sadWalk = listOf(R.drawable.perro_normal),
    jump = R.drawable.perro_normal,
    stand = R.drawable.perro_normal
)

/**
 * Dibujo de un accesorio, de frente o de perfil (`res/drawable/cos_*`, lienzo de 100 × 100).
 *
 * @since 0.13.0
 */
@DrawableRes
fun cosmeticDrawable(item: Cosmetic, side: Boolean = false): Int = when (item) {
    Cosmetic.GORRO_LANA -> if (side) R.drawable.cos_gorro_lana_perfil else R.drawable.cos_gorro_lana_frente
    Cosmetic.GORRA -> if (side) R.drawable.cos_gorra_perfil else R.drawable.cos_gorra_frente
    Cosmetic.CORONA -> if (side) R.drawable.cos_corona_perfil else R.drawable.cos_corona_frente
    Cosmetic.GAFAS_REDONDAS -> if (side) R.drawable.cos_gafas_redondas_perfil else R.drawable.cos_gafas_redondas_frente
    Cosmetic.GAFAS_SOL -> if (side) R.drawable.cos_gafas_sol_perfil else R.drawable.cos_gafas_sol_frente
    Cosmetic.GAFAS_CORAZON -> if (side) R.drawable.cos_gafas_corazon_perfil else R.drawable.cos_gafas_corazon_frente
    Cosmetic.BUFANDA -> if (side) R.drawable.cos_bufanda_perfil else R.drawable.cos_bufanda_frente
    Cosmetic.MONO -> if (side) R.drawable.cos_mono_perfil else R.drawable.cos_mono_frente
    Cosmetic.PANOLETA -> if (side) R.drawable.cos_panoleta_perfil else R.drawable.cos_panoleta_frente
    Cosmetic.FONDO_JARDIN -> R.drawable.fondo_jardin
    Cosmetic.FONDO_PLAYA -> R.drawable.fondo_playa
    Cosmetic.FONDO_ATARDECER -> R.drawable.fondo_atardecer
    Cosmetic.FONDO_NOCHE -> R.drawable.fondo_noche
}

/**
 * Dónde va un accesorio sobre una pose, en el lienzo de 240 × 200 de la mascota.
 *
 * El punto de apoyo del accesorio (la base del ala de un gorro, el centro de unas gafas
 * o de una prenda) se pone en ([x], [y]); [size] es el ancho del accesorio en ese
 * lienzo y [rotation] su giro en grados (horario).
 */
private class Anchor(val x: Float, val y: Float, val size: Float, val rotation: Float, val side: Boolean)

private data class AnchorKey(val pet: PetType, val mood: PetMood, val slot: CosmeticSlot)

private fun key(pet: PetType, mood: PetMood, slot: CosmeticSlot) = AnchorKey(pet, mood, slot)

/** Punto de apoyo de cada tipo de accesorio dentro de su lienzo de 100 × 100. */
private fun pivotOf(slot: CosmeticSlot): Pair<Float, Float> = when (slot) {
    CosmeticSlot.HAT -> 0.50f to 0.78f
    CosmeticSlot.GLASSES -> 0.50f to 0.50f
    CosmeticSlot.NECK, CosmeticSlot.BACKGROUND -> 0.50f to 0.40f
}

// Generada junto con los dibujos (mismo script), para que cada accesorio caiga en su sitio.
private val Anchors: Map<AnchorKey, Anchor> = mapOf(
        key(PetType.ERIZO, PetMood.CONFUNDIDO, CosmeticSlot.HAT) to Anchor(120f, 64f, 84f, 0f, false),
        key(PetType.ERIZO, PetMood.PREOCUPADO, CosmeticSlot.HAT) to Anchor(120f, 64f, 84f, 0f, false),
        key(PetType.ERIZO, PetMood.CONFUNDIDO, CosmeticSlot.GLASSES) to Anchor(120f, 94f, 96f, 0f, false),
        key(PetType.ERIZO, PetMood.PREOCUPADO, CosmeticSlot.GLASSES) to Anchor(120f, 94f, 96f, 0f, false),
        key(PetType.ERIZO, PetMood.CONFUNDIDO, CosmeticSlot.NECK) to Anchor(120f, 128f, 78f, 0f, false),
        key(PetType.ERIZO, PetMood.PREOCUPADO, CosmeticSlot.NECK) to Anchor(120f, 128f, 78f, 0f, false),
        key(PetType.ERIZO, PetMood.FELIZ, CosmeticSlot.HAT) to Anchor(120f, 64f, 84f, 0f, false),
        key(PetType.ERIZO, PetMood.FELIZ, CosmeticSlot.GLASSES) to Anchor(120f, 94f, 96f, 0f, false),
        key(PetType.ERIZO, PetMood.FELIZ, CosmeticSlot.NECK) to Anchor(120f, 128f, 78f, 0f, false),
        key(PetType.ERIZO, PetMood.NORMAL, CosmeticSlot.HAT) to Anchor(172f, 90f, 56f, 14f, true),
        key(PetType.ERIZO, PetMood.NORMAL, CosmeticSlot.GLASSES) to Anchor(186f, 108f, 56f, 0f, true),
        key(PetType.ERIZO, PetMood.NORMAL, CosmeticSlot.NECK) to Anchor(154f, 138f, 60f, -40f, true),
        key(PetType.ERIZO, PetMood.TRISTE, CosmeticSlot.HAT) to Anchor(180.3f, 117.8f, 56f, 20f, true),
        key(PetType.ERIZO, PetMood.TRISTE, CosmeticSlot.GLASSES) to Anchor(192.4f, 132.9f, 56f, 6f, true),
        key(PetType.ERIZO, PetMood.TRISTE, CosmeticSlot.NECK) to Anchor(157.4f, 153.6f, 60f, -34f, true),
        key(PetType.GATO, PetMood.CONFUNDIDO, CosmeticSlot.HAT) to Anchor(120f, 58f, 82f, 0f, false),
        key(PetType.GATO, PetMood.PREOCUPADO, CosmeticSlot.HAT) to Anchor(120f, 58f, 82f, 0f, false),
        key(PetType.GATO, PetMood.CONFUNDIDO, CosmeticSlot.GLASSES) to Anchor(120f, 90f, 100f, 0f, false),
        key(PetType.GATO, PetMood.PREOCUPADO, CosmeticSlot.GLASSES) to Anchor(120f, 90f, 100f, 0f, false),
        key(PetType.GATO, PetMood.CONFUNDIDO, CosmeticSlot.NECK) to Anchor(120f, 128f, 80f, 0f, false),
        key(PetType.GATO, PetMood.PREOCUPADO, CosmeticSlot.NECK) to Anchor(120f, 128f, 80f, 0f, false),
        key(PetType.GATO, PetMood.FELIZ, CosmeticSlot.HAT) to Anchor(120f, 58f, 82f, 0f, false),
        key(PetType.GATO, PetMood.FELIZ, CosmeticSlot.GLASSES) to Anchor(120f, 90f, 100f, 0f, false),
        key(PetType.GATO, PetMood.FELIZ, CosmeticSlot.NECK) to Anchor(120f, 128f, 80f, 0f, false),
        key(PetType.GATO, PetMood.NORMAL, CosmeticSlot.HAT) to Anchor(182f, 78f, 58f, 6f, true),
        key(PetType.GATO, PetMood.NORMAL, CosmeticSlot.GLASSES) to Anchor(192f, 98f, 56f, 0f, true),
        key(PetType.GATO, PetMood.NORMAL, CosmeticSlot.NECK) to Anchor(160f, 128f, 58f, -38f, true),
        key(PetType.GATO, PetMood.TRISTE, CosmeticSlot.HAT) to Anchor(191.5f, 109.3f, 58f, 12f, true),
        key(PetType.GATO, PetMood.TRISTE, CosmeticSlot.GLASSES) to Anchor(199.4f, 125.7f, 56f, 6f, true),
        key(PetType.GATO, PetMood.TRISTE, CosmeticSlot.NECK) to Anchor(164.4f, 146.3f, 58f, -32f, true),
        key(PetType.PERRO, PetMood.CONFUNDIDO, CosmeticSlot.HAT) to Anchor(120f, 56f, 80f, 0f, false),
        key(PetType.PERRO, PetMood.PREOCUPADO, CosmeticSlot.HAT) to Anchor(120f, 56f, 80f, 0f, false),
        key(PetType.PERRO, PetMood.CONFUNDIDO, CosmeticSlot.GLASSES) to Anchor(120f, 88f, 100f, 0f, false),
        key(PetType.PERRO, PetMood.PREOCUPADO, CosmeticSlot.GLASSES) to Anchor(120f, 88f, 100f, 0f, false),
        key(PetType.PERRO, PetMood.CONFUNDIDO, CosmeticSlot.NECK) to Anchor(120f, 130f, 80f, 0f, false),
        key(PetType.PERRO, PetMood.PREOCUPADO, CosmeticSlot.NECK) to Anchor(120f, 130f, 80f, 0f, false),
        key(PetType.PERRO, PetMood.FELIZ, CosmeticSlot.HAT) to Anchor(120f, 56f, 80f, 0f, false),
        key(PetType.PERRO, PetMood.FELIZ, CosmeticSlot.GLASSES) to Anchor(120f, 88f, 100f, 0f, false),
        key(PetType.PERRO, PetMood.FELIZ, CosmeticSlot.NECK) to Anchor(120f, 130f, 80f, 0f, false),
        key(PetType.PERRO, PetMood.NORMAL, CosmeticSlot.HAT) to Anchor(176f, 76f, 58f, 6f, true),
        key(PetType.PERRO, PetMood.NORMAL, CosmeticSlot.GLASSES) to Anchor(188f, 96f, 56f, 0f, true),
        key(PetType.PERRO, PetMood.NORMAL, CosmeticSlot.NECK) to Anchor(156f, 128f, 58f, -38f, true),
        key(PetType.PERRO, PetMood.TRISTE, CosmeticSlot.HAT) to Anchor(185.8f, 107.3f, 58f, 12f, true),
        key(PetType.PERRO, PetMood.TRISTE, CosmeticSlot.GLASSES) to Anchor(195.6f, 123.8f, 56f, 6f, true),
        key(PetType.PERRO, PetMood.TRISTE, CosmeticSlot.NECK) to Anchor(160.5f, 146.0f, 58f, -32f, true)
)

/** Orden de dibujo: la prenda queda debajo de las gafas y estas debajo del gorro. */
private val OverlayOrder = listOf(CosmeticSlot.NECK, CosmeticSlot.GLASSES, CosmeticSlot.HAT)

/**
 * Accesorios puestos sobre una pose, dibujados en una caja con la proporción 240 × 200.
 *
 * @since 0.13.0
 */
@Composable
internal fun CosmeticOverlay(pet: PetType, mood: PetMood, appearance: PetAppearance, modifier: Modifier = Modifier) {
    if (appearance.equipped.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxSize()) {
        val unit = maxWidth / 240f
        OverlayOrder.forEach { slot ->
            val item = appearance[slot] ?: return@forEach
            val anchor = Anchors[key(pet, mood, slot)] ?: return@forEach
            val (px, py) = pivotOf(slot)
            val side: Dp = unit * anchor.size
            Image(
                painter = painterResource(cosmeticDrawable(item, anchor.side)),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = unit * anchor.x - side * px, y = unit * anchor.y - side * py)
                    .size(side)
                    .graphicsLayer {
                        rotationZ = anchor.rotation
                        transformOrigin = TransformOrigin(px, py)
                    }
            )
        }
    }
}

/**
 * Mascota dentro de un círculo, con el fondo de la tienda si tiene uno puesto
 * (si no, el color [halo]).
 *
 * @param mood ánimo que decide la pose.
 * @param appearance mascota y accesorios.
 * @param size diámetro del círculo.
 * @param halo color de fondo cuando no hay fondo puesto.
 * @param animate `true` para la animación de entrada ([AnimatedPet]).
 * @param contentDescription texto para lectores de pantalla.
 * @since 0.13.0
 */
@Composable
fun PetPortrait(
    mood: PetMood,
    appearance: PetAppearance,
    size: Dp,
    halo: Color,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    contentDescription: String? = null
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(halo),
        contentAlignment = Alignment.Center
    ) {
        appearance[CosmeticSlot.BACKGROUND]?.let { background ->
            Image(
                painter = painterResource(cosmeticDrawable(background)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        AnimatedPet(
            mood = mood,
            contentDescription = contentDescription,
            modifier = Modifier.size(size * 0.9f),
            animate = animate,
            appearance = appearance
        )
    }
}

/**
 * La mascota con sus accesorios como imagen (sin fondo), por ejemplo para una notificación.
 *
 * @param context contexto de la app.
 * @param mood ánimo que decide la pose.
 * @param appearance mascota y accesorios.
 * @param width ancho en píxeles; el alto guarda la proporción 240 × 200.
 * @return la imagen, o `null` si no se pudo dibujar.
 * @since 0.13.0
 */
fun petBitmap(context: Context, mood: PetMood, appearance: PetAppearance, width: Int = 480): Bitmap? {
    val height = width * 200 / 240
    val pet = ContextCompat.getDrawable(context, petImage(mood, appearance.pet)) ?: return null
    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)
    pet.setBounds(0, 0, width, height)
    pet.draw(canvas)

    val unit = width / 240f
    OverlayOrder.forEach { slot ->
        val item = appearance[slot] ?: return@forEach
        val anchor = Anchors[key(appearance.pet, mood, slot)] ?: return@forEach
        val drawable = ContextCompat.getDrawable(context, cosmeticDrawable(item, anchor.side)) ?: return@forEach
        val (px, py) = pivotOf(slot)
        val side = anchor.size * unit
        val x = anchor.x * unit
        val y = anchor.y * unit
        canvas.withRotation(anchor.rotation, x, y) {
            drawable.setBounds(
                (x - side * px).toInt(), (y - side * py).toInt(),
                (x + side * (1 - px)).toInt(), (y + side * (1 - py)).toInt()
            )
            drawable.draw(this)
        }
    }
    return bitmap
}

/**
 * Retrato cuadrado de la mascota para la imagen grande de las notificaciones: el fondo de la
 * tienda (o un color suave) y encima la mascota elegida con sus accesorios, centrada para que
 * Android pueda recortarla en círculo sin cortar a la mascota.
 *
 * @param context contexto de la app.
 * @param mood ánimo que decide la pose.
 * @param appearance mascota, accesorios y fondo.
 * @param size lado del cuadrado, en píxeles.
 * @return la imagen, o `null` si no se pudo dibujar.
 * @since 0.13.0
 */
fun petPortraitBitmap(context: Context, mood: PetMood, appearance: PetAppearance, size: Int = 256): Bitmap? {
    val bitmap = createBitmap(size, size)
    val canvas = Canvas(bitmap)

    val background = appearance[CosmeticSlot.BACKGROUND]
        ?.let { ContextCompat.getDrawable(context, cosmeticDrawable(it)) }
    if (background != null) {
        background.setBounds(0, 0, size, size)
        background.draw(canvas)
    } else {
        canvas.drawColor(PORTRAIT_HALO)
    }

    // La mascota ocupa el 86 % del ancho, centrada (deja margen para el recorte circular).
    val petWidth = (size * 0.86f).toInt()
    val pet = petBitmap(context, mood, appearance, petWidth) ?: return null
    canvas.drawBitmap(pet, (size - pet.width) / 2f, (size - pet.height) / 2f + size * 0.04f, null)
    return bitmap
}

/** Color de fondo del retrato cuando no hay fondo puesto (el mismo tono suave de la tienda). */
private const val PORTRAIT_HALO = 0xFFE4F4EE.toInt()
