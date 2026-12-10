package com.mhealt.app.ui.profile

import com.mhealt.app.data.local.preferences.AccountPreferences
import com.mhealt.app.data.local.preferences.ProfileSetupPreference
import com.mhealt.app.data.local.preferences.QuestionnaireLocalStore
import com.mhealt.app.notifications.DailyReminderScheduler
import com.mhealt.app.domain.model.ProfileSetup
import com.mhealt.app.notifications.NotificationHelper
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mhealt.app.data.remote.google.GoogleSignInDataSource
import com.mhealt.app.domain.model.nmpq.QuestionnaireStatus
import com.mhealt.app.monitoring.usage.UsagePermissionManager
import com.mhealt.app.data.local.preferences.ConsentPreference
import com.mhealt.app.data.local.preferences.InterventionPreference
import com.mhealt.app.data.local.preferences.ReminderPreference
import com.mhealt.app.ui.components.PetNameDialog
import com.mhealt.app.ui.questionnaire.LocalStartFinalQuestionnaire
import com.mhealt.app.ui.auth.AuthViewModel
import com.mhealt.app.ui.auth.AuthViewModelFactory
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

/**
 * Conecta ProfileScreen con los datos reales de MHealt.
 * - Usuario de Google (AuthViewModel).
 * - Resumen de intervenciones y recordatorios (preferencias guardadas).
 * - Estado de los permisos de uso y notificaciones.
 * - Datos personales, mascota y estado del NMP-Q (ProfileViewModel, Firestore).
 * - Cierre de sesión: limpia Credential Manager, cierra Firebase
 *   y avisa con onSignedOut para volver a la bienvenida.
 * - Consentimiento (desde 0.12.0): abre el documento aceptado y permite darse
 *   de baja; al darse de baja borra la aceptación local y cierra la sesión, así
 *   al volver se muestra otra vez el consentimiento.
 *
 * @since 0.6.0
 */
@Composable
fun ProfileRoute(
    onSignedOut: () -> Unit,
    onOpenInterventions: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenConsent: () -> Unit,
    onEditPersonalData: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel(factory = AuthViewModelFactory()),
    profileViewModel: ProfileViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val googleSignIn = remember(context) { GoogleSignInDataSource(context) }
    val startFinalQuestionnaire = LocalStartFinalQuestionnaire.current

    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val extras by profileViewModel.uiState.collectAsStateWithLifecycle()
    var signOutRequested by remember { mutableStateOf(false) }

    // Vuelve a leer preferencias, permisos y datos de Firestore cada vez que la
    // pantalla se muestra (por ejemplo, al regresar de los ajustes del teléfono).
    var refreshKey by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshKey++
        profileViewModel.refresh()
    }
    val local = remember(refreshKey) { readLocalSettings(context) }

    // Mensaje corto al cambiar el nombre del erizo.
    LaunchedEffect(extras.message) {
        extras.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            profileViewModel.messageShown()
        }
    }

    // Solo navega cuando el cierre terminó y ya no hay usuario autenticado.
    LaunchedEffect(signOutRequested, uiState.isLoading, uiState.currentUser) {
        if (signOutRequested && !uiState.isLoading && uiState.currentUser == null) {
            onSignedOut()
        }
    }

    // Cierra Credential Manager y Firebase; onSignedOut llega por el efecto de arriba.
    fun signOut() {
        signOutRequested = true
        // La configuración de la cuenta se queda guardada en el celular, pero
        // sus recordatorios no deben sonar para otra cuenta (0.13.0).
        DailyReminderScheduler.cancel(context)
        // Los avisos ya mostrados son de esta cuenta: se quitan de la barra (0.13.0).
        NotificationManagerCompat.from(context).cancelAll()
        scope.launch {
            // Si falla la limpieza de Credential Manager, igual cerramos
            // la sesión de Firebase: lo importante es no dejar acceso abierto.
            try {
                googleSignIn.clearCredentialState()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Se ignora: la sesión de Firebase se cierra a continuación.
            }
            authViewModel.signOut()
        }
    }

    // Baja registrada: se olvida la aceptación local y se cierra la sesión.
    LaunchedEffect(extras.withdrawDone) {
        if (extras.withdrawDone && !signOutRequested) {
            ConsentPreference.clear(context)
            ProfileSetupPreference.clear(context)
            AccountPreferences.currentUid()?.let { QuestionnaireLocalStore.clear(context, it) }
            signOut()
        }
    }

    val evaluation = evaluationTexts(extras)

    ProfileScreen(
        summary = ProfileSummary(
            name = uiState.currentUser?.name,
            email = uiState.currentUser?.email,
            interventions = local.interventions,
            reminders = local.reminders,
            usagePermission = local.usagePermission,
            notificationPermission = local.notificationPermission,
            personalData = personalDataText(
                ProfileSetupPreference.get(context, uiState.currentUser?.uid.orEmpty()),
                extras.questionnaire
            ),
            petName = extras.petName,
            canNamePet = extras.canNamePet,
            initialDone = extras.questionnaire.initialCompleted,
            initialSubtitle = evaluation.initialSubtitle,
            finalState = evaluation.finalState,
            finalSubtitle = evaluation.finalSubtitle,
            consentSubtitle = consentSubtitle(context),
            soundLabel = NotificationHelper.currentSound(context).label
        ),
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onOpenInterventions = onOpenInterventions,
        onOpenReminders = onOpenReminders,
        onOpenSettings = onOpenSettings,
        onSignOutConfirmed = { signOut() },
        onDismissError = { authViewModel.clearError() },
        onEditPetName = profileViewModel::openPetNameDialog,
        onAnswerFinal = { startFinalQuestionnaire?.invoke() },
        onOpenConsent = onOpenConsent,
        onEditPersonalData = onEditPersonalData,
        onWithdrawConfirmed = profileViewModel::withdraw,
        isWithdrawing = extras.isWithdrawing || extras.withdrawDone
    )

    if (extras.showPetNameDialog) {
        PetNameDialog(
            currentName = extras.petName,
            unlockedNow = false,
            isSaving = extras.savingPetName,
            onDismiss = profileViewModel::dismissPetNameDialog,
            onSave = profileViewModel::savePetName
        )
    }
}

/* ---------- textos del NMP-Q (solo fechas y estado, nunca puntajes) ---------- */

private val SpanishLocale = Locale("es", "CO")

private data class EvaluationTexts(
    val initialSubtitle: String,
    val finalState: FinalEvaluationState,
    val finalSubtitle: String
)

private fun evaluationTexts(extras: ProfileExtrasState): EvaluationTexts {
    if (!extras.isLoaded) {
        return EvaluationTexts("Cargando…", FinalEvaluationState.LOADING, "Cargando…")
    }

    val status = extras.questionnaire
    val initialSubtitle = status.initialCompletedAt
        ?.let { "Respondida el ${formatDate(it)}" }
        ?: "Aún no registrada"

    val (finalState, finalSubtitle) = when {
        status.finalCompletedAt != null ->
            FinalEvaluationState.DONE to "Respondida el ${formatDate(status.finalCompletedAt!!)}"
        status.isFinalAvailable() ->
            FinalEvaluationState.AVAILABLE to "¡Ya puedes responderla! Toma unos 3 minutos."
        status.finalAvailableAt != null ->
            FinalEvaluationState.LOCKED to "Disponible desde el ${formatDate(status.finalAvailableAt!!)}"
        else ->
            FinalEvaluationState.LOCKED to
                    "Se habilita ${QuestionnaireStatus.FINAL_AFTER_DAYS} días después de la inicial"
    }

    return EvaluationTexts(initialSubtitle, finalState, finalSubtitle)
}

// "Ana · 21 años · Femenino · Diseño gráfico".
// Nombre, edad, sexo y programa salen de Mis datos (0.13.0); el sexo, del NMP-Q si no está ahí.
private fun personalDataText(setup: ProfileSetup?, status: QuestionnaireStatus): String? {
    val data = status.demographics
    if (setup == null && data == null) return null
    return listOfNotNull(
        setup?.preferredName,
        (setup?.age ?: data?.age)?.let { "$it años" },
        (setup?.sex ?: data?.sex)?.takeIf { it.isNotBlank() },
        (setup?.program ?: data?.program)?.takeIf { it.isNotBlank() }
            ?.replaceFirstChar { it.titlecase(SpanishLocale) }
    ).joinToString(" · ")
}

// 3 dic 2026
private fun formatDate(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("d MMM yyyy", SpanishLocale))
        .replace(".", "")

/**
 * Texto de la fila del consentimiento: "Aceptado el 3 dic 2026 · versión 1.0".
 *
 * @since 0.12.0
 */
internal fun consentSubtitle(context: Context): String {
    val version = ConsentPreference.acceptedVersion(context) ?: return "Versión vigente"
    val date = ConsentPreference.acceptedAt(context)?.let { "Aceptado el ${formatDate(it)} · " } ?: ""
    return "${date}versión $version"
}

/* ---------- lectura de configuración local ---------- */

private data class LocalSettings(
    val interventions: String,
    val reminders: String,
    val usagePermission: Boolean,
    val notificationPermission: Boolean
)

private fun readLocalSettings(context: Context): LocalSettings {
    val interventionPreference = InterventionPreference(context)
    val active = buildList {
        if (interventionPreference.isHealthyBreaksEnabled()) add("pausas")
        if (interventionPreference.isGuidedBreathingEnabled()) add("respiración")
        if (interventionPreference.isVisualRestEnabled()) add("descanso visual")
    }

    val reminderPreference = ReminderPreference(context)
    val reminders = if (reminderPreference.isReminderEnabled()) {
        val times = reminderPreference.getReminderTimes()
        (if (times.size == 1) "Recordatorio diario: " else "Recordatorios diarios: ") +
            times.joinToString(", ") { it.label }
    } else {
        "Recordatorio desactivado"
    }

    return LocalSettings(
        interventions = if (active.isEmpty()) {
            "Sin intervenciones"
        } else {
            "Activas: " + active.joinToString(", ")
        },
        reminders = reminders,
        usagePermission = UsagePermissionManager.hasUsageStatsPermission(context),
        notificationPermission = NotificationManagerCompat.from(context).areNotificationsEnabled()
    )
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}