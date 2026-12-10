package com.mhealt.app.data.local.preferences

import com.mhealt.app.data.local.study.StudyLog
import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Si la mascota se muestra animada o quieta (ajuste de Perfil).
 *
 * Por defecto está animada. Se guarda por cuenta ([AccountPreferences]) y
 * avisa a las pantallas abiertas cuando cambia, para que el erizo deje de
 * moverse (o vuelva a hacerlo) sin reiniciar la app.
 *
 * @since 0.13.0
 */
object PetAnimationPreference {

    private const val PREFERENCES = "mhealt_pet_preferences"
    private const val KEY_ANIMATED = "pet_animated"

    private val state = MutableStateFlow(true)
    private var loadedFor: String? = null

    /**
     * Ajuste actual; se vuelve a leer si cambió la cuenta.
     *
     * @param context contexto de la app.
     * @return `true` si la mascota se anima.
     */
    fun animated(context: Context): StateFlow<Boolean> {
        val uid = AccountPreferences.currentUid()
        if (loadedFor != uid || loadedFor == null) {
            state.value = AccountPreferences.get(context, PREFERENCES, uid).getBoolean(KEY_ANIMATED, true)
            loadedFor = uid
        }
        return state.asStateFlow()
    }

    /**
     * Guarda el ajuste.
     *
     * @param context contexto de la app.
     * @param animated `true` para animar la mascota; `false` para mostrarla quieta.
     */
    fun setAnimated(context: Context, animated: Boolean) {
        AccountPreferences.get(context, PREFERENCES).edit { putBoolean(KEY_ANIMATED, animated) }
        loadedFor = AccountPreferences.currentUid()
        state.value = animated
        // Analítica de uso: cambio de configuración con su hora (0.13.0).
        StudyLog.checkSettings(context)
    }
}
