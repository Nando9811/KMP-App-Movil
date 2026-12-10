package com.mhealt.app.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhealt.app.R

// Colores del prototipo Equilibria v8.
private val Teal = Color(0xFF2E9E7B)
private val TealLight = Color(0xFFE4F4EE)
private val Ink = Color(0xFF16303A)
private val Muted = Color(0xFF6B7680)
private val CardBg = Color(0xFFF6F5F1)
private val Coral = Color(0xFFC4452D)
private val CoralLight = Color(0xFFFBEAE6)
private val GoogleBorder = Color(0xFFD3D8DC)
private val GoogleBlue = Color(0xFF4285F4)

/**
 * Opción elegida en el selector de la bienvenida: crear cuenta o iniciar sesión.
 *
 * @since 0.6.0
 */
enum class AuthMode { REGISTER, LOGIN }

/**
 * Mensaje que se muestra en el recuadro de error de la bienvenida.
 *
 * @property title título corto del error.
 * @property message explicación para el usuario.
 * @property actionLabel texto del botón que ayuda a corregirlo (por ejemplo, cambiar a *Iniciar sesión*), o `null` si no hay botón.
 * @since 0.6.0
 */
data class WelcomeError(
    val title: String,
    val message: String,
    val actionLabel: String? = null
)

/**
 * Pantalla de bienvenida de Equilibria.
 * Muestra al erizo, el selector "Crear cuenta / Iniciar sesión" y el botón
 * "Continuar con Google". No conoce Firebase ni Credential Manager:
 * recibe el modo y el error ya calculados y avisa de cada acción.
 *
 * @since 0.6.0
 */
@Composable
fun WelcomeScreen(
    mode: AuthMode,
    onModeChange: (AuthMode) -> Unit,
    isLoading: Boolean,
    error: WelcomeError?,
    onContinueWithGoogle: () -> Unit,
    onErrorAction: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // El erizo feliz dentro de un círculo verde claro.
        Box(
            modifier = Modifier
                .size(140.dp)
                .clip(CircleShape)
                .background(TealLight),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.erizo_feliz),
                contentDescription = "Erizo feliz",
                modifier = Modifier.size(120.dp),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Equilibria",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink
        )
        Text(
            text = "Pequeños cambios, grandes resultados.",
            fontSize = 14.sp,
            color = Muted,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Selector Crear cuenta / Iniciar sesión.
        ModeSelector(
            selected = mode,
            enabled = !isLoading,
            onSelect = onModeChange
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Mensaje de error (cancelación, cuenta no vinculada, perfil existente...).
        if (error != null) {
            ErrorBox(
                error = error,
                enabled = !isLoading,
                onAction = onErrorAction,
                onDismiss = onDismissError
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Botón Continuar con Google.
        OutlinedButton(
            onClick = onContinueWithGoogle,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, GoogleBorder)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = Teal
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = "Conectando con Google...", color = Ink)
            } else {
                Text(
                    text = "G",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = GoogleBlue
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Continuar con Google",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Ink
                )
            }
        }

        Text(
            text = if (mode == AuthMode.REGISTER) {
                "Crearemos tu perfil con el nombre y el correo de tu cuenta de Google."
            } else {
                "Entrarás a tu perfil con tu cuenta de Google."
            },
            fontSize = 12.sp,
            color = Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

@Composable
private fun ModeSelector(
    selected: AuthMode,
    enabled: Boolean,
    onSelect: (AuthMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardBg)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(
            AuthMode.REGISTER to "Crear cuenta",
            AuthMode.LOGIN to "Iniciar sesión"
        ).forEach { (mode, label) ->
            val isSelected = mode == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .clickable(enabled = enabled) { onSelect(mode) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) Teal else Muted
                )
            }
        }
    }
}

@Composable
private fun ErrorBox(
    error: WelcomeError,
    enabled: Boolean,
    onAction: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CoralLight)
            .padding(12.dp)
    ) {
        Text(
            text = error.title,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = Coral
        )
        Text(
            text = error.message,
            fontSize = 12.sp,
            color = Ink,
            modifier = Modifier.padding(top = 2.dp)
        )
        if (error.actionLabel != null) {
            Button(
                onClick = onAction,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) {
                Text(text = error.actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text(text = if (error.actionLabel != null) "Usar otra cuenta" else "Entendido", color = Coral)
        }
    }
}

@Preview(showBackground = true, heightDp = 720)
@Composable
private fun WelcomeScreenPreview() {
    MaterialTheme {
        WelcomeScreen(
            mode = AuthMode.LOGIN,
            onModeChange = {},
            isLoading = false,
            error = null,
            onContinueWithGoogle = {},
            onErrorAction = {},
            onDismissError = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 720)
@Composable
private fun WelcomeScreenNotLinkedPreview() {
    MaterialTheme {
        WelcomeScreen(
            mode = AuthMode.LOGIN,
            onModeChange = {},
            isLoading = false,
            error = WelcomeError(
                title = "Esta cuenta no está vinculada a un perfil",
                message = "correo@ejemplo.com no tiene un perfil en Equilibria. " +
                        "Puedes intentar con otra cuenta o registrarte con esta.",
                actionLabel = "Registrarme con esta cuenta"
            ),
            onContinueWithGoogle = {},
            onErrorAction = {},
            onDismissError = {}
        )
    }
}
