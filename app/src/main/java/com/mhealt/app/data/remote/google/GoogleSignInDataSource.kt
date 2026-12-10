
package com.mhealt.app.data.remote.google

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/**
 * Gestiona la autenticación con Google mediante Credential Manager.
 * Permite seleccionar una cuenta y obtener el ID Token que Firebase necesita.
 *
 * @since 0.6.0
 */
class GoogleSignInDataSource(
    private val context: Context
) {

    private val credentialManager = CredentialManager.create(context)

    /**
     * Muestra el selector de cuentas de Google y devuelve el ID Token de la cuenta elegida.
     *
     * Muestra todas las cuentas del celular, no solo las que ya entraron antes.
     *
     * @return ID Token para iniciar sesión en Firebase.
     * @throws androidx.credentials.exceptions.GetCredentialException si el usuario cancela o no hay cuentas.
     * @throws IllegalStateException si la credencial recibida no es de Google.
     */
    suspend fun getGoogleIdToken(): String {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(
                "545509335272-rdo3ll95sbgqkk8909ja9ndi4cddmlus.apps.googleusercontent.com"
            )
            .setFilterByAuthorizedAccounts(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val result = credentialManager.getCredential(
            context = context,
            request = request
        )

        val credential = result.credential

        if (
            credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw IllegalStateException(
                "No se recibió una credencial válida de Google."
            )
        }

        val googleCredential =
            GoogleIdTokenCredential.createFrom(credential.data)

        return googleCredential.idToken
    }

    /**
     * Olvida la cuenta elegida, para que el próximo inicio de sesión vuelva a mostrar el selector.
     */
    suspend fun clearCredentialState() {
        credentialManager.clearCredentialState(
            androidx.credentials.ClearCredentialStateRequest()
        )
    }
}
