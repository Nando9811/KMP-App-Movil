package com.mhealt.app.data.local.preferences

import android.content.Context
import androidx.annotation.RawRes
import androidx.core.content.edit
import com.mhealt.app.R
import com.mhealt.app.data.local.study.StudyLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Sonidos continuos de relajación para la respiración guiada y el descanso visual (0.14.0).
 *
 * Cada uno es un bucle de 24 segundos que se repite sin cortes (`res/raw/relax_*.ogg`).
 *
 * @property key valor guardado y enviado en la analítica de uso.
 * @property label nombre visible.
 * @property rawRes archivo de audio.
 * @since 0.14.0
 */
enum class RelaxSound(val key: String, val label: String, @param:RawRes val rawRes: Int) {
    /** Olas del mar. */
    MAR("mar", "Mar", R.raw.relax_mar),
    /** Pájaros y brisa. */
    PAJAROS("pajaros", "Pájaros", R.raw.relax_pajaros),
    /** Agua de una quebrada. */
    QUEBRADA("quebrada", "Quebrada", R.raw.relax_quebrada),
    /** Viento suave. */
    VIENTO("viento", "Viento", R.raw.relax_viento),
    /** Jazz tranquilo. */
    JAZZ("jazz", "Jazz", R.raw.relax_jazz);

    /** Funciones de apoyo de [RelaxSound]. */
    companion object {
        /** Sonido con la clave [key], o `null` si no existe. */
        fun fromKey(key: String?): RelaxSound? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Ajustes del sonido de relajación (0.14.0).
 *
 * @property breathingOn `true` para que la respiración guiada empiece con sonido.
 * @property breathingSound sonido de la respiración guiada.
 * @property visualRestOn `true` para que el descanso visual empiece con sonido.
 * @property visualRestSound sonido del descanso visual.
 * @property volume volumen de 0 a 100, sobre el volumen multimedia del celular.
 * @since 0.14.0
 */
data class RelaxSoundSettings(
    val breathingOn: Boolean = true,
    val breathingSound: RelaxSound = RelaxSound.MAR,
    val visualRestOn: Boolean = true,
    val visualRestSound: RelaxSound = RelaxSound.PAJAROS,
    val volume: Int = 60
)

/**
 * Guarda, por cuenta, el sonido de relajación de cada actividad (0.14.0).
 *
 * @since 0.14.0
 */
object RelaxSoundPreference {

    private const val PREFERENCES = "mhealt_relax_sound_preferences"
    private const val KEY_BREATHING_ON = "breathing_on"
    private const val KEY_BREATHING_SOUND = "breathing_sound"
    private const val KEY_VISUAL_REST_ON = "visual_rest_on"
    private const val KEY_VISUAL_REST_SOUND = "visual_rest_sound"
    private const val KEY_VOLUME = "volume"

    private val state = MutableStateFlow(RelaxSoundSettings())
    private var loadedFor: String? = null

    /**
     * Ajustes actuales; se vuelven a leer si cambió la cuenta.
     *
     * @param context contexto de la app.
     */
    fun settings(context: Context): StateFlow<RelaxSoundSettings> {
        val uid = AccountPreferences.currentUid()
        if (loadedFor != uid || loadedFor == null) {
            state.value = read(context, uid)
            loadedFor = uid
        }
        return state.asStateFlow()
    }

    /**
     * Ajustes leídos de nuevo del celular.
     *
     * @param context contexto de la app.
     */
    fun current(context: Context): RelaxSoundSettings {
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
    fun save(context: Context, settings: RelaxSoundSettings) {
        val clean = settings.copy(volume = settings.volume.coerceIn(0, 100))
        AccountPreferences.get(context, PREFERENCES).edit {
            putBoolean(KEY_BREATHING_ON, clean.breathingOn)
            putString(KEY_BREATHING_SOUND, clean.breathingSound.key)
            putBoolean(KEY_VISUAL_REST_ON, clean.visualRestOn)
            putString(KEY_VISUAL_REST_SOUND, clean.visualRestSound.key)
            putInt(KEY_VOLUME, clean.volume)
        }
        loadedFor = AccountPreferences.currentUid()
        state.value = clean
        // Analítica de uso: cambio de configuración con su hora.
        StudyLog.checkSettings(context)
    }

    private fun read(context: Context, uid: String?): RelaxSoundSettings {
        val preferences = AccountPreferences.get(context, PREFERENCES, uid)
        val defaults = RelaxSoundSettings()
        return RelaxSoundSettings(
            breathingOn = preferences.getBoolean(KEY_BREATHING_ON, defaults.breathingOn),
            breathingSound = RelaxSound.fromKey(preferences.getString(KEY_BREATHING_SOUND, null))
                ?: defaults.breathingSound,
            visualRestOn = preferences.getBoolean(KEY_VISUAL_REST_ON, defaults.visualRestOn),
            visualRestSound = RelaxSound.fromKey(preferences.getString(KEY_VISUAL_REST_SOUND, null))
                ?: defaults.visualRestSound,
            volume = preferences.getInt(KEY_VOLUME, defaults.volume)
        )
    }
}
