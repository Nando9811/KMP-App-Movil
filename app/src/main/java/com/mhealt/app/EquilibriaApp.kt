package com.mhealt.app

import android.app.Application
import com.mhealt.app.data.local.db.LocalFirestore
import com.mhealt.app.data.local.db.LocalSession

/**
 * Aplicación de Equilibria (versión de prueba, sin servidor).
 *
 * Prepara la base de datos local y la sesión de prueba antes de que se abra
 * cualquier pantalla o tarea en segundo plano.
 *
 * @since 0.15.0
 */
class EquilibriaApp : Application() {

    override fun onCreate() {
        super.onCreate()
        LocalSession.init(this)
        LocalFirestore.init(this)
    }
}
