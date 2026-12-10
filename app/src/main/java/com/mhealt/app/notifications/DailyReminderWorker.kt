
package com.mhealt.app.notifications

import android.content.Context
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.mhealt.app.data.local.preferences.ReminderPreference

/**
 * Ejecuta el recordatorio diario configurado por el usuario,
 * muestra la notificación y programa automáticamente el siguiente aviso.
 *
 * @since 0.4.0
 */
class DailyReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    /** Constantes de [DailyReminderWorker]. */
    companion object {
        private const val TAG = "MHEALT_REMINDER"
    }

    /**
     * Muestra el recordatorio diario y programa el del día siguiente.
     *
     * Si el recordatorio se desactivó, termina sin avisar.
     *
     * @return éxito, o reintento si ocurrió un error.
     */
    override fun doWork(): Result {
        // Sin sesión no hay configuración de nadie: no se avisa nada (0.13.0).
        if (com.mhealt.app.data.local.preferences.AccountPreferences.currentUid() == null) {
            return Result.success()
        }
        val context = applicationContext

        return try {
            val preferences = ReminderPreference(context)

            // Comprobar si los recordatorios siguen activados.
            if (!preferences.isReminderEnabled()) {
                Log.d(TAG, "Los recordatorios están desactivados.")
                return Result.success()
            }

            // Mostrar el recordatorio personal.
            // NotificationHelper comprueba los permisos antes de enviarlo.
            NotificationHelper.showReminderNotification(
                context,
                "¡Es momento de revisar tus pendientes!",
                "Recuerda revisar tus tareas y actividades programadas para hoy."
            )

            Log.d(TAG, "Recordatorio diario ejecutado.")

            // Programar automáticamente el siguiente recordatorio.
            DailyReminderScheduler.scheduleNext(
                context,
                inputData.getInt(DailyReminderScheduler.KEY_SLOT, 0)
            )

            Result.success()

        } catch (exception: Exception) {
            Log.e(TAG, "Error al ejecutar el recordatorio diario.", exception)
            Result.retry()
        }
    }
}
