package com.mhealt.app.notifications

import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import androidx.annotation.RawRes
import androidx.core.net.toUri
import com.mhealt.app.R
import com.mhealt.app.data.local.preferences.FeedbackPreference
import com.mhealt.app.data.local.preferences.PetAppearanceStore
import com.mhealt.app.domain.model.pet.PetType

/**
 * Sonidos que se pueden elegir para los avisos de Equilibria.
 *
 * [MASCOTA] usa el sonido de la mascota elegida (`sonido_erizo`, `sonido_gato` o `sonido_perro`).
 * Los otros cuatro primeros son propios de la app (`res/raw/sonido_*.ogg`,
 * generados para Equilibria). [SISTEMA] usa el sonido de notificación del
 * celular y [SILENCIO] solo vibra.
 *
 * @property key valor que se guarda en las preferencias; también forma
 *   parte del ID del canal de notificación, así que no debe cambiar.
 * @property label nombre que se muestra al elegir.
 * @property rawRes archivo de sonido propio, o `null` en [SISTEMA] y [SILENCIO].
 * @since 0.13.0
 */
enum class NotificationSound(val key: String, val label: String, @param:RawRes val rawRes: Int?) {
    /** El sonido de la mascota elegida: erizo, gato o perro (0.13.0). */
    MASCOTA("mascota", "Sonido de mi mascota", null),
    /** Dos chillidos cortos y alegres, como los de un erizo. */
    ERIZO("erizo", "Erizo", R.raw.sonido_erizo),
    /** Campanita clara. */
    CAMPANITA("campanita", "Campanita", R.raw.sonido_campanita),
    /** Dos gotas de agua. */
    GOTITA("gotita", "Gotita", R.raw.sonido_gotita),
    /** Tres notas suaves. */
    MELODIA("melodia", "Melodía", R.raw.sonido_melodia),
    /** Sonido de notificación del celular. */
    SISTEMA("sistema", "Sonido del celular", null),
    /** Sin sonido: solo vibración. */
    SILENCIO("silencio", "Sin sonido (solo vibración)", null);

    /**
     * Dirección del sonido para el canal de notificación o para reproducirlo.
     *
     * @return `null` en [SILENCIO].
     */
    fun uri(context: Context): Uri? = when {
        rawRes != null -> rawUri(context, rawRes)
        this == MASCOTA -> rawUri(context, petSoundOf(PetAppearanceStore.reload(context).pet))
        this == SISTEMA -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        else -> null
    }

    /** Constantes y funciones de apoyo de [NotificationSound]. */
    companion object {
        /** Sonido por defecto: el de la mascota elegida (0.13.0; antes, el del erizo). */
        val DEFAULT = MASCOTA

        /**
         * Sonido propio de cada mascota.
         *
         * @since 0.13.0
         */
        @RawRes
        fun petSoundOf(pet: PetType): Int = when (pet) {
            PetType.ERIZO -> R.raw.sonido_erizo
            PetType.GATO -> R.raw.sonido_gato
            PetType.PERRO -> R.raw.sonido_perro
        }

        private fun rawUri(context: Context, @RawRes res: Int): Uri =
            "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$res".toUri()

        /** Atributos de audio de las notificaciones. */
        val AUDIO_ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        /**
         * Busca un sonido por su [key].
         *
         * @return el sonido, o [DEFAULT] si la clave no existe.
         */
        fun fromKey(key: String?): NotificationSound =
            entries.firstOrNull { it.key == key } ?: DEFAULT

        /**
         * Reproduce el sonido una vez, para escucharlo antes de elegirlo.
         *
         * No hace nada con [SILENCIO].
         */
        fun preview(context: Context, sound: NotificationSound) {
            AppFeedback.playSound(context, sound, FeedbackPreference.current(context).soundVolume)
        }
    }
}
