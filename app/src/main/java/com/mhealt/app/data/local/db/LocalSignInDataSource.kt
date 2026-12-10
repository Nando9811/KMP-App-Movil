package com.mhealt.app.data.local.db

/**
 * Reemplaza al selector de cuentas de Google en la versión de prueba.
 *
 * No muestra ningún selector: devuelve un token fijo para entrar con el
 * usuario de prueba.
 *
 * @since 0.15.0
 */
class LocalSignInDataSource {

    /** Token fijo de la versión de prueba. */
    fun getToken(): String = TEST_TOKEN

    /** No hay cuenta que olvidar en la versión de prueba. */
    fun clearCredentialState() = Unit

    private companion object {
        const val TEST_TOKEN = "modo-prueba"
    }
}
