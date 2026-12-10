package com.mhealt.app.data.local.preferences

import android.content.Context

/**
 * Sonido elegido para los avisos de Equilibria.
 *
 * Guarda solo la clave del sonido (`NotificationSound.key`); no sale del
 * celular. Si nunca se eligió, se usa el sonido por defecto. Desde la
 * 0.13.0 cada cuenta tiene el suyo ([AccountPreferences]).
 *
 * @since 0.13.0
 */
object SoundPreference {

    private const val PREFERENCES = "mhealt_sound_preferences"
    private const val KEY_SOUND = "notification_sound"

    /**
     * Clave del sonido elegido.
     *
     * @return la clave, o `null` si nunca se eligió.
     */
    fun getSoundKey(context: Context): String? =
        AccountPreferences.get(context, PREFERENCES).getString(KEY_SOUND, null)

    /**
     * Guarda el sonido elegido.
     *
     * @param key clave del sonido (`NotificationSound.key`).
     */
    fun setSoundKey(context: Context, key: String) {
        AccountPreferences.get(context, PREFERENCES)
            .edit().putString(KEY_SOUND, key).apply()
    }
}
