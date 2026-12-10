package com.mhealt.app.data.local.preferences

import android.content.Context
import com.mhealt.app.domain.model.ProfileSetup

/**
 * Copia en el celular de los datos iniciales de cada cuenta.
 *
 * Sirve para no consultar la base de datos local cada vez que se abre la app y para
 * que el NMP-Q inicial tome la edad y el programa sin volver a pedirlos.
 * Las claves llevan el UID, así cada cuenta del celular tiene los suyos.
 * La fuente de verdad sigue siendo `users/{uid}` en la base de datos local.
 *
 * @since 0.13.0
 */
object ProfileSetupPreference {

    private const val PREFERENCES = "mhealt_profile_setup"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    /** `true` si la cuenta ya llenó sus datos iniciales en este celular. */
    fun isDone(context: Context, uid: String): Boolean =
        prefs(context).getBoolean("done_$uid", false)

    /** Guarda la copia local de los datos iniciales de la cuenta. */
    fun save(context: Context, uid: String, setup: ProfileSetup) {
        prefs(context).edit()
            .putBoolean("done_$uid", true)
            .putString("name_$uid", setup.preferredName)
            .putInt("age_$uid", setup.age)
            .putString("program_$uid", setup.program)
            .putString("sex_$uid", setup.sex)
            .apply()
    }

    /**
     * Datos iniciales guardados en el celular.
     *
     * @return los datos, o `null` si la cuenta no los ha llenado aquí.
     */
    fun get(context: Context, uid: String): ProfileSetup? {
        if (!isDone(context, uid)) return null
        val p = prefs(context)
        return ProfileSetup(
            preferredName = p.getString("name_$uid", "").orEmpty(),
            age = p.getInt("age_$uid", 0),
            program = p.getString("program_$uid", "").orEmpty(),
            sex = p.getString("sex_$uid", null)
        )
    }

    /** Borra la copia local de todas las cuentas (por ejemplo, al darse de baja). */
    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
