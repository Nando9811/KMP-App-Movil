package com.mhealt.app.ui.settings

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.runtime.DisposableEffect
import com.mhealt.app.data.local.preferences.RelaxSound
import com.mhealt.app.data.local.preferences.RelaxSoundPreference
import com.mhealt.app.data.local.preferences.RelaxSoundSettings
import com.mhealt.app.ui.components.RelaxSoundPlayer
import android.content.Context
import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.mhealt.app.data.local.preferences.FeedbackPreference
import com.mhealt.app.data.local.preferences.FeedbackSettings
import com.mhealt.app.data.local.preferences.PetAnimationPreference
import com.mhealt.app.data.local.preferences.PetAppearanceStore
import com.mhealt.app.data.local.preferences.VibrationStrength
import com.mhealt.app.monitoring.usage.UsagePermissionManager
import com.mhealt.app.notifications.AppFeedback
import com.mhealt.app.notifications.FocusMode
import com.mhealt.app.notifications.NotificationHelper
import com.mhealt.app.notifications.NotificationSound

private val Teal = Color(0xFF2E9E7B)
private val TealLight = Color(0xFFE4F4EE)
private val Ink = Color(0xFF16303A)
private val Muted = Color(0xFF6B7680)
private val Coral = Color(0xFFC4452D)
private val CoralLight = Color(0xFFFBEAE6)

/**
 * Configuración de la app (Perfil → Configuración), 0.13.0.
 *
 * - **Sonido:** sonido de los avisos (por defecto, el de la mascota elegida) y su volumen.
 * - **Avisos del límite diario:** apagarlos todos o elegir cuáles (falta 1 hora, faltan 30
 *   minutos, llegaste al límite).
 * - **Animación de la mascota:** animada o quieta.
 * - **Vibración:** cuántos toques (0 a 3) y su fuerza (suave, media o fuerte).
 * - **Tareas del día:** dejar pasar solo llamadas y fijar la pantalla mientras se hace una tarea.
 * - **Permisos:** estado de cada permiso y acceso a los ajustes de Android para darlo o quitarlo.
 *
 * Todo se guarda por cuenta y se aplica al momento.
 *
 * @param onBack vuelve a Perfil.
 * @since 0.13.0
 */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by FeedbackPreference.settings(context).collectAsState()
    val petAnimated by PetAnimationPreference.animated(context).collectAsState()
    var sound by remember { mutableStateOf(NotificationHelper.currentSound(context)) }
    var volume by remember { mutableFloatStateOf(settings.soundVolume.toFloat()) }
    val petLabel = remember { PetAppearanceStore.reload(context).pet.label }
    val relax by RelaxSoundPreference.settings(context).collectAsState()
    var relaxVolume by remember { mutableFloatStateOf(relax.volume.toFloat()) }
    // La vista previa se corta al salir de Ajustes.
    DisposableEffect(Unit) { onDispose { RelaxSoundPlayer.stopPreview() } }
    fun saveRelax(update: (RelaxSoundSettings) -> RelaxSoundSettings) =
        RelaxSoundPreference.save(context, update(RelaxSoundPreference.current(context)))

    // Los permisos pueden cambiar en los ajustes de Android: se revisan al volver.
    var permissionsVersion by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { permissionsVersion++ }
    val usageGranted = remember(permissionsVersion) { UsagePermissionManager.hasUsageStatsPermission(context) }
    val notificationsGranted = remember(permissionsVersion) { NotificationHelper.hasNotificationPermission(context) }
    val focusGranted = remember(permissionsVersion) { FocusMode.hasAccess(context) }

    fun save(update: (FeedbackSettings) -> FeedbackSettings) =
        FeedbackPreference.save(context, update(FeedbackPreference.current(context)))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text("Configuración", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        }

        // SONIDO
        SectionTitle("Sonido de los avisos")
        NotificationSound.entries.forEach { option ->
            val label = if (option == NotificationSound.MASCOTA) "${option.label} ($petLabel)" else option.label
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        sound = option
                        NotificationHelper.setSound(context, option)
                        NotificationSound.preview(context, option)
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = sound == option, onClick = null, modifier = Modifier.padding(horizontal = 8.dp))
                Text(label, fontSize = 15.sp, color = Ink, modifier = Modifier.weight(1f))
                if (option != NotificationSound.SILENCIO) {
                    IconButton(onClick = { NotificationSound.preview(context, option) }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Escuchar $label", tint = Teal)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.AutoMirrored.Outlined.VolumeUp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Volumen: ${volume.toInt()} %", fontSize = 15.sp, color = Ink)
                Slider(
                    value = volume,
                    onValueChange = { volume = it },
                    onValueChangeFinished = {
                        save { it.copy(soundVolume = volume.toInt()) }
                        NotificationSound.preview(context, sound)
                    },
                    valueRange = 0f..100f,
                    enabled = sound != NotificationSound.SILENCIO
                )
            }
        }
        Hint("Se suma al volumen de notificaciones del celular. En modo silencio no suena.")

        // SONIDOS DE RELAJACIÓN (0.14.0)
        SectionTitle("Sonidos de relajación")
        RelaxSoundBlock(
            icon = Icons.Outlined.SelfImprovement,
            title = "Respiración guiada",
            on = relax.breathingOn,
            selected = relax.breathingSound,
            onToggle = { on -> saveRelax { it.copy(breathingOn = on) } },
            onSelect = { sound ->
                saveRelax { it.copy(breathingSound = sound) }
                RelaxSoundPlayer.preview(context, sound, relax.volume)
            }
        )
        RelaxSoundBlock(
            icon = Icons.Outlined.Visibility,
            title = "Descanso visual 20-20-20",
            on = relax.visualRestOn,
            selected = relax.visualRestSound,
            onToggle = { on -> saveRelax { it.copy(visualRestOn = on) } },
            onSelect = { sound ->
                saveRelax { it.copy(visualRestSound = sound) }
                RelaxSoundPlayer.preview(context, sound, relax.volume)
            }
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Outlined.MusicNote)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Volumen: ${relaxVolume.toInt()} %", fontSize = 15.sp, color = Ink)
                Slider(
                    value = relaxVolume,
                    onValueChange = { relaxVolume = it },
                    onValueChangeFinished = {
                        saveRelax { it.copy(volume = relaxVolume.toInt()) }
                        val sample = if (relax.breathingOn || !relax.visualRestOn) relax.breathingSound else relax.visualRestSound
                        RelaxSoundPlayer.preview(context, sample, relaxVolume.toInt())
                    },
                    valueRange = 0f..100f,
                    enabled = relax.breathingOn || relax.visualRestOn
                )
            }
        }
        Hint("Suena de fondo mientras haces la actividad y puedes silenciarlo en ese momento con el botón del parlante. Usa el volumen multimedia del celular. Toca un sonido para escucharlo.")

        // AVISOS DEL LÍMITE
        SectionTitle("Avisos del límite diario")
        SwitchRow(
            icon = Icons.Outlined.NotificationsActive,
            title = "Avisos del límite",
            subtitle = if (settings.limitAlerts) "Te avisamos al acercarte y al llegar a tu límite"
            else "Apagados: no recibirás avisos del límite",
            checked = settings.limitAlerts,
            onChange = { on -> save { it.copy(limitAlerts = on) } }
        )
        if (settings.limitAlerts) {
            SwitchRow(
                icon = Icons.Outlined.HourglassTop,
                title = "Falta 1 hora",
                subtitle = "Aviso cuando te queda una hora de uso",
                checked = settings.limitAlertOneHour,
                onChange = { on -> save { it.copy(limitAlertOneHour = on) } }
            )
            SwitchRow(
                icon = Icons.Outlined.HourglassBottom,
                title = "Faltan 30 minutos",
                subtitle = "Aviso cuando te quedan 30 minutos",
                checked = settings.limitAlertThirtyMinutes,
                onChange = { on -> save { it.copy(limitAlertThirtyMinutes = on) } }
            )
            SwitchRow(
                icon = Icons.Outlined.Block,
                title = "Llegaste al límite",
                subtitle = "Aviso cuando alcanzas tu límite del día",
                checked = settings.limitAlertReached,
                onChange = { on -> save { it.copy(limitAlertReached = on) } }
            )
        }
        Hint("El límite se cambia en Objetivos. Los recordatorios y el descanso visual tienen sus propios ajustes.")

        // ANIMACIÓN
        SectionTitle("Mascota")
        SwitchRow(
            icon = Icons.Outlined.Animation,
            title = "Animación de la mascota",
            subtitle = if (petAnimated) "Animada: entra caminando o saltando" else "Quieta: siempre en su pose",
            checked = petAnimated,
            onChange = { PetAnimationPreference.setAnimated(context, it) }
        )

        // VIBRACIÓN
        SectionTitle("Vibración")
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Outlined.Vibration)
            Spacer(Modifier.width(12.dp))
            Text("Toques por aviso", fontSize = 15.sp, color = Ink)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 46.dp)) {
            (0..FeedbackSettings.MAX_PULSES).forEach { pulses ->
                FilterChip(
                    selected = settings.vibrationPulses == pulses,
                    onClick = {
                        save { it.copy(vibrationPulses = pulses) }
                        AppFeedback.vibrate(context, pulses, settings.vibrationStrength)
                    },
                    label = { Text(if (pulses == 0) "Sin vibrar" else "$pulses") }
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Fuerza", fontSize = 15.sp, color = Ink, modifier = Modifier.padding(start = 46.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 46.dp)) {
            VibrationStrength.entries.forEach { strength ->
                FilterChip(
                    selected = settings.vibrationStrength == strength,
                    enabled = settings.vibrationPulses > 0,
                    onClick = {
                        save { it.copy(vibrationStrength = strength) }
                        AppFeedback.vibrate(context, settings.vibrationPulses, strength)
                    },
                    label = { Text(strength.label) }
                )
            }
        }
        OutlinedButton(
            onClick = { AppFeedback.vibrate(context, settings.vibrationPulses, settings.vibrationStrength) },
            enabled = settings.vibrationPulses > 0,
            modifier = Modifier.padding(start = 46.dp)
        ) { Text("Probar vibración") }
        Hint("Algunos celulares no permiten cambiar la fuerza; en ellos cambia la duración de cada toque.")

        // TAREAS
        SectionTitle("Durante las tareas del día")
        SwitchRow(
            icon = Icons.Outlined.DoNotDisturbOn,
            title = "Solo llamadas",
            subtitle = if (focusGranted) "Silencia las notificaciones y deja pasar las llamadas mientras haces una tarea"
            else "Necesita el acceso a \"No molestar\": toca para darlo",
            checked = settings.focusSilence && focusGranted,
            onChange = { on ->
                if (on && !focusGranted) FocusMode.openAccessSettings(context)
                save { it.copy(focusSilence = on) }
            }
        )
        SwitchRow(
            icon = Icons.Outlined.PushPin,
            title = "Fijar la pantalla",
            subtitle = "No deja salir de la tarea hasta terminarla o cancelarla. Android te pedirá confirmarlo",
            checked = settings.focusPin,
            onChange = { on -> save { it.copy(focusPin = on) } }
        )

        // PERMISOS
        SectionTitle("Permisos")
        PermissionRow(
            icon = Icons.Outlined.QueryStats,
            title = "Acceso a datos de uso",
            subtitle = "Necesario para medir tu tiempo de pantalla y avisarte del límite",
            granted = usageGranted,
            onClick = { UsagePermissionManager.openUsageAccessSettings(context) }
        )
        PermissionRow(
            icon = Icons.Outlined.Notifications,
            title = "Notificaciones",
            subtitle = "Para los avisos del límite, los recordatorios y el descanso visual",
            granted = notificationsGranted,
            onClick = { openAppNotificationSettings(context) }
        )
        PermissionRow(
            icon = Icons.Outlined.DoNotDisturbOn,
            title = "Acceso a \"No molestar\"",
            subtitle = "Opcional: para dejar pasar solo llamadas durante las tareas",
            granted = focusGranted,
            onClick = { FocusMode.openAccessSettings(context) }
        )
        Hint("Toca un permiso para darlo o quitarlo en los ajustes de Android. Sin los dos primeros, la app no puede funcionar bien.")
        Spacer(Modifier.height(24.dp))
    }
}

private fun openAppNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

// Sonido de relajación de una actividad: activado o no y cuál de los cinco (0.14.0).
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelaxSoundBlock(
    icon: ImageVector,
    title: String,
    on: Boolean,
    selected: RelaxSound,
    onToggle: (Boolean) -> Unit,
    onSelect: (RelaxSound) -> Unit
) {
    SwitchRow(
        icon = icon,
        title = title,
        subtitle = if (on) "Empieza con sonido: ${selected.label.lowercase()}" else "Empieza sin sonido",
        checked = on,
        onChange = onToggle
    )
    if (on) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 46.dp)
        ) {
            RelaxSound.entries.forEach { sound ->
                FilterChip(
                    selected = selected == sound,
                    onClick = { onSelect(sound) },
                    label = { Text(sound.label) }
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        modifier = Modifier.padding(top = 22.dp, bottom = 6.dp),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = Muted,
        letterSpacing = 0.4.sp
    )
}

@Composable
private fun Hint(text: String) {
    Text(text, fontSize = 12.sp, color = Muted, lineHeight = 16.sp, modifier = Modifier.padding(start = 46.dp, top = 4.dp))
}

@Composable
private fun IconBadge(icon: ImageVector, background: Color = TealLight, tint: Color = Teal) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = Ink)
            Text(subtitle, fontSize = 12.sp, color = Muted, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun PermissionRow(icon: ImageVector, title: String, subtitle: String, granted: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, if (granted) TealLight else CoralLight, if (granted) Teal else Coral)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = Ink)
            Text(subtitle, fontSize = 12.sp, color = Muted, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (granted) "Concedido" else "Dar permiso",
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(if (granted) TealLight else CoralLight)
                .padding(horizontal = 9.dp, vertical = 3.dp),
            color = if (granted) Teal else Coral,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

