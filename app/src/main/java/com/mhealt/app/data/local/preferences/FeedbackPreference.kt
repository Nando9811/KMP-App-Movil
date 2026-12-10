package com.mhealt.app.data.local.preferences

import com.mhealt.app.data.local.study.StudyLog
import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Fuerza de la vibración.
 *
 * @property label nombre visible.
 * @property amplitude intensidad del motor (1 a 255) en los celulares que la permiten.
 * @property pulseMillis duración de cada toque; también marca la diferencia en los celulares sin control de intensidad.
 * @since 0.13.0
 */
enum class VibrationStrength(val label: String, val amplitude: Int, val pulseMillis: Long) {
    SUAVE("Suave", 70, 90),
    MEDIA("Media", 160, 160),
    FUERTE("Fuerte", 255, 260)
}

/**
 * Ajustes de sonido, vibración, concentración y avisos del límite de una cuenta.
 *
 * @property soundVolume volumen de los sonidos de la app, de 0 a 100 (sobre el volumen de notificaciones del celular).
 * @property vibrationPulses toques de vibración por aviso, de 0 (sin vibración) a [MAX_PULSES].
 * @property vibrationStrength fuerza de cada toque.
 * @property focusSilence `true` para dejar pasar solo llamadas mientras se hace una tarea.
 * @property focusPin `true` para fijar la app en pantalla mientras se hace una tarea.
 * @property limitAlerts `true` para recibir avisos del límite diario (interruptor general).
 * @property limitAlertOneHour aviso cuando falta 1 hora para el límite.
 * @property limitAlertThirtyMinutes aviso cuando faltan 30 minutos.
 * @property limitAlertReached aviso al llegar al límite.
 * @since 0.13.0
 */
data class FeedbackSettings(
    val soundVolume: Int = 80,
    val vibrationPulses: Int = 2,
    val vibrationStrength: VibrationStrength = VibrationStrength.MEDIA,
    val focusSilence: Boolean = false,
    val focusPin: Boolean = false,
    val limitAlerts: Boolean = true,
    val limitAlertOneHour: Boolean = true,
    val limitAlertThirtyMinutes: Boolean = true,
    val limitAlertReached: Boolean = true
) {
    /** Constantes de [FeedbackSettings]. */
    companion object {
        /** Máximo de toques de vibración. */
        const val MAX_PULSES = 3
    }
}

/**
 * Guarda los ajustes de sonido, vibración, concentración y avisos del límite (Perfil → Configuración).
 *
 * Se guardan por cuenta ([AccountPreferences]) y avisan a las pantallas abiertas cuando cambian.
 *
 * @since 0.13.0
 */
object FeedbackPreference {

    private const val PREFERENCES = "mhealt_feedback_preferences"
    private const val KEY_VOLUME = "sound_volume"
    private const val KEY_PULSES = "vibration_pulses"
    private const val KEY_STRENGTH = "vibration_strength"
    private const val KEY_FOCUS_SILENCE = "focus_silence"
    private const val KEY_FOCUS_PIN = "focus_pin"
    private const val KEY_LIMIT_ALERTS = "limit_alerts"
    private const val KEY_LIMIT_ONE_HOUR = "limit_alert_one_hour"
    private const val KEY_LIMIT_THIRTY = "limit_alert_thirty_minutes"
    private const val KEY_LIMIT_REACHED = "limit_alert_reached"

    private val state = MutableStateFlow(FeedbackSettings())
    private var loadedFor: String? = null

    /**
     * Ajustes actuales; se vuelven a leer si cambió la cuenta.
     *
     * @param context contexto de la app.
     */
    fun settings(context: Context): StateFlow<FeedbackSettings> {
        val uid = AccountPreferences.currentUid()
        if (loadedFor != uid || loadedFor == null) {
            state.value = read(context, uid)
            loadedFor = uid
        }
        return state.asStateFlow()
    }

    /**
     * Ajustes leídos de nuevo del celular (para un aviso en segundo plano).
     *
     * @param context contexto de la app.
     */
    fun current(context: Context): FeedbackSettings {
        val uid = AccountPreferences.currentUid()
        return read(context, uid).also {
            state.value = it
            loadedFor = uid
        }
    }

    /**
     * Guarda los ajustes de la cuenta actual.
     *
     * @param context contexto de la app.
     * @param settings ajustes nuevos.
     */
    fun save(context: Context, settings: FeedbackSettings) {
        val clean = settings.copy(
            soundVolume = settings.soundVolume.coerceIn(0, 100),
            vibrationPulses = settings.vibrationPulses.coerceIn(0, FeedbackSettings.MAX_PULSES)
        )
        AccountPreferences.get(context, PREFERENCES).edit {
            putInt(KEY_VOLUME, clean.soundVolume)
            putInt(KEY_PULSES, clean.vibrationPulses)
            putString(KEY_STRENGTH, clean.vibrationStrength.name)
            putBoolean(KEY_FOCUS_SILENCE, clean.focusSilence)
            putBoolean(KEY_FOCUS_PIN, clean.focusPin)
            putBoolean(KEY_LIMIT_ALERTS, clean.limitAlerts)
            putBoolean(KEY_LIMIT_ONE_HOUR, clean.limitAlertOneHour)
            putBoolean(KEY_LIMIT_THIRTY, clean.limitAlertThirtyMinutes)
            putBoolean(KEY_LIMIT_REACHED, clean.limitAlertReached)
        }
        loadedFor = AccountPreferences.currentUid()
        state.value = clean
        // Analítica de uso: cambio de configuración con su hora (0.13.0).
        StudyLog.checkSettings(context)
    }

    private fun read(context: Context, uid: String?): FeedbackSettings {
        val preferences = AccountPreferences.get(context, PREFERENCES, uid)
        val defaults = FeedbackSettings()
        return FeedbackSettings(
            soundVolume = preferences.getInt(KEY_VOLUME, defaults.soundVolume),
            vibrationPulses = preferences.getInt(KEY_PULSES, defaults.vibrationPulses),
            vibrationStrength = VibrationStrength.entries
                .firstOrNull { it.name == preferences.getString(KEY_STRENGTH, null) }
                ?: defaults.vibrationStrength,
            focusSilence = preferences.getBoolean(KEY_FOCUS_SILENCE, defaults.focusSilence),
            focusPin = preferences.getBoolean(KEY_FOCUS_PIN, defaults.focusPin),
            limitAlerts = preferences.getBoolean(KEY_LIMIT_ALERTS, defaults.limitAlerts),
            limitAlertOneHour = preferences.getBoolean(KEY_LIMIT_ONE_HOUR, defaults.limitAlertOneHour),
            limitAlertThirtyMinutes = preferences.getBoolean(KEY_LIMIT_THIRTY, defaults.limitAlertThirtyMinutes),
            limitAlertReached = preferences.getBoolean(KEY_LIMIT_REACHED, defaults.limitAlertReached)
        )
    }
}
