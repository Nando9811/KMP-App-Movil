package com.mhealt.app.notifications

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.mhealt.app.data.local.preferences.FeedbackPreference
import com.mhealt.app.data.local.preferences.FeedbackSettings
import com.mhealt.app.data.local.preferences.VibrationStrength
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Sonido y vibración de Equilibria, con el volumen y la vibración que eligió el usuario
 * (Perfil → Configuración).
 *
 * Los canales de notificación son silenciosos (0.13.0): el sonido y la vibración los pone la
 * app, para poder controlar el volumen, el número de toques y su fuerza. Respeta el modo del
 * celular: en silencio no suena ni vibra; en vibración solo vibra.
 *
 * @since 0.13.0
 */
/**
 * Lo que hizo un aviso: si sonó, si vibró y si el modo del celular quitó el sonido.
 *
 * @since 0.13.0
 */
data class FeedbackResult(val sound: Boolean, val vibration: Boolean, val silencedByPhone: Boolean)

object AppFeedback {

    private const val PULSE_GAP_MILLIS = 140L
    private const val MAX_WAIT_SECONDS = 4L

    /**
     * Suena y vibra como un aviso, con los ajustes guardados de la cuenta.
     *
     * Si se llama fuera del hilo principal (por ejemplo, desde un aviso en segundo plano),
     * espera a que termine el sonido para que no se corte.
     *
     * @param context contexto de la app.
     * @return qué se hizo, para la analítica de uso.
     */
    fun alert(context: Context): FeedbackResult {
        val settings = FeedbackPreference.current(context)
        val sound = NotificationHelper.currentSound(context)
        val wantsSound = sound != NotificationSound.SILENCIO && settings.soundVolume > 0
        val mode = (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).ringerMode
        if (mode == AudioManager.RINGER_MODE_SILENT) {
            return FeedbackResult(sound = false, vibration = false, silencedByPhone = true)
        }

        val vibrated = settings.vibrationPulses > 0 && vibrate(context, settings.vibrationPulses, settings.vibrationStrength)
        var played = false
        if (mode == AudioManager.RINGER_MODE_NORMAL && wantsSound) {
            played = playSound(
                context = context,
                sound = sound,
                volumePercent = settings.soundVolume,
                waitUntilDone = Looper.myLooper() != Looper.getMainLooper()
            )
        }
        return FeedbackResult(sound = played, vibration = vibrated, silencedByPhone = wantsSound && !played)
    }

    /**
     * Vibra solo (por ejemplo, al terminar el tiempo de una tarea), con los ajustes guardados.
     *
     * @param context contexto de la app.
     */
    fun vibrateOnly(context: Context) {
        val settings: FeedbackSettings = FeedbackPreference.current(context)
        vibrate(context, settings.vibrationPulses, settings.vibrationStrength)
    }

    /**
     * Reproduce [sound] una vez al volumen indicado.
     *
     * @param context contexto de la app.
     * @param sound sonido; [NotificationSound.MASCOTA] usa el de la mascota elegida.
     * @param volumePercent volumen de 0 a 100, sobre el volumen de notificaciones del celular.
     * @param waitUntilDone `true` para esperar a que termine (solo fuera del hilo principal).
     * @return `true` si empezó a sonar.
     */
    fun playSound(context: Context, sound: NotificationSound, volumePercent: Int, waitUntilDone: Boolean = false): Boolean {
        if (volumePercent <= 0) return false
        val uri = sound.uri(context) ?: return false
        val volume = volumePercent / 100f
        val done = CountDownLatch(1)
        val player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(NotificationSound.AUDIO_ATTRIBUTES)
                setDataSource(context, uri)
                setVolume(volume, volume)
                setOnCompletionListener { it.release(); done.countDown() }
                setOnErrorListener { mp, _, _ -> mp.release(); done.countDown(); true }
                prepare()
                start()
            }
        }.getOrNull() ?: return false
        if (waitUntilDone) {
            runCatching { done.await(MAX_WAIT_SECONDS, TimeUnit.SECONDS) }
            if (done.count > 0) runCatching { player.release() }
        }
        return true
    }

    /**
     * Vibra [pulses] veces con la fuerza indicada. No hace nada con 0 toques.
     *
     * @param context contexto de la app.
     * @param pulses número de toques.
     * @param strength fuerza de cada toque.
     * @return `true` si el celular vibró.
     */
    fun vibrate(context: Context, pulses: Int, strength: VibrationStrength): Boolean {
        if (pulses <= 0) return false
        val vibrator = vibratorOf(context) ?: return false
        if (!vibrator.hasVibrator()) return false

        val timings = LongArray(pulses * 2) { index ->
            if (index % 2 == 0) (if (index == 0) 0L else PULSE_GAP_MILLIS) else strength.pulseMillis
        }
        val amplitudes = IntArray(pulses * 2) { index -> if (index % 2 == 0) 0 else strength.amplitude }
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
            VibrationEffect.createWaveform(timings, -1)
        }
        return runCatching { vibrator.vibrate(effect) }.isSuccess
    }

    private fun vibratorOf(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
}
