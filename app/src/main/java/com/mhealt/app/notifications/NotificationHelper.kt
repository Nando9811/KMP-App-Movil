package com.mhealt.app.notifications

import com.mhealt.app.domain.model.mindfulness.MindfulnessTask
import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import com.mhealt.app.data.local.preferences.PetAppearanceStore
import com.mhealt.app.ui.components.petPortraitBitmap
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mhealt.app.MainActivity
import com.mhealt.app.R
import com.mhealt.app.data.local.study.StudyLog
import com.mhealt.app.data.local.study.StudyNotificationType
import com.mhealt.app.data.local.preferences.SoundPreference
import com.mhealt.app.domain.model.PetMood

/**
 * Centraliza las notificaciones de Equilibria.
 *
 * - Crea los canales (límite diario, recordatorios, descanso visual y mindfulness) con
 *   importancia alta, para que los avisos aparezcan flotando sobre la
 *   pantalla. Desde 0.13.0 los canales son silenciosos: el sonido elegido
 *   ([NotificationSound]) y la vibración los pone [AppFeedback], con el
 *   volumen, los toques y la fuerza que eligió el usuario.
 * - Cada aviso muestra al erizo con el ánimo que corresponde al mensaje y,
 *   al pulsarlo, abre la app.
 * - Revisa el permiso de notificaciones y usa un ID fijo por tipo de aviso
 *   para que uno nuevo reemplace al anterior del mismo tipo.
 *
 * Al crear los canales se borran los de versiones anteriores (que tenían
 * un canal por sonido).
 *
 * @since 0.3.0
 */
object NotificationHelper {

    // Canales silenciosos (0.13.0): el sonido y la vibración los pone AppFeedback.
    private const val GOAL_CHANNEL_BASE = "equilibria_v2_limite"
    private const val REMINDER_CHANNEL_BASE = "equilibria_v2_recordatorios"
    private const val VISUAL_REST_CHANNEL_BASE = "equilibria_v2_descanso_visual"
    private const val MINDFULNESS_CHANNEL_BASE = "equilibria_v2_mindfulness"

    private const val VISUAL_REST_NOTIFICATION_ID = 1005
    private const val MINDFULNESS_NOTIFICATION_ID = 1006

    /** ID del aviso "te quedan 30 minutos". */
    const val NOTIFICATION_ID_PREVENTIVE = 1001
    /** ID del aviso "llegaste a tu límite diario". */
    const val NOTIFICATION_ID_COMPLETED = 1002
    /** ID del aviso "tu límite está a una hora". */
    const val NOTIFICATION_ID_ONE_HOUR = 1003
    /** ID del recordatorio diario. */
    const val NOTIFICATION_ID_REMINDER = 1004

    /** Sonido elegido por el usuario. */
    fun currentSound(context: Context): NotificationSound =
        NotificationSound.fromKey(SoundPreference.getSoundKey(context))

    /**
     * Cambia el sonido de los avisos.
     *
     * @since 0.13.0
     */
    fun setSound(context: Context, sound: NotificationSound) {
        SoundPreference.setSoundKey(context, sound.key)
        // Analítica de uso: cambio de configuración con su hora (0.13.0).
        StudyLog.checkSettings(context)
    }

    /**
     * Crea los canales de notificación con el sonido elegido y borra
     * los que ya no se usan (otro sonido o versiones anteriores de la app).
     *
     * Se llama al abrir la app y antes de cada aviso.
     *
     * @param context contexto de la app.
     */
    fun createNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channels = listOf(
            Triple(GOAL_CHANNEL_BASE, "Límite diario", "Avisos al acercarte o llegar a tu límite diario de uso."),
            Triple(REMINDER_CHANNEL_BASE, "Recordatorios diarios", "Recordatorios para revisar tus tareas."),
            Triple(VISUAL_REST_CHANNEL_BASE, "Descanso visual", "Recordatorios para descansar la vista."),
            Triple(MINDFULNESS_CHANNEL_BASE, "Mindfulness", "Sugerencias de tareas de mindfulness con movimiento ligero.")
        ).map { (id, name, description) ->
            NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
                this.description = description
                // Sin sonido ni vibración del sistema: los pone la app con los ajustes del usuario.
                setSound(null, null)
                enableVibration(false)
            }
        }

        val keep = channels.map { it.id }.toSet()
        manager.notificationChannels
            .filter { it.id !in keep }
            .forEach { manager.deleteNotificationChannel(it.id) }
        channels.forEach(manager::createNotificationChannel)
    }

    /**
     * Indica si la app puede enviar notificaciones.
     *
     * En Android 12 o anterior siempre es `true`; desde Android 13 depende del permiso `POST_NOTIFICATIONS`.
     *
     * @param context contexto de la app.
     */
    fun hasNotificationPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Muestra un aviso del límite diario.
     *
     * @param context contexto de la app.
     * @param notificationId uno de los `NOTIFICATION_ID_*`; un aviso con el mismo ID reemplaza al anterior.
     * @param title título del aviso.
     * @param message texto del aviso.
     * @param mood ánimo con el que aparece el erizo en el aviso.
     */
    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        mood: PetMood = PetMood.NORMAL
    ) {
        show(context, notificationId, title, message, GOAL_CHANNEL_BASE, mood)
    }

    /**
     * Muestra el recordatorio diario en su canal, con el erizo feliz.
     *
     * @param context contexto de la app.
     * @param title título del aviso.
     * @param message texto del aviso.
     */
    fun showReminderNotification(context: Context, title: String, message: String) {
        show(context, NOTIFICATION_ID_REMINDER, title, message, REMINDER_CHANNEL_BASE, PetMood.FELIZ)
    }

    /**
     * Muestra el aviso de descanso visual en su canal, con la mascota preocupada por tus ojos (0.13.0).
     *
     * @param context contexto de la app.
     * @param title título del aviso.
     * @param message texto del aviso.
     */
    fun showVisualRestNotification(context: Context, title: String, message: String) {
        show(context, VISUAL_REST_NOTIFICATION_ID, title, message, VISUAL_REST_CHANNEL_BASE, PetMood.PREOCUPADO)
    }

    /**
     * Sugiere una tarea de mindfulness (0.16.0). Al tocar el aviso se abre el módulo de
     * mindfulness con el detalle de esa tarea, listo para iniciarla.
     *
     * @param context contexto de la app.
     * @param task tarea sugerida.
     */
    fun showMindfulnessNotification(context: Context, task: MindfulnessTask) {
        show(
            context,
            MINDFULNESS_NOTIFICATION_ID,
            "Momento mindfulness: ${task.title}",
            "${task.summary} Son ${task.durationMinutes} min. Toca para ver cómo hacerla.",
            MINDFULNESS_CHANNEL_BASE,
            PetMood.FELIZ,
            mindfulnessTaskId = task.id
        )
    }

    @SuppressLint("MissingPermission")
    private fun show(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        channelBase: String,
        mood: PetMood,
        mindfulnessTaskId: Int? = null
    ) {
        createNotificationChannel(context)

        if (!hasNotificationPermission(context)) return
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val sentAt = System.currentTimeMillis()
        val builder = NotificationCompat.Builder(context, channelBase)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.ic_launcher_background))
            .setLargeIcon(petBitmap(context, mood))
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openAppIntent(context, notificationId, studyTypeOf(notificationId), sentAt, mindfulnessTaskId))
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            // Sonido de la mascota (o el elegido) y vibración, con el volumen y la fuerza del usuario.
            val feedback = AppFeedback.alert(context)
            // Analítica de uso (0.13.0): aviso entregado y cómo sonó o vibró.
            studyTypeOf(notificationId)?.let { type ->
                StudyLog.notificationSent(
                    context, type, sentAt,
                    withSound = feedback.sound,
                    withVibration = feedback.vibration,
                    silencedByPhone = feedback.silencedByPhone
                )
            }
        } catch (exception: SecurityException) {
            // Evita que la aplicación falle si no hay permiso.
        }
    }

    /** Extra del intent con el tipo de aviso que se tocó (analítica de uso, 0.13.0). */
    const val EXTRA_STUDY_TYPE = "com.mhealt.app.STUDY_NOTIFICATION_TYPE"

    /** Extra del intent con la hora en que se envió el aviso que se tocó. */
    const val EXTRA_SENT_AT = "com.mhealt.app.STUDY_NOTIFICATION_SENT_AT"

    private fun studyTypeOf(notificationId: Int): StudyNotificationType? = when (notificationId) {
        NOTIFICATION_ID_ONE_HOUR -> StudyNotificationType.LIMIT_ONE_HOUR
        NOTIFICATION_ID_PREVENTIVE -> StudyNotificationType.LIMIT_THIRTY_MINUTES
        NOTIFICATION_ID_COMPLETED -> StudyNotificationType.LIMIT_REACHED
        NOTIFICATION_ID_REMINDER -> StudyNotificationType.REMINDER
        VISUAL_REST_NOTIFICATION_ID -> StudyNotificationType.VISUAL_REST
        MINDFULNESS_NOTIFICATION_ID -> StudyNotificationType.MINDFULNESS
        else -> null
    }

    /**
     * Si la actividad se abrió tocando un aviso, lo registra en la analítica de uso.
     *
     * @param context contexto de la app.
     * @param intent intent con el que se abrió la actividad.
     * @since 0.13.0
     */
    fun recordOpenedFrom(context: Context, intent: Intent?) {
        val type = StudyNotificationType.fromKey(intent?.getStringExtra(EXTRA_STUDY_TYPE)) ?: return
        val sentAt = intent?.getLongExtra(EXTRA_SENT_AT, 0L) ?: 0L
        if (sentAt > 0) StudyLog.notificationOpened(context, type, sentAt)
        // Se quita para no contarlo otra vez al girar la pantalla.
        intent?.removeExtra(EXTRA_STUDY_TYPE)
    }

    // Al pulsar el aviso se abre la app (o se trae al frente si ya estaba abierta).
    private fun openAppIntent(
        context: Context,
        requestCode: Int,
        studyType: StudyNotificationType?,
        sentAt: Long,
        mindfulnessTaskId: Int? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (studyType != null) {
                putExtra(EXTRA_STUDY_TYPE, studyType.key)
                putExtra(EXTRA_SENT_AT, sentAt)
            }
            if (mindfulnessTaskId != null) putExtra(MindfulnessLaunch.EXTRA_TASK_ID, mindfulnessTaskId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    // La mascota que el usuario tiene ahora (con accesorios y fondo) como imagen grande del aviso (0.13.0).
    // Se lee la copia guardada de la cuenta en el momento de avisar, no una copia en memoria.
    private fun petBitmap(context: Context, mood: PetMood): Bitmap? =
        petPortraitBitmap(context, mood, PetAppearanceStore.reload(context))
}
