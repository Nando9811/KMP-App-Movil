package com.mhealt.app.data.local.db

import android.content.Context
import android.content.SharedPreferences
import com.mhealt.app.domain.model.AuthUser

/**
 * Sesión de la versión de prueba.
 *
 * No hay cuentas reales: hay un único usuario de prueba guardado en el
 * celular. "Crear cuenta" e "Iniciar sesión" solo abren o cierran su sesión.
 *
 * @since 0.15.0
 */
object LocalSession {

    /** ID fijo del usuario de prueba. */
    const val TEST_UID = "usuario-prueba"

    /** Nombre que se muestra antes de completar los datos iniciales. */
    const val TEST_NAME = "Usuario de prueba"

    /** Correo ficticio del usuario de prueba. */
    const val TEST_EMAIL = "usuario@prueba.local"

    private const val PREFS = "equilibria_local_session"
    private const val KEY_SIGNED_IN = "signed_in"

    @Volatile
    private var prefs: SharedPreferences? = null

    // Si no hay contexto (vistas previas), la sesión vive solo en memoria.
    @Volatile
    private var signedInMemory = false

    /** Prepara la sesión con el contexto de la app. */
    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    /** Usuario de prueba. */
    val testUser: AuthUser
        get() = AuthUser(uid = TEST_UID, name = TEST_NAME, email = TEST_EMAIL, photoUrl = null)

    /** `true` si la sesión está abierta. */
    val isSignedIn: Boolean
        get() = prefs?.getBoolean(KEY_SIGNED_IN, false) ?: signedInMemory

    /** Abre la sesión del usuario de prueba y lo devuelve. */
    fun signIn(): AuthUser {
        prefs?.edit()?.putBoolean(KEY_SIGNED_IN, true)?.apply() ?: run { signedInMemory = true }
        return testUser
    }

    /** Cierra la sesión. */
    fun signOut() {
        prefs?.edit()?.putBoolean(KEY_SIGNED_IN, false)?.apply() ?: run { signedInMemory = false }
    }

    /** Usuario con sesión abierta, o `null`. */
    fun currentUser(): AuthUser? = if (isSignedIn) testUser else null
}
