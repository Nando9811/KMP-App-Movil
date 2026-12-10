package com.mhealt.app.ui.navigation

import com.mhealt.app.ui.setup.ProfileSetupGate
import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mhealt.app.data.local.preferences.ConsentPreference
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.domain.model.consent.ConsentDocument
import com.mhealt.app.sync.StudySyncScheduler
import com.mhealt.app.notifications.NotificationHelper
import com.mhealt.app.notifications.DailyReminderScheduler
import com.mhealt.app.ui.auth.AuthRoute
import com.mhealt.app.ui.consent.ConsentDocumentScreen
import com.mhealt.app.ui.consent.ConsentScreen
import com.mhealt.app.ui.consent.ConsentSync
import com.mhealt.app.ui.questionnaire.QuestionnaireGate
import kotlinx.coroutines.launch

private const val CONSENT_ROUTE = "consent"
private const val CONSENT_DOCUMENT_ROUTE = "consent_document"
private const val AUTH_ROUTE = "auth"
private const val MAIN_ROUTE = "main"

/**
 * Navegación raíz de Equilibria.
 *
 * 1. Sin el consentimiento vigente aceptado, muestra el consentimiento
 *    (también a quien ya tenía la sesión abierta).
 * 2. Sin sesión, muestra la bienvenida.
 * 3. Con sesión, muestra la app principal con su barra inferior (AppNavigation).
 *    Antes, ProfileSetupGate pide los datos iniciales (nombre, edad, qué
 *    estudia, límite y sonido) si faltan, y QuestionnaireGate pide el NMP-Q
 *    inicial si falta y avisa del final cuando se habilita. Al entrar
 *    se sube la aceptación a la base de datos local.
 *
 * Al cerrar sesión o darse de baja, regresa al inicio del flujo y borra la app del historial.
 *
 * @since 0.6.0
 */
@Composable
fun RootNavigation() {

    val rootNavController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Se decide una sola vez al abrir: luego la navegación lleva el flujo.
    val startDestination = remember {
        if (ConsentPreference.hasAccepted(context, ConsentDocument.VERSION)) AUTH_ROUTE
        else CONSENT_ROUTE
    }

    NavHost(
        navController = rootNavController,
        startDestination = startDestination
    ) {

        composable(CONSENT_ROUTE) {
            ConsentScreen(
                onAccept = {
                    ConsentPreference.accept(context, ConsentDocument.VERSION)
                    rootNavController.navigate(AUTH_ROUTE) {
                        // Atrás no debe volver al consentimiento ya aceptado.
                        popUpTo(CONSENT_ROUTE) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onDecline = {
                    // Sin autorización no se recoge nada: si había una sesión
                    // abierta se cierra, y así los trabajos en segundo plano
                    // dejan de subir datos.
                    scope.launch {
                        AuthRepositoryImpl().signOut()
                        (context as? Activity)?.finish()
                    }
                },
                onOpenDocument = {
                    rootNavController.navigate(CONSENT_DOCUMENT_ROUTE)
                }
            )
        }

        composable(CONSENT_DOCUMENT_ROUTE) {
            ConsentDocumentScreen(onBack = { rootNavController.navigateUp() })
        }

        composable(AUTH_ROUTE) {
            AuthRoute(
                onAuthenticated = {
                    // Analítica de uso: se suben al mediodía y a medianoche (0.13.0).
                    StudySyncScheduler.schedule(context)
                    // Cada cuenta tiene su configuración: sus recordatorios (o ninguno) (0.13.0).
                    DailyReminderScheduler.schedule(context)
                    NotificationHelper.createNotificationChannel(context)

                    rootNavController.navigate(MAIN_ROUTE) {
                        // Quita la bienvenida del historial: el botón Atrás
                        // no debe regresar a la pantalla de acceso.
                        popUpTo(AUTH_ROUTE) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(MAIN_ROUTE) {
            // Sube la aceptación del consentimiento si todavía no está en la base de datos local.
            LaunchedEffect(Unit) { ConsentSync.syncIfNeeded(context) }

            // Primero los datos iniciales (una sola vez) y luego el NMP-Q inicial.
            ProfileSetupGate {
                QuestionnaireGate {
                    AppNavigation(
                        onSignedOut = { restartFlow(rootNavController, context) }
                    )
                }
            }
        }
    }
}

// Tras cerrar sesión o darse de baja: vuelve al consentimiento si se borró
// (baja) o a la bienvenida, y quita la app del historial para que el
// botón Atrás no abra pantallas privadas.
private fun restartFlow(navController: NavHostController, context: Context) {
    val destination =
        if (ConsentPreference.hasAccepted(context, ConsentDocument.VERSION)) AUTH_ROUTE
        else CONSENT_ROUTE
    navController.navigate(destination) {
        popUpTo(MAIN_ROUTE) { inclusive = true }
        launchSingleTop = true
    }
}
