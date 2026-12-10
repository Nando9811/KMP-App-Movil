
package com.mhealt.app.data.local.preferences

import com.mhealt.app.data.local.study.StudyLog
import android.content.Context

/**
 * Gestiona las preferencias de las intervenciones saludables de MHealt.
 * Almacena qué intervenciones están activadas y la duración de las pausas saludables.
 *
 * @since 0.4.0
 */
class InterventionPreference(context: Context) {

    private val appContext = context.applicationContext

    // Una configuración por cuenta (0.13.0).
    private val preferences = AccountPreferences.get(context, "mhealt_intervention_preferences")

    /** Claves de las preferencias de intervenciones. */
    companion object {
        private const val KEY_HEALTHY_BREAKS_ENABLED = "healthy_breaks_enabled"
        private const val KEY_BREAK_DURATION = "break_duration"

        private const val KEY_GUIDED_BREATHING_ENABLED = "guided_breathing_enabled"

        private const val KEY_VISUAL_REST_ENABLED = "visual_rest_enabled"
    }

    /** `true` si las pausas saludables están activadas. Por defecto, desactivadas. */
    fun isHealthyBreaksEnabled(): Boolean {
        return preferences.getBoolean(KEY_HEALTHY_BREAKS_ENABLED, false)
    }

    /** Duración elegida de las pausas saludables, en minutos. Por defecto, 5. */
    fun getBreakDuration(): Int {
        return preferences.getInt(KEY_BREAK_DURATION, 5)
    }

    /** `true` si la respiración guiada está activada. Por defecto, desactivada. */
    fun isGuidedBreathingEnabled(): Boolean {
        return preferences.getBoolean(KEY_GUIDED_BREATHING_ENABLED, false)
    }

    /** `true` si el descanso visual 20-20-20 está activado. Por defecto, desactivado. */
    fun isVisualRestEnabled(): Boolean {
        return preferences.getBoolean(KEY_VISUAL_REST_ENABLED, false)
    }

    /**
     * Guarda la configuración de las tres intervenciones de una vez.
     *
     * @param healthyBreaksEnabled activa las pausas saludables.
     * @param breakDuration duración de la pausa: 1, 3, 5 o 10 minutos.
     * @param guidedBreathingEnabled activa la respiración guiada.
     * @param visualRestEnabled activa el descanso visual.
     * @return `false` si la duración no es válida o no se pudo guardar.
     */
    fun saveInterventionSettings(
        healthyBreaksEnabled: Boolean,
        breakDuration: Int,
        guidedBreathingEnabled: Boolean,
        visualRestEnabled: Boolean
    ): Boolean {

        if (breakDuration !in listOf(1,3, 5, 10)) {
            return false
        }

        val saved = preferences.edit()
            .putBoolean(KEY_HEALTHY_BREAKS_ENABLED, healthyBreaksEnabled)
            .putInt(KEY_BREAK_DURATION, breakDuration)
            .putBoolean(KEY_GUIDED_BREATHING_ENABLED, guidedBreathingEnabled)
            .putBoolean(KEY_VISUAL_REST_ENABLED, visualRestEnabled)
            .commit()
        // Analítica de uso: cambio de configuración con su hora (0.13.0).
        StudyLog.checkSettings(appContext)
        return saved
    }
}
