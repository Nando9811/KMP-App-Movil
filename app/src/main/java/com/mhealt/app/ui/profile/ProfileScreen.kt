package com.mhealt.app.ui.profile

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Switch
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhealt.app.R
import com.mhealt.app.domain.model.UserProfile

// Colores del prototipo Equilibria v8.
private val Teal = Color(0xFF2E9E7B)
private val TealLight = Color(0xFFE4F4EE)
private val Ink = Color(0xFF16303A)
private val Muted = Color(0xFF6B7680)
private val CardBg = Color(0xFFF6F5F1)
private val Border = Color(0xFFECEAE3)
private val Blue = Color(0xFF4C8DDE)
private val BlueLight = Color(0xFFEAF1FC)
private val Purple = Color(0xFF8B6FE0)
private val PurpleLight = Color(0xFFF1EDFB)
private val Pink = Color(0xFFE0609A)
private val PinkLight = Color(0xFFFCEAF1)
private val Coral = Color(0xFFC4452D)
private val CoralSoft = Color(0xFFE8735A)
private val CoralLight = Color(0xFFFBEAE6)

/**
 * Estado del cuestionario NMP-Q final en Perfil: cargando, todavía bloqueado, disponible o ya respondido.
 *
 * @since 0.10.0
 */
enum class FinalEvaluationState { LOADING, LOCKED, AVAILABLE, DONE }

/**
 * Datos ya preparados que muestra la pantalla de Perfil.
 *
 * Nunca incluye puntajes del NMP-Q, solo fechas y estado.
 *
 * @property name nombre de la cuenta de Google.
 * @property email correo de la cuenta de Google.
 * @property interventions resumen de las intervenciones activadas.
 * @property reminders resumen del recordatorio diario.
 * @property usagePermission `true` si hay acceso a datos de uso.
 * @property notificationPermission `true` si se pueden enviar notificaciones.
 * @since 0.6.0
 */
data class ProfileSummary(
    val name: String?,
    val email: String?,
    val interventions: String,
    val reminders: String,
    val usagePermission: Boolean,
    val notificationPermission: Boolean,
    /** Datos generales del NMP-Q inicial, ya en texto; `null` si aún no se responde. */
    val personalData: String? = null,
    /** Nombre actual del erizo. */
    val petName: String = UserProfile.DEFAULT_PET_NAME,
    /** `true` si el usuario puede cambiar el nombre del erizo. */
    val canNamePet: Boolean = false,
    /** `true` si ya respondió el NMP-Q inicial. */
    val initialDone: Boolean = false,
    /** Texto bajo el NMP-Q inicial, por ejemplo la fecha en que se respondió. */
    val initialSubtitle: String = "Aún no registrada",
    /** Estado del NMP-Q final. */
    val finalState: FinalEvaluationState = FinalEvaluationState.LOADING,
    /** Texto bajo el NMP-Q final, por ejemplo desde cuándo estará disponible. */
    val finalSubtitle: String = "Cargando…",
    /** Fecha y versión del consentimiento aceptado, ya en texto. @since 0.12.0 */
    val consentSubtitle: String = "Versión vigente",
    /** Nombre del sonido elegido para los avisos. @since 0.13.0 */
    val soundLabel: String = "Sonido de mi mascota"
)

/**
 * Pantalla de Perfil, basada en el prototipo Equilibria v8.
 * Reúne la cuenta de Google, los datos personales (del NMP-Q inicial), la mascota,
 * la configuración, la evaluación NMP-Q, los permisos y el cierre de sesión.
 * No conoce la base de datos local ni las preferencias: recibe un resumen ya calculado
 * y avisa de cada acción mediante callbacks. Nunca muestra puntajes del NMP-Q.
 *
 * @since 0.6.0
 */
@Composable
fun ProfileScreen(
    summary: ProfileSummary,
    isLoading: Boolean,
    errorMessage: String?,
    onOpenInterventions: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOutConfirmed: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    onEditPetName: () -> Unit = {},
    onAnswerFinal: () -> Unit = {},
    onOpenConsent: () -> Unit = {},
    onWithdrawConfirmed: (deleteData: Boolean) -> Unit = {},
    isWithdrawing: Boolean = false,
    onEditPersonalData: () -> Unit = {}
) {
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    var showWithdraw by rememberSaveable { mutableStateOf(false) }
    val displayName = summary.name?.takeIf { it.isNotBlank() } ?: "Usuario"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Perfil",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Ink
        )

        // Encabezado: avatar, nombre, correo y cuenta de Google.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Teal),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initialsOf(displayName),
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = displayName,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            if (summary.email != null) {
                Text(text = summary.email, fontSize = 13.sp, color = Muted)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Pill(text = "Cuenta de prueba", background = BlueLight, color = Blue)
        }

        // MI CUENTA
        SectionTitle("Mi cuenta")
        SettingsRow(
            leading = { IconBadge(Icons.Outlined.Person, BlueLight, Blue) },
            title = "Datos personales",
            subtitle = summary.personalData ?: "Aún no registrados",
            trailing = { Pill(text = "Editar", background = BlueLight, color = Blue) },
            onClick = onEditPersonalData
        )
        HorizontalDivider(color = Border)
        SettingsRow(
            leading = { PetBadge(summary.petName) },
            title = "Mi mascota",
            subtitle = "${summary.petName} · Erizo",
            trailing = {
                if (summary.canNamePet) {
                    Pill(text = "Cambiar nombre", background = TealLight, color = Teal)
                } else {
                    Pill(text = "🔒 Primer paso", background = Border, color = Muted)
                }
            },
            onClick = if (summary.canNamePet) onEditPetName else null
        )

        // CONFIGURACIÓN
        SectionTitle("Configuración")
        SettingsRow(
            leading = { IconBadge(Icons.Outlined.Lightbulb, PurpleLight, Purple) },
            title = "Intervenciones",
            subtitle = summary.interventions,
            onClick = onOpenInterventions
        )
        HorizontalDivider(color = Border)
        SettingsRow(
            leading = { IconBadge(Icons.Outlined.Notifications, PinkLight, Pink) },
            title = "Recordatorios y avisos",
            subtitle = summary.reminders,
            onClick = onOpenReminders
        )
        HorizontalDivider(color = Border)
        // Sonido, animación, vibración, tareas y permisos (0.13.0).
        val missing = listOfNotNull(
            "datos de uso".takeIf { !summary.usagePermission },
            "notificaciones".takeIf { !summary.notificationPermission }
        )
        SettingsRow(
            leading = { IconBadge(Icons.Outlined.Settings, TealLight, Teal) },
            title = "Ajustes de la app",
            subtitle = if (missing.isEmpty()) "Avisos, sonido (${summary.soundLabel}), vibración y permisos"
            else "Falta el permiso de " + missing.joinToString(" y "),
            trailing = {
                if (missing.isEmpty()) Chevron()
                else Pill(text = "Pendiente", background = CoralLight, color = Coral)
            },
            onClick = onOpenSettings
        )

        // MI EVALUACIÓN (NMP-Q)
        SectionTitle("Mi evaluación (NMP-Q)")
        SettingsRow(
            leading = { IconBadge(Icons.Outlined.ContentPaste, TealLight, Teal) },
            title = "Evaluación inicial",
            subtitle = summary.initialSubtitle,
            trailing = {
                if (summary.initialDone) DonePill()
                else Pill(text = "Pendiente", background = Border, color = Muted)
            }
        )
        HorizontalDivider(color = Border)
        SettingsRow(
            leading = { IconBadge(Icons.Outlined.ContentPaste, BlueLight, Blue) },
            title = "Evaluación final",
            subtitle = summary.finalSubtitle,
            trailing = {
                when (summary.finalState) {
                    FinalEvaluationState.DONE -> DonePill()
                    FinalEvaluationState.AVAILABLE ->
                        Pill(text = "Responder", background = Teal, color = Color.White)
                    else -> Pill(text = "Pendiente", background = Border, color = Muted)
                }
            },
            background = if (summary.finalState == FinalEvaluationState.AVAILABLE) TealLight
            else Color.Transparent,
            onClick = if (summary.finalState == FinalEvaluationState.AVAILABLE) onAnswerFinal else null
        )

        // CUENTA Y PRIVACIDAD
        SectionTitle("Cuenta y privacidad")
        SettingsRow(
            leading = { IconBadge(Icons.Outlined.Description, TealLight, Teal) },
            title = "Términos y privacidad",
            subtitle = summary.consentSubtitle,
            onClick = onOpenConsent
        )
        HorizontalDivider(color = Border)
        SettingsRow(
            leading = { IconBadge(Icons.AutoMirrored.Outlined.ExitToApp, CoralLight, Coral) },
            title = if (isWithdrawing) "Dándote de baja…" else "Darme de baja",
            subtitle = "Dejas de usar tu cuenta y se cierra tu sesión",
            titleColor = Coral,
            onClick = if (isWithdrawing || isLoading) null else ({ showWithdraw = true })
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Error al cerrar sesión.
        if (errorMessage != null) {
            ErrorBox(message = errorMessage, onDismiss = onDismissError)
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Cerrar sesión.
        Button(
            onClick = { showConfirm = true },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CardBg,
                contentColor = CoralSoft,
                disabledContainerColor = CardBg,
                disabledContentColor = CoralSoft
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = CoralSoft
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = "Cerrando sesión...")
            } else {
                Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Cerrar sesión", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    // Confirmación antes de cerrar sesión.
    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text(text = "¿Cerrar sesión?") },
            text = {
                Text(
                    text = "Tendrás que volver a entrar con la cuenta de prueba para usar " +
                            "Equilibria. Tu progreso se conserva."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirm = false
                        onSignOutConfirmed()
                    }
                ) {
                    Text(text = "Cerrar sesión", color = Coral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) {
                    Text(text = "Cancelar")
                }
            }
        )
    }

    // Baja de la cuenta.
    if (showWithdraw) {
        WithdrawDialog(
            onDismiss = { showWithdraw = false },
            onConfirm = { deleteData ->
                showWithdraw = false
                onWithdrawConfirmed(deleteData)
            }
        )
    }
}

/* ---------- componentes ---------- */

// Confirmación de la baja: la persona elige si se borran sus datos o se conservan.
@Composable
private fun WithdrawDialog(onDismiss: () -> Unit, onConfirm: (deleteData: Boolean) -> Unit) {
    var deleteData by rememberSaveable { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "¿Darte de baja?") },
        text = {
            Column {
                Text(
                    text = "Dejaremos de recoger tus datos y cerraremos tu sesión. " +
                            "Elige qué hacemos con lo que ya se guardó:"
                )
                Spacer(modifier = Modifier.height(8.dp))
                ChoiceRow(
                    label = "Borrar todos mis datos.",
                    selected = deleteData,
                    onClick = { deleteData = true }
                )
                ChoiceRow(
                    label = "Conservar lo recogido hasta hoy.",
                    selected = !deleteData,
                    onClick = { deleteData = false }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(deleteData) }) {
                Text(text = "Darme de baja", color = Coral)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = "Cancelar") }
        }
    )
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = Teal)
        )
        Text(text = label, fontSize = 14.sp, color = Ink)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        modifier = Modifier.padding(top = 22.dp, bottom = 4.dp),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = Muted,
        letterSpacing = 0.4.sp
    )
}

@Composable
private fun SettingsRow(
    leading: @Composable () -> Unit,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit = { Chevron() },
    background: Color = Color.Transparent,
    titleColor: Color = Ink,
    onClick: (() -> Unit)? = null
) {
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .then(clickModifier)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 15.sp, color = titleColor)
            Text(text = subtitle, fontSize = 12.sp, color = Muted, lineHeight = 16.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        trailing()
    }
}

@Composable
private fun IconBadge(icon: ImageVector, background: Color, tint: Color) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PetBadge(petName: String) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(TealLight),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.erizo_feliz),
            contentDescription = petName,
            modifier = Modifier.size(34.dp),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun Pill(text: String, background: Color, color: Color) {
    Text(
        text = text,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun DonePill() = Pill(text = "Completada", background = TealLight, color = Teal)

@Composable
private fun Chevron() {
    Text(text = "›", fontSize = 20.sp, color = Color(0xFFB9C1C8))
}

@Composable
private fun ErrorBox(message: String, onDismiss: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CoralLight)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "No pudimos cerrar tu sesión",
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = Coral
        )
        Text(
            text = message,
            fontSize = 12.sp,
            color = Ink
        )
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text(text = "Entendido", color = Coral)
        }
    }
}

// "Ana Lucía Pérez" -> "AL"
private fun initialsOf(name: String): String =
    name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "U" }

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ProfileScreenPreview() {
    MaterialTheme {
        ProfileScreen(
            summary = ProfileSummary(
                name = "Laura García",
                email = "laura.garcia@gmail.com",
                interventions = "Activas: pausas",
                reminders = "Recordatorio de objetivo desactivado",
                usagePermission = true,
                notificationPermission = true,
                personalData = "21 años · Femenino · Ingeniería de Sistemas",
                petName = "Luna",
                canNamePet = true,
                initialDone = true,
                initialSubtitle = "Respondida el 3 dic 2026",
                finalState = FinalEvaluationState.LOCKED,
                finalSubtitle = "Disponible desde el 17 dic 2026"
            ),
            isLoading = false,
            errorMessage = null,
            onOpenInterventions = {},
            onOpenReminders = {},
            onOpenSettings = {},
            onSignOutConfirmed = {},
            onDismissError = {}
        )
    }
}