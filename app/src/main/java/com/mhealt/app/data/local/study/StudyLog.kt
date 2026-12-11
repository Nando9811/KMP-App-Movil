package com.mhealt.app.data.local.study

import com.mhealt.app.data.local.preferences.RelaxSoundPreference
import android.content.Context
import androidx.core.content.edit
import com.mhealt.app.data.local.preferences.AccountPreferences
import com.mhealt.app.data.local.preferences.FeedbackPreference
import com.mhealt.app.data.local.preferences.GoalPreference
import com.mhealt.app.data.local.preferences.InterventionPreference
import com.mhealt.app.data.local.preferences.PetAnimationPreference
import com.mhealt.app.data.local.preferences.ReminderPreference
import com.mhealt.app.notifications.NotificationHelper
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Tipos de aviso que se cuentan para la analítica de uso.
 *
 * @property key nombre que se guarda en la base de datos local.
 * @since 0.13.0
 */
enum class StudyNotificationType(val key: String) {
    LIMIT_ONE_HOUR("limite_1h"),
    LIMIT_THIRTY_MINUTES("limite_30min"),
    LIMIT_REACHED("limite_alcanzado"),
    REMINDER("recordatorio"),
    VISUAL_REST("descanso_visual"),
    /** Sugerencia de una tarea de mindfulness (0.16.0). */
    MINDFULNESS("mindfulness");

    /** Funciones de apoyo de [StudyNotificationType]. */
    companion object {
        /** Busca el tipo por su [key]. */
        fun fromKey(key: String?): StudyNotificationType? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Registro local de la analítica de uso de cada día (0.13.0), que se sube a la base de datos local dos
 * veces al día (`StudySyncWorker`, al mediodía y a medianoche).
 *
 * Se guarda por cuenta ([AccountPreferences]) y por fecha, en JSON:
 * - `notifications`: por tipo de aviso, cuántos se enviaron, con sonido, con vibración,
 *   silenciados por el modo del celular y abiertos.
 * - `pendingReactions`: avisos cuyo uso de los 15 minutos siguientes aún no se calculó.
 * - `reactions`: por tipo, cuántos avisos se midieron y la suma de minutos de uso de otras
 *   apps en los 15 minutos siguientes.
 * - `settingsChanges`: cambios de configuración (sonido, volumen, vibración, intervenciones,
 *   recordatorios, límite…) con su hora.
 * - `tasks`: tareas empezadas en pantalla completa, canceladas (con el tiempo que duraron) y
 *   sesiones con "solo llamadas" o pantalla fijada.
 *
 * Nunca guarda textos escritos por el usuario ni nombres de aplicaciones.
 *
 * @since 0.13.0
 */
object StudyLog {

    private const val PREFERENCES = "mhealt_study_log"
    private const val DAY_PREFIX = "day_"
    private const val KEY_LAST_SNAPSHOT = "last_settings_snapshot"
    private const val KEY_LAST_FINAL = "last_final_date"

    /** Minutos después de un aviso en los que se mide el uso del celular. */
    const val REACTION_WINDOW_MINUTES = 15L

    private val lock = Any()

    private fun preferences(context: Context) = AccountPreferences.get(context, PREFERENCES)

    private fun dateOf(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

    private inline fun updateDay(context: Context, date: LocalDate, block: (JSONObject) -> Unit) {
        if (AccountPreferences.currentUid() == null) return
        synchronized(lock) {
            val prefs = preferences(context)
            val key = DAY_PREFIX + date
            val day = runCatching { JSONObject(prefs.getString(key, null) ?: "{}") }.getOrDefault(JSONObject())
            block(day)
            prefs.edit(commit = true) { putString(key, day.toString()) }
        }
    }

    private fun JSONObject.obj(name: String): JSONObject =
        optJSONObject(name) ?: JSONObject().also { put(name, it) }

    private fun JSONObject.arr(name: String): JSONArray =
        optJSONArray(name) ?: JSONArray().also { put(name, it) }

    private fun JSONObject.inc(name: String, by: Long = 1) = put(name, optLong(name) + by)

    /**
     * Registra un aviso mostrado.
     *
     * @param type tipo de aviso.
     * @param sentAt hora del aviso.
     * @param withSound `true` si sonó.
     * @param withVibration `true` si vibró.
     * @param silencedByPhone `true` si el modo silencio o vibración del celular quitó el sonido.
     */
    fun notificationSent(
        context: Context,
        type: StudyNotificationType,
        sentAt: Long,
        withSound: Boolean,
        withVibration: Boolean,
        silencedByPhone: Boolean
    ) = updateDay(context, dateOf(sentAt)) { day ->
        val counts = day.obj("notifications").obj(type.key)
        counts.inc("sent")
        if (withSound) counts.inc("withSound")
        if (withVibration) counts.inc("withVibration")
        if (silencedByPhone) counts.inc("silencedByPhone")
        day.arr("pendingReactions").put(JSONObject().put("t", sentAt).put("type", type.key))
    }

    /**
     * Registra que el usuario tocó un aviso para abrir la app.
     *
     * @param type tipo de aviso.
     * @param sentAt hora en que se envió (el conteo va en ese día).
     */
    fun notificationOpened(context: Context, type: StudyNotificationType, sentAt: Long) =
        updateDay(context, dateOf(sentAt)) { day ->
            day.obj("notifications").obj(type.key).inc("opened")
        }

    /** Registra que se empezó una tarea en pantalla completa. */
    fun taskStarted(context: Context, focusSilence: Boolean, pinned: Boolean) =
        updateDay(context, LocalDate.now()) { day ->
            val tasks = day.obj("tasks")
            tasks.inc("started")
            if (focusSilence) tasks.inc("withCallsOnly")
            if (pinned) tasks.inc("withPinnedScreen")
        }

    /**
     * Registra una tarea cancelada antes de terminar.
     *
     * @param taskId ID de la tarea.
     * @param durationMinutes duración que pedía la tarea.
     * @param elapsedSeconds tiempo que duró antes de cancelarla.
     */
    fun taskCancelled(context: Context, taskId: Int, durationMinutes: Int, elapsedSeconds: Long) =
        updateDay(context, LocalDate.now()) { day ->
            day.obj("tasks").arr("cancelled").put(
                JSONObject()
                    .put("taskId", taskId)
                    .put("durationMinutes", durationMinutes)
                    .put("elapsedSeconds", elapsedSeconds)
                    .put("at", System.currentTimeMillis())
            )
        }

    /**
     * Configuración actual que interesa a la analítica de uso, como texto.
     *
     * @param context contexto de la app.
     */
    fun settingsSnapshot(context: Context): Map<String, String> {
        val feedback = FeedbackPreference.current(context)
        val interventions = InterventionPreference(context)
        val reminders = ReminderPreference(context)
        val goal = GoalPreference(context)
        val pending = goal.getPendingGoal()
        val relax = RelaxSoundPreference.current(context)
        return linkedMapOf(
            "sound" to NotificationHelper.currentSound(context).key,
            "soundVolume" to feedback.soundVolume.toString(),
            "vibrationPulses" to feedback.vibrationPulses.toString(),
            "vibrationStrength" to feedback.vibrationStrength.name,
            "callsOnlyDuringTasks" to feedback.focusSilence.toString(),
            "pinScreenDuringTasks" to feedback.focusPin.toString(),
            "limitAlerts" to feedback.limitAlerts.toString(),
            "limitAlertOneHour" to feedback.limitAlertOneHour.toString(),
            "limitAlertThirtyMinutes" to feedback.limitAlertThirtyMinutes.toString(),
            "limitAlertReached" to feedback.limitAlertReached.toString(),
            "breathingSound" to (if (relax.breathingOn) relax.breathingSound.key else "ninguno"),
            "visualRestSound" to (if (relax.visualRestOn) relax.visualRestSound.key else "ninguno"),
            "relaxVolume" to relax.volume.toString(),
            "petAnimated" to PetAnimationPreference.animated(context).value.toString(),
            "healthyBreaks" to interventions.isHealthyBreaksEnabled().toString(),
            "breakDuration" to interventions.getBreakDuration().toString(),
            "guidedBreathing" to interventions.isGuidedBreathingEnabled().toString(),
            "visualRest" to interventions.isVisualRestEnabled().toString(),
            "reminders" to reminders.isReminderEnabled().toString(),
            "reminderTimes" to reminders.getReminderTimes().joinToString(",") { it.label },
            "limitMinutes" to goal.getDailyGoalMinutes().toString(),
            "pendingLimit" to (pending?.let { "${it.minutes} desde ${it.startsOn}" } ?: "ninguno")
        )
    }

    /**
     * Compara la configuración actual con la última vista y registra los cambios con su hora.
     *
     * Se llama después de guardar cualquier ajuste y antes de cada subida. La primera vez solo
     * guarda la configuración, sin registrar cambios.
     *
     * @param context contexto de la app.
     */
    fun checkSettings(context: Context) {
        if (AccountPreferences.currentUid() == null) return
        val current = runCatching { settingsSnapshot(context) }.getOrNull() ?: return
        val prefs = preferences(context)
        val previous = prefs.getString(KEY_LAST_SNAPSHOT, null)?.let { text ->
            runCatching {
                val json = JSONObject(text)
                json.keys().asSequence().associateWith { json.getString(it) }
            }.getOrNull()
        }
        if (previous != null) {
            val now = System.currentTimeMillis()
            val changed = current.filter { (key, value) -> previous[key] != value }
            if (changed.isNotEmpty()) {
                updateDay(context, dateOf(now)) { day ->
                    val list = day.arr("settingsChanges")
                    changed.forEach { (key, value) ->
                        list.put(
                            JSONObject()
                                .put("at", now)
                                .put("setting", key)
                                .put("from", previous[key] ?: "")
                                .put("to", value)
                        )
                    }
                }
            }
        }
        synchronized(lock) {
            prefs.edit(commit = true) { putString(KEY_LAST_SNAPSHOT, JSONObject(current as Map<*, *>).toString()) }
        }
    }

    /**
     * Calcula los avisos cuyo plazo de 15 minutos ya pasó.
     *
     * @param measure devuelve los minutos de uso de otras apps entre dos momentos, o `null`
     *   si no se puede medir (sin permiso de uso).
     */
    fun resolveReactions(context: Context, now: Long, measure: (start: Long, end: Long) -> Double?) {
        for (date in storedDates(context)) {
            updateDay(context, date) { day ->
                val pending = day.optJSONArray("pendingReactions") ?: return@updateDay
                val keep = JSONArray()
                for (i in 0 until pending.length()) {
                    val item = pending.getJSONObject(i)
                    val start = item.getLong("t")
                    val end = start + REACTION_WINDOW_MINUTES * 60_000L
                    if (end > now) {
                        keep.put(item); continue
                    }
                    val minutes = measure(start, end) ?: continue
                    val reaction = day.obj("reactions").obj(item.getString("type"))
                    reaction.inc("measured")
                    reaction.put("otherAppsMinutes", reaction.optDouble("otherAppsMinutes", 0.0) + minutes)
                }
                day.put("pendingReactions", keep)
            }
        }
    }

    /**
     * Guarda en el registro del día la configuración vigente, para subir la de ese día aunque
     * cambie después.
     */
    fun saveDaySettings(context: Context, date: LocalDate) {
        val snapshot = runCatching { settingsSnapshot(context) }.getOrNull() ?: return
        updateDay(context, date) { day -> day.put("settings", JSONObject(snapshot as Map<*, *>)) }
    }

    /** Última fecha que se subió cerrada (`final`), o `null`. */
    fun lastFinalDate(context: Context): LocalDate? =
        preferences(context).getString(KEY_LAST_FINAL, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    /** Marca una fecha como subida cerrada. */
    fun setLastFinalDate(context: Context, date: LocalDate) {
        val last = lastFinalDate(context)
        if (last == null || date > last) {
            preferences(context).edit(commit = true) { putString(KEY_LAST_FINAL, date.toString()) }
        }
    }

    /** Fechas con registro guardado, de la más antigua a la más reciente. */
    fun storedDates(context: Context): List<LocalDate> =
        preferences(context).all.keys
            .filter { it.startsWith(DAY_PREFIX) }
            .mapNotNull { runCatching { LocalDate.parse(it.removePrefix(DAY_PREFIX)) }.getOrNull() }
            .sorted()

    /** Registro de un día, o un objeto vacío si no hay. */
    fun day(context: Context, date: LocalDate): JSONObject =
        runCatching { JSONObject(preferences(context).getString(DAY_PREFIX + date, null) ?: "{}") }
            .getOrDefault(JSONObject())

    /**
     * Borra el registro local de un día ya subido completo.
     *
     * Solo si ya no tiene avisos esperando su medición.
     */
    fun forgetIfComplete(context: Context, date: LocalDate) {
        synchronized(lock) {
            val pending = day(context, date).optJSONArray("pendingReactions")
            if (pending == null || pending.length() == 0) {
                preferences(context).edit(commit = true) { remove(DAY_PREFIX + date) }
            }
        }
    }
}
