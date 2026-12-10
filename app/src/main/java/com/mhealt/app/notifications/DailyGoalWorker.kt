
package com.mhealt.app.notifications

import android.content.Context
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.mhealt.app.monitoring.service.UsageStatsService
import com.mhealt.app.data.local.preferences.GoalPreference
import com.mhealt.app.domain.model.PetMood
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Comprueba el tiempo de pantalla activa y genera
 * notificaciones preventivas o de objetivo alcanzado,
 * evitando enviar varios avisos simultáneamente.
 *
 * @since 0.3.0
 */
class DailyGoalWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    /** Claves y constantes de [DailyGoalWorker]. */
    companion object {
        private const val TAG = "MHEALT_WORKER"
        private const val MILLIS_PER_MINUTE = 60_000L

        private const val KEY_ONE_HOUR_DATE =
            "one_hour_notification_date"

        private const val KEY_THIRTY_MINUTES_DATE =
            "thirty_minutes_notification_date"

        private const val KEY_COMPLETED_DATE =
            "completed_notification_date"

        private const val PREFERENCES_NAME =
            "mhealt_goal_notification_preferences"
    }

    /**
     * Compara el uso de hoy con el límite diario y envía como máximo un aviso.
     *
     * Prioridad: límite alcanzado, luego faltan 30 minutos y luego falta 1 hora. Cada aviso se envía una sola vez al día y solo si el usuario lo tiene activado (0.13.0). Si no hay permiso de notificaciones o no hay registros de uso, termina sin avisar.
     *
     * @return siempre éxito; la próxima comprobación la hace el trabajo periódico.
     */
    override fun doWork(): Result {
        // Sin sesión no hay configuración de nadie: no se avisa nada (0.13.0).
        if (com.mhealt.app.data.local.preferences.AccountPreferences.currentUid() == null) {
            return Result.success()
        }
        Log.d(TAG, "Iniciando comprobación del objetivo diario")

        val context = applicationContext

        // Comprobar permiso y disponibilidad de notificaciones.
        if (!NotificationHelper.hasNotificationPermission(context)) {
            Log.d(TAG, "No hay permiso para enviar notificaciones")
            return Result.success()
        }

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            Log.d(TAG, "Las notificaciones están desactivadas")
            return Result.success()
        }

        // Avisos del límite elegidos en Perfil → Ajustes de la app (0.13.0).
        val alerts = com.mhealt.app.data.local.preferences.FeedbackPreference.current(context)
        if (!alerts.limitAlerts) {
            Log.d(TAG, "Avisos del límite desactivados por el usuario")
            return Result.success()
        }

        // Obtener el tiempo de pantalla activa del día.
        val usageData = UsageStatsService().getDailyUsage(context)

        if (usageData == null || !usageData.hasRecords) {
            Log.d(TAG, "No existen registros de uso disponibles")
            return Result.success()
        }

        val currentUsage = usageData.totalUsageMillis

        // Recuperar el objetivo diario configurado.
        val goalMinutes = GoalPreference(context).getDailyGoalMinutes()
        val goalMillis = goalMinutes * MILLIS_PER_MINUTE

        // Calcular los umbrales de notificación.
        val oneHourThreshold = goalMillis - (60 * MILLIS_PER_MINUTE)
        val thirtyMinutesThreshold = goalMillis - (30 * MILLIS_PER_MINUTE)

        Log.d(TAG, "Uso actual: ${currentUsage / MILLIS_PER_MINUTE} minutos")
        Log.d(TAG, "Objetivo: $goalMinutes minutos")

        // Consultar los registros de notificaciones del día, de esta cuenta (0.13.0).
        val preferences = com.mhealt.app.data.local.preferences.AccountPreferences.get(
            context,
            PREFERENCES_NAME
        )

        val today = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())

        val oneHourAlreadySent =
            preferences.getString(KEY_ONE_HOUR_DATE, "") == today

        val thirtyMinutesAlreadySent =
            preferences.getString(KEY_THIRTY_MINUTES_DATE, "") == today

        val completedAlreadySent =
            preferences.getString(KEY_COMPLETED_DATE, "") == today

        // Prioridad 1: si se alcanzó el objetivo, enviar únicamente este aviso.
        if (currentUsage >= goalMillis) {

            if (!completedAlreadySent && alerts.limitAlertReached) {
                Log.d(TAG, "Enviando notificación: objetivo alcanzado")

                NotificationHelper.showNotification(
                    context,
                    NotificationHelper.NOTIFICATION_ID_COMPLETED,
                    "¡Llegaste a tu límite diario!",
                    "Ya usaste el celular el tiempo que te propusiste para hoy. ¿Hacemos una pausa juntos?",
                    PetMood.TRISTE
                )

                preferences.edit()
                    .putString(KEY_COMPLETED_DATE, today)
                    .apply()
            }

            Log.d(TAG, "Objetivo alcanzado. No se envían avisos preventivos.")
            return Result.success()
        }

        // Prioridad 2: aviso cuando faltan aproximadamente 30 minutos.
        if (
            thirtyMinutesThreshold > 0 &&
            currentUsage >= thirtyMinutesThreshold
        ) {

            if (!thirtyMinutesAlreadySent && alerts.limitAlertThirtyMinutes) {
                Log.d(TAG, "Enviando notificación: faltan 30 minutos")

                NotificationHelper.showNotification(
                    context,
                    NotificationHelper.NOTIFICATION_ID_PREVENTIVE,
                    "Te quedan 30 minutos",
                    "Estás cerca de alcanzar tu límite diario. Te quedan aproximadamente 30 minutos.",
                    PetMood.PREOCUPADO
                )

                preferences.edit()
                    .putString(KEY_THIRTY_MINUTES_DATE, today)
                    .apply()
            }

            Log.d(TAG, "Comprobación finalizada en el umbral de 30 minutos.")
            return Result.success()
        }

        // Prioridad 3: aviso cuando falta aproximadamente una hora.
        if (
            oneHourThreshold > 0 &&
            currentUsage >= oneHourThreshold
        ) {

            if (!oneHourAlreadySent && alerts.limitAlertOneHour) {
                Log.d(TAG, "Enviando notificación: falta una hora")

                NotificationHelper.showNotification(
                    context,
                    NotificationHelper.NOTIFICATION_ID_ONE_HOUR,
                    "Tu límite está a una hora",
                    "Has utilizado el celular durante ${currentUsage / MILLIS_PER_MINUTE} minutos. Te falta aproximadamente una hora para alcanzar tu límite diario.",
                    PetMood.NORMAL
                )

                preferences.edit()
                    .putString(KEY_ONE_HOUR_DATE, today)
                    .apply()
            }

            Log.d(TAG, "Comprobación finalizada en el umbral de una hora.")
            return Result.success()
        }

        Log.d(TAG, "Todavía no se alcanza ningún umbral de notificación.")
        return Result.success()
    }
}
