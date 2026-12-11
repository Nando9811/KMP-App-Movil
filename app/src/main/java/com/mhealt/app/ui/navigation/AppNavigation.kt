package com.mhealt.app.ui.navigation

import androidx.compose.runtime.collectAsState
import com.mhealt.app.ui.goals.mindfulness.MindfulnessScreen
import com.mhealt.app.notifications.MindfulnessLaunch
import com.mhealt.app.ui.setup.ProfileSetupRoute
import com.mhealt.app.ui.setup.ProfileSetupViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mhealt.app.ui.home.HomeScreen
import com.mhealt.app.ui.monitoring.MonitoringPagerScreen
import com.mhealt.app.ui.goals.GoalsScreen
import com.mhealt.app.ui.goals.reminders.RemindersScreen
import com.mhealt.app.ui.settings.SettingsScreen
import com.mhealt.app.ui.shop.ShopScreen
import com.mhealt.app.ui.interventions.InterventionsScreen
import androidx.compose.ui.platform.LocalContext
import com.mhealt.app.ui.consent.ConsentDocumentScreen
import com.mhealt.app.ui.profile.ProfileRoute
import com.mhealt.app.ui.profile.consentSubtitle
import com.mhealt.app.ui.progress.ProgressScreen

private const val REMINDERS_ROUTE = "reminders"
private const val SETTINGS_ROUTE = "settings"

private const val INTERVENTIONS_ROUTE = "interventions"

// Mindfulness en movimiento, dentro de Objetivos (0.16.0).
private const val MINDFULNESS_ROUTE = "mindfulness"

private const val CONSENT_DOCUMENT_ROUTE = "consent_document"
private const val PROFILE_SETUP_ROUTE = "profile_setup"

// Tienda de la mascota (0.13.0).
private const val SHOP_ROUTE = "shop"

private sealed class AppDestination(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    data object Home : AppDestination("home", "Inicio", Icons.Default.Home)
    data object Monitoring : AppDestination("monitoring", "Monitoreo", Icons.Default.ShowChart)
    data object Goals : AppDestination("goals", "Objetivos", Icons.Default.Flag)
    data object Progress : AppDestination("progress", "Progreso", Icons.Default.EmojiEvents)
    data object Profile : AppDestination("profile", "Perfil", Icons.Default.Person)
}

/**
 * Centraliza las rutas y la navegación principal de MHealt,
 * incluyendo el acceso y regreso de recordatorios e intervenciones saludables
 * y la pantalla de Perfil con el cierre de sesión.
 *
 * @since 0.2.0
 */
@Composable
fun AppNavigation(onSignedOut: () -> Unit) {

    val navController = rememberNavController()

    val destinations = listOf(
        AppDestination.Home,
        AppDestination.Monitoring,
        AppDestination.Goals,
        AppDestination.Progress,
        AppDestination.Profile
    )

    val backStackEntry = navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry.value?.destination

    // Al tocar una sugerencia de mindfulness se abre el módulo con esa tarea (0.16.0).
    val pendingMindfulness by MindfulnessLaunch.pendingTaskId.collectAsState()
    LaunchedEffect(pendingMindfulness) {
        if (pendingMindfulness != null &&
            navController.currentDestination?.route != MINDFULNESS_ROUTE
        ) {
            navController.navigate(MINDFULNESS_ROUTE) { launchSingleTop = true }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                destinations.forEach { destination ->

                    val isSelected =
                        currentDestination?.hierarchy?.any {
                            it.route == destination.route
                        } == true ||
                                (destination == AppDestination.Goals &&
                                        currentDestination?.route == REMINDERS_ROUTE) ||
                                (destination == AppDestination.Goals &&
                                        currentDestination?.route == INTERVENTIONS_ROUTE) ||
                                (destination == AppDestination.Goals &&
                                        currentDestination?.route == MINDFULNESS_ROUTE) ||
                                (destination == AppDestination.Profile &&
                                        currentDestination?.route == CONSENT_DOCUMENT_ROUTE) ||
                                (destination == AppDestination.Profile &&
                                        currentDestination?.route == PROFILE_SETUP_ROUTE) ||
                                (destination == AppDestination.Profile &&
                                        currentDestination?.route == SETTINGS_ROUTE) ||
                                (destination == AppDestination.Progress &&
                                        currentDestination?.route == SHOP_ROUTE)

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            // Cada pestaña abre siempre su pantalla principal, no la última que
                            // se vio dentro de ella (0.14.0): no se guarda ni se restaura su estado.
                            val backToRoot = navController.popBackStack(destination.route, inclusive = false)
                            if (!backToRoot) {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id)
                                    launchSingleTop = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label
                            )
                        },
                        label = {
                            Text(destination.label)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = AppDestination.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {

            composable(AppDestination.Home.route) {
                HomeScreen()
            }

            composable(AppDestination.Monitoring.route) {
                MonitoringPagerScreen()
            }

            composable(AppDestination.Goals.route) {
                GoalsScreen(
                    onOpenReminders = { navController.navigate(REMINDERS_ROUTE) },
                    onOpenInterventions = { navController.navigate(INTERVENTIONS_ROUTE) },
                    onOpenMindfulness = { navController.navigate(MINDFULNESS_ROUTE) }
                )
            }

            composable(MINDFULNESS_ROUTE) {
                MindfulnessScreen(onBack = { navController.navigateUp() })
            }

            // Recordatorios e Intervenciones se guardan solos (0.14.0).
            composable(REMINDERS_ROUTE) {
                RemindersScreen(onBack = { navController.navigateUp() })
            }

            composable(INTERVENTIONS_ROUTE) {
                InterventionsScreen(onBack = { navController.navigateUp() })
            }

            composable(AppDestination.Progress.route) {
                ProgressScreen(onOpenShop = { navController.navigate(SHOP_ROUTE) })
            }

            composable(SHOP_ROUTE) {
                ShopScreen(onBack = { navController.navigateUp() })
            }

            composable(AppDestination.Profile.route) {
                ProfileRoute(
                    onSignedOut = onSignedOut,
                    onOpenInterventions = {
                        navController.navigate(INTERVENTIONS_ROUTE)
                    },
                    onOpenReminders = {
                        navController.navigate(REMINDERS_ROUTE)
                    },
                    onOpenConsent = {
                        navController.navigate(CONSENT_DOCUMENT_ROUTE)
                    },
                    onEditPersonalData = {
                        navController.navigate(PROFILE_SETUP_ROUTE)
                    },
                    onOpenSettings = {
                        navController.navigate(SETTINGS_ROUTE)
                    }
                )
            }

            // Sonido, animación, vibración, tareas y permisos (0.13.0).
            composable(SETTINGS_ROUTE) {
                SettingsScreen(onBack = { navController.navigateUp() })
            }

            // Cambiar nombre, edad, programa y sonido desde Perfil (0.13.0).
            composable(PROFILE_SETUP_ROUTE) {
                val setupViewModel: ProfileSetupViewModel = viewModel()
                val setupState by setupViewModel.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(Unit) { setupViewModel.loadForEditing() }
                LaunchedEffect(setupState.saved) {
                    if (setupState.saved) navController.navigateUp()
                }
                ProfileSetupRoute(setupViewModel, onBack = { navController.navigateUp() })
            }

            composable(CONSENT_DOCUMENT_ROUTE) {
                val context = LocalContext.current
                ConsentDocumentScreen(
                    onBack = { navController.navigateUp() },
                    acceptedSubtitle = consentSubtitle(context)
                )
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(section: String) {
    Text(
        text = "Sección $section en construcción"
    )
}
