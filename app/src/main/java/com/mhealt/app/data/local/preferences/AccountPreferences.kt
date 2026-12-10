package com.mhealt.app.data.local.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.google.firebase.auth.FirebaseAuth

/**
 * Preferencias guardadas por cuenta.
 *
 * Cada cuenta de Google tiene su propio archivo (`<nombre>__<uid>`): al
 * cerrar sesión la configuración se queda guardada en el celular, y si entra
 * otra cuenta empieza con la configuración por defecto. Si la persona vuelve
 * a entrar, recupera la suya.
 *
 * Las versiones anteriores guardaban todo en un solo archivo. La primera
 * cuenta que lo lee se queda con esos valores (solo una vez), para que nadie
 * pierda su configuración al actualizar.
 *
 * Sin sesión iniciada se usa el archivo sin cuenta.
 *
 * @since 0.13.0
 */
object AccountPreferences {

    private const val META = "mhealt_account_preferences_meta"
    private const val KEY_LEGACY_OWNER = "legacy_owner_"

    /**
     * Preferencias de [baseName] para la cuenta con sesión iniciada.
     *
     * @param context contexto de la app.
     * @param baseName nombre del archivo de preferencias (el mismo de antes de la 0.13.0).
     * @param uid cuenta; por defecto, la que tiene la sesión iniciada.
     */
    fun get(
        context: Context,
        baseName: String,
        uid: String? = currentUid()
    ): SharedPreferences {
        if (uid == null) return context.getSharedPreferences(baseName, Context.MODE_PRIVATE)

        val scoped = context.getSharedPreferences("${baseName}__$uid", Context.MODE_PRIVATE)
        claimLegacyIfFirst(context, baseName, uid, scoped)
        return scoped
    }

    /** Cuenta con sesión iniciada, o `null`. */
    fun currentUid(): String? =
        runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

    // La primera cuenta que abre la app tras actualizar hereda la configuración anterior.
    private fun claimLegacyIfFirst(
        context: Context,
        baseName: String,
        uid: String,
        scoped: SharedPreferences
    ) {
        val meta = context.getSharedPreferences(META, Context.MODE_PRIVATE)
        val ownerKey = KEY_LEGACY_OWNER + baseName
        if (meta.contains(ownerKey)) return

        val legacy = context.getSharedPreferences(baseName, Context.MODE_PRIVATE)
        if (scoped.all.isEmpty() && legacy.all.isNotEmpty()) {
            scoped.edit {
                legacy.all.forEach { (key, value) ->
                    when (value) {
                        is Int -> putInt(key, value)
                        is Long -> putLong(key, value)
                        is Boolean -> putBoolean(key, value)
                        is Float -> putFloat(key, value)
                        is String -> putString(key, value)
                        is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
                    }
                }
            }
        }
        meta.edit { putString(ownerKey, uid) }
    }
}
