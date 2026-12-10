package com.mhealt.app.sync

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mhealt.app.data.device.DeviceDailyUsageSource
import com.mhealt.app.data.local.preferences.AccountPreferences
import com.mhealt.app.data.local.preferences.GoalPreference
import com.mhealt.app.data.local.study.StudyLog
import com.mhealt.app.data.remote.firebase.FirestoreStudyDataSource
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.DailyUsageRepositoryImpl
import com.mhealt.app.domain.usecase.SyncDailyUsageUseCase
import com.mhealt.app.monitoring.service.StudyUsageService
import kotlin.coroutines.cancellation.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

/**
 * Sube la analítica de uso (0.13.0). Corre hacia las 12:05 y las 00:05 ([StudySyncScheduler]).
 *
 * 1. Guarda los resúmenes diarios de uso que falten (`dailyUsage`).
 * 2. Calcula el uso de otras apps en los 15 minutos siguientes a cada aviso ya vencido.
 * 3. Sube `studyDaily/{fecha}` de hoy (parcial), de ayer (cerrado) y de cualquier día anterior
 *    que quedara pendiente: avisos, reacciones, configuración y sus cambios, límite del día,
 *    tareas empezadas y canceladas, minutos por tipo de app y versiones de la app y de Android.
 *
 * Sin sesión no hace nada. Si falla, reintenta más tarde.
 *
 * @since 0.13.0
 */
class StudySyncWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val uid = AccountPreferences.currentUid() ?: return Result.success()

        return try {
            SyncDailyUsageUseCase(
                authRepository = AuthRepositoryImpl(),
                dailyUsageRepository = DailyUsageRepositoryImpl(),
                dailyUsageSource = DeviceDailyUsageSource(context)
            )()

            val now = System.currentTimeMillis()
            val today = LocalDate.now()
            StudyLog.checkSettings(context)
            StudyLog.saveDaySettings(context, today)
            StudyLog.resolveReactions(context, now) { start, end ->
                StudyUsageService.otherAppsMinutes(context, start, end)
            }

            val yesterday = today.minusDays(1)
            val lastFinal = StudyLog.lastFinalDate(context)
            val dates = (StudyLog.storedDates(context) + today +
                    listOfNotNull(yesterday.takeIf { lastFinal == null || lastFinal < it }))
                .distinct()
                .sorted()

            val source = FirestoreStudyDataSource()
            for (date in dates) {
                source.saveDay(uid, date.toString(), buildDay(context, date, today))
                if (date < today) {
                    StudyLog.forgetIfComplete(context, date)
                    StudyLog.setLastFinalDate(context, date)
                }
            }
            Log.d(TAG, "Analítica de uso subida: ${dates.joinToString()}")
            Result.success()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e(TAG, "No se pudo subir la analítica de uso", exception)
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    private fun buildDay(context: Context, date: LocalDate, today: LocalDate): Map<String, Any?> {
        val day = StudyLog.day(context, date)
        val dayMillis = date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val reactions = day.optJSONObject("reactions")?.let { json ->
            json.keys().asSequence().associateWith { type ->
                val item = json.getJSONObject(type)
                val measured = item.optLong("measured")
                val minutes = item.optDouble("otherAppsMinutes", 0.0)
                mapOf(
                    "measured" to measured,
                    "otherAppsMinutes15" to minutes,
                    "avgOtherAppsMinutes15" to if (measured > 0) Math.round(minutes / measured * 10) / 10.0 else null
                )
            }
        } ?: emptyMap<String, Any?>()

        return mapOf(
            "date" to date.toString(),
            "final" to (date < today),
            "appVersion" to appVersion(context),
            "androidVersion" to Build.VERSION.RELEASE,
            "sdkInt" to Build.VERSION.SDK_INT,
            "limitMinutes" to GoalPreference(context).limitFor(date),
            "settings" to (day.optJSONObject("settings")?.toMap() ?: StudyLog.settingsSnapshot(context)),
            "settingsChanges" to (day.optJSONArray("settingsChanges")?.toList() ?: emptyList<Any>()),
            "notifications" to (day.optJSONObject("notifications")?.toMap() ?: emptyMap<String, Any?>()),
            "reactions" to reactions,
            "pendingReactions" to (day.optJSONArray("pendingReactions")?.length() ?: 0),
            "tasks" to (day.optJSONObject("tasks")?.toMap() ?: emptyMap<String, Any?>()),
            "minutesByCategory" to StudyUsageService.minutesByCategory(context, dayMillis)
        )
    }

    private fun appVersion(context: Context): String =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "desconocida"

    private companion object {
        const val TAG = "MHEALT_STUDY_SYNC"
        const val MAX_RETRIES = 3
    }
}

/** Convierte un objeto JSON en un mapa que Firestore puede guardar. */
private fun JSONObject.toMap(): Map<String, Any?> =
    keys().asSequence().associateWith { key -> get(key).toFirestoreValue() }

private fun JSONArray.toList(): List<Any?> = (0 until length()).map { get(it).toFirestoreValue() }

private fun Any?.toFirestoreValue(): Any? = when (this) {
    is JSONObject -> toMap()
    is JSONArray -> toList()
    JSONObject.NULL -> null
    else -> this
}
