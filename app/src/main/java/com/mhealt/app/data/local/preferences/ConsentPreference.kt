package com.mhealt.app.data.local.preferences

import android.content.Context

/**
 * Guarda en el celular la aceptación del consentimiento (términos y privacidad).
 *
 * Se acepta antes de iniciar sesión, así que primero se guarda aquí; al entrar
 * a la app se sube a la base de datos local y se anota para qué usuario ya se subió.
 *
 * @since 0.12.0
 */
object ConsentPreference {

    private const val PREFS_NAME = "mhealt_consent_preferences"

    private const val KEY_VERSION = "accepted_version"
    private const val KEY_ACCEPTED_AT = "accepted_at"
    private const val KEY_SYNCED_UID = "synced_uid"

    private fun getPreferences(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Indica si se aceptó esta versión del consentimiento.
     *
     * @param context contexto de la app.
     * @param version versión vigente del texto.
     */
    fun hasAccepted(context: Context, version: String): Boolean =
        getPreferences(context).getString(KEY_VERSION, null) == version

    /**
     * Guarda la aceptación con la hora actual. Borra la marca de subida para
     * que la nueva aceptación se suba a la base de datos local.
     *
     * @param context contexto de la app.
     * @param version versión del texto aceptado.
     */
    fun accept(context: Context, version: String) {
        getPreferences(context).edit()
            .putString(KEY_VERSION, version)
            .putLong(KEY_ACCEPTED_AT, System.currentTimeMillis())
            .remove(KEY_SYNCED_UID)
            .apply()
    }

    /**
     * Versión aceptada, o `null` si no se ha aceptado ninguna.
     *
     * @param context contexto de la app.
     */
    fun acceptedVersion(context: Context): String? =
        getPreferences(context).getString(KEY_VERSION, null)

    /**
     * Fecha de la aceptación en milisegundos, o `null` si no se ha aceptado.
     *
     * @param context contexto de la app.
     */
    fun acceptedAt(context: Context): Long? =
        getPreferences(context).getLong(KEY_ACCEPTED_AT, 0L).takeIf { it > 0L }

    /**
     * Indica si la aceptación ya se subió a la base de datos local para este usuario.
     *
     * @param context contexto de la app.
     * @param uid ID del usuario.
     */
    fun isSyncedFor(context: Context, uid: String): Boolean =
        getPreferences(context).getString(KEY_SYNCED_UID, null) == uid

    /**
     * Anota que la aceptación ya se subió a la base de datos local para este usuario.
     *
     * @param context contexto de la app.
     * @param uid ID del usuario.
     */
    fun markSynced(context: Context, uid: String) {
        getPreferences(context).edit().putString(KEY_SYNCED_UID, uid).apply()
    }

    /**
     * Borra la aceptación; se usa al darse de baja. La próxima vez
     * que se abra la app se pedirá de nuevo el consentimiento.
     *
     * @param context contexto de la app.
     */
    fun clear(context: Context) {
        getPreferences(context).edit().clear().apply()
    }
}
