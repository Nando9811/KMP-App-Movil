
package com.mhealt.app.notifications

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.mhealt.app.monitoring.service.UsageStatsService
import com.mhealt.app.data.local.preferences.InterventionPreference
import com.mhealt.app.data.local.preferences.VisualRestPreference

/**
 * Revisión periódica del descanso visual (regla 20-20-20).
 * Avisa cuando se acumulan 20 minutos de uso desde el último descanso
 * completado, si la intervención está activa y hay permiso de notificaciones.
 *
 * @since 0.4.0
 */
class VisualRestWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    /**
     * Revisa el uso acumulado y avisa del descanso visual cada 20 minutos de uso.
     *
     * Si la intervención está desactivada, borra el seguimiento. Sin permiso de uso o de notificaciones, termina sin avisar.
     *
     * @return siempre éxito.
     */
    override fun doWork(): Result {
        // Sin sesión no hay configuración de nadie: no se avisa nada (0.13.0).
        if (com.mhealt.app.data.local.preferences.AccountPreferences.currentUid() == null) {
            return Result.success()
        }

        // Comprobar si el usuario tiene activado el descanso visual.
        val interventionPreference =
            InterventionPreference(applicationContext)

        if (!interventionPreference.isVisualRestEnabled()) {
            VisualRestPreference.reset(applicationContext)
            return Result.success()
        }

        // Consultar el uso acumulado del dispositivo.
        val usageData = UsageStatsService()
            .getDailyUsage(applicationContext)
            ?: return Result.success()

        val currentUsageMillis = usageData.totalUsageMillis

        // Inicializar o reiniciar el seguimiento diario.
        VisualRestPreference.initialize(
            applicationContext,
            currentUsageMillis
        )

        // Comprobar si corresponde enviar una notificación.
        if (!VisualRestPreference.shouldNotify(
                applicationContext,
                currentUsageMillis
            )
        ) {
            return Result.success()
        }

        // Verificar los permisos de notificación.
        if (!NotificationHelper.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        if (!NotificationManagerCompat.from(applicationContext)
                .areNotificationsEnabled()
        ) {
            return Result.success()
        }

        // Enviar el recordatorio de descanso visual.
        NotificationHelper.showVisualRestNotification(
            applicationContext,
            "¡Hora de descansar la vista!",
            "Has acumulado 20 minutos de uso. Mira un objeto a unos 6 metros durante 20 segundos."
        )

        // Registrar el uso acumulado en el momento del aviso.
        VisualRestPreference.markNotificationSent(
            applicationContext,
            currentUsageMillis
        )

        return Result.success()
    }
}
