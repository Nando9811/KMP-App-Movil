
package com.mhealt.app.monitoring.usage

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings

/**
 * Verifica el permiso especial de acceso a las estadísticas
 * de uso y permite abrir los ajustes correspondientes de Android.
 *
 * @since 0.2.0
 */
object UsagePermissionManager {

    /**
     * Indica si el usuario dio a MHealt el acceso a datos de uso.
     *
     * @param context contexto de la app.
     * @return `true` si el permiso está concedido.
     */
    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOpsManager = context.getSystemService(
            Context.APP_OPS_SERVICE
        ) as AppOpsManager

        val permissionMode = appOpsManager.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )

        return permissionMode == AppOpsManager.MODE_ALLOWED
    }

    /**
     * Abre la pantalla de Android *Acceso a datos de uso* para que el usuario active el permiso.
     *
     * @param context contexto desde el que se abre; puede no ser una Activity.
     */
    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(intent)
    }
}
