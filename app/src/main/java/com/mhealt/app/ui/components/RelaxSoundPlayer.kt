package com.mhealt.app.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.mhealt.app.data.local.preferences.RelaxSound
import kotlinx.coroutines.delay

/**
 * Reproduce un [RelaxSound] en bucle, con entrada y salida suaves (0.14.0).
 *
 * Suena por el canal multimedia: lo controla el volumen multimedia del celular y el
 * porcentaje elegido en Ajustes de la app.
 *
 * @since 0.14.0
 */
class RelaxSoundPlayer(context: Context, sound: RelaxSound, volumePercent: Int) {

    private val target = (volumePercent.coerceIn(0, 100) / 100f)
    private var level = 0f
    private val player: MediaPlayer? = runCatching {
        MediaPlayer.create(
            context,
            sound.rawRes,
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
            0
        )?.apply {
            isLooping = true
            setVolume(0f, 0f)
        }
    }.getOrNull()

    /** Sube el volumen poco a poco desde el silencio y empieza a sonar. */
    suspend fun fadeIn(millis: Long = FADE_MILLIS) {
        val p = player ?: return
        runCatching { if (!p.isPlaying) p.start() }
        fadeTo(target, millis)
    }

    /** Baja el volumen poco a poco y pausa. */
    suspend fun fadeOut(millis: Long = FADE_MILLIS) {
        val p = player ?: return
        fadeTo(0f, millis)
        runCatching { if (p.isPlaying) p.pause() }
    }

    /** Detiene y libera el reproductor. */
    fun release() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
    }

    private suspend fun fadeTo(to: Float, millis: Long) {
        val steps = (millis / STEP_MILLIS).coerceAtLeast(1)
        val from = level
        for (i in 1..steps) {
            level = from + (to - from) * i / steps
            runCatching { player?.setVolume(level, level) }
            delay(STEP_MILLIS)
        }
    }

    /** Constantes y la vista previa de Ajustes. */
    companion object {
        private const val FADE_MILLIS = 1_500L
        private const val STEP_MILLIS = 50L
        private const val PREVIEW_MILLIS = 6_000L

        private var preview: MediaPlayer? = null
        private val handler = Handler(Looper.getMainLooper())

        /**
         * Toca unos segundos de [sound] para probarlo en Ajustes.
         *
         * @param context contexto de la app.
         * @param sound sonido a probar.
         * @param volumePercent volumen de 0 a 100.
         */
        fun preview(context: Context, sound: RelaxSound, volumePercent: Int) {
            stopPreview()
            val volume = volumePercent.coerceIn(0, 100) / 100f
            preview = runCatching {
                MediaPlayer.create(context.applicationContext, sound.rawRes)?.apply {
                    setVolume(volume, volume)
                    start()
                }
            }.getOrNull()
            handler.postDelayed(::stopPreview, PREVIEW_MILLIS)
        }

        /** Detiene la vista previa si está sonando. */
        fun stopPreview() {
            handler.removeCallbacksAndMessages(null)
            preview?.let { runCatching { it.stop() }; runCatching { it.release() } }
            preview = null
        }
    }
}

/**
 * Hace sonar [sound] en bucle mientras [playing] sea `true`, con entrada y salida suaves, y lo
 * libera al salir de la pantalla (0.14.0).
 *
 * @param sound sonido a reproducir.
 * @param volumePercent volumen de 0 a 100.
 * @param playing `true` para que suene.
 * @since 0.14.0
 */
@Composable
fun RelaxSoundEffect(sound: RelaxSound, volumePercent: Int, playing: Boolean) {
    val context = LocalContext.current
    val player = remember(sound, volumePercent) { RelaxSoundPlayer(context, sound, volumePercent) }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    LaunchedEffect(player, playing) {
        if (playing) player.fadeIn() else player.fadeOut()
    }
}
