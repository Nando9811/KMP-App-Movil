
package com.mhealt.app

import com.mhealt.app.notifications.MindfulnessLaunch
import com.mhealt.app.notifications.MindfulnessWorkScheduler
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.mhealt.app.notifications.DailyGoalWorkScheduler
import com.mhealt.app.notifications.FocusMode
import com.mhealt.app.notifications.NotificationHelper
import com.mhealt.app.sync.StudySyncScheduler
import com.mhealt.app.ui.navigation.RootNavigation
import com.mhealt.app.ui.splash.SplashIntro

/**
 * Punto de entrada de Equilibria. Inicializa el tema,
 * la navegación, el canal de notificaciones, solicita el permiso
 * correspondiente y programa la comprobación del objetivo diario.
 *
 * Al abrir la app muestra la pantalla de inicio del sistema y luego la intro
 * animada ([SplashIntro]) encima de la navegación, que ya se va cargando debajo.
 * La intro solo aparece una vez por apertura (no al girar el celular).
 *
 * @since 0.1.0
 */
class MainActivity : ComponentActivity() {

    // Con la app abierta, tocar un aviso llega aquí (launchMode singleTop o CLEAR_TOP).
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        NotificationHelper.recordOpenedFrom(this, intent)
        MindfulnessLaunch.handle(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Pantalla de inicio con el erizo. Se quita sin desvanecerse porque la intro
        // dibuja el mismo erizo en el mismo lugar; así no parpadea.
        installSplashScreen().setOnExitAnimationListener { splash -> splash.remove() }
        super.onCreate(savedInstanceState)

        // Crear el canal de notificaciones.
        NotificationHelper.createNotificationChannel(this)

        // Si la app se cerró a mitad de una tarea, "No molestar" vuelve a como estaba (0.13.0).
        if (savedInstanceState == null) FocusMode.stop(this)

        // Analítica de uso: ¿se abrió tocando un aviso? (0.13.0)
        if (savedInstanceState == null) NotificationHelper.recordOpenedFrom(this, intent)

        // ¿Se abrió tocando una sugerencia de mindfulness? Se abre esa tarea (0.16.0).
        if (savedInstanceState == null) MindfulnessLaunch.handle(intent)

        // Recordatorio de mindfulness: se vuelve a programar si está activado (0.16.0).
        MindfulnessWorkScheduler.sync(this)

        // Programar la comprobación periódica del objetivo diario.
        DailyGoalWorkScheduler.schedule(this)

        // Subir la analítica de uso al mediodía y a medianoche (0.13.0).
        StudySyncScheduler.schedule(this)

        setContent {
            MHealtTheme {
                var showIntro by rememberSaveable { mutableStateOf(true) }

                Box(modifier = Modifier.fillMaxSize()) {
                    RootNavigation()

                    AnimatedVisibility(
                        visible = showIntro,
                        exit = fadeOut(animationSpec = tween(durationMillis = 350))
                    ) {
                        SplashIntro(onFinished = { showIntro = false })
                    }
                }

                // El permiso de notificaciones se pide después de la intro.
                if (!showIntro) NotificationPermissionRequest()
            }
        }
    }
}

@Composable
private fun NotificationPermissionRequest() {

    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            // El permiso queda disponible cuando el usuario acepta.
        }
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val permission = Manifest.permission.POST_NOTIFICATIONS

            val alreadyGranted = ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED

            if (!alreadyGranted) {
                permissionLauncher.launch(permission)
            }
        }
    }
}

@Composable
private fun MHealtTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(),
        content = content
    )
}
