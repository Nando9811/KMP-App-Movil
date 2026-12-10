package com.mhealt.app.domain.repository

import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.DailyProgress
import com.mhealt.app.domain.model.PersonalTaskResult
import com.mhealt.app.domain.model.TaskCompletionResult

/**
 * Contrato para leer y registrar el progreso de gamificación.
 *
 * @since 0.8.0
 */
interface ProgressRepository {
    /**
     * Puntos acumulados del usuario en toda la historia.
     *
     * @param uid ID del usuario en Firebase.
     */
    suspend fun getTotalPoints(uid: String): Int
    /**
     * Progreso de un día: puntos, tareas asignadas y completadas.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @return el progreso; vacío si ese día no tiene datos.
     */
    suspend fun getDailyProgress(uid: String, date: String): DailyProgress
    /**
     * Marca como completada una tarea del día y suma sus puntos.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param task tarea completada.
     * @return puntos sumados, o el motivo por el que no se sumaron.
     */
    suspend fun completeTask(uid: String, date: String, task: ActivityTask): TaskCompletionResult
    /**
     * Registra una pausa saludable terminada y suma sus puntos.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param durationMinutes duración de la pausa, en minutos.
     * @param pauseId identificador único de esta pausa; si ya se guardó, no se vuelve a registrar (0.13.0).
     * @return puntos sumados, o el motivo por el que no se sumaron.
     */
    suspend fun completePause(
        uid: String,
        date: String,
        durationMinutes: Int,
        pauseId: String
    ): TaskCompletionResult

    /**
     * Registra una respiración guiada completada. Solo la primera del día suma puntos.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param sessionId identificador único del ejercicio; si ya se guardó, no se vuelve a registrar.
     * @return puntos sumados, o el motivo por el que no se sumaron.
     * @since 0.13.0
     */
    suspend fun completeBreathing(uid: String, date: String, sessionId: String): TaskCompletionResult

    /**
     * Guarda la lista de tareas del día después de cambiar una.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param taskIds IDs de las tareas del día ya con el cambio.
     * @param slot posición de la tarea que se cambió.
     * @throws Exception si no se pudo guardar.
     */
    suspend fun saveTaskSwap(uid: String, date: String, taskIds: List<Int>, slot: Int)

    /**
     * Registra una tarea personal ya realizada (máximo 3 al día).
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param title nombre de la tarea escrito por el usuario.
     * @param difficulty dificultad elegida; define los puntos.
     * @return resultado con los puntos o el motivo del rechazo.
     */
    suspend fun completePersonalTask(
        uid: String,
        date: String,
        title: String,
        difficulty: ActivityDifficulty
    ): PersonalTaskResult

    /**
     * Registra el bono por cumplir el límite en un día.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param limitMinutes límite diario de ese día, en minutos.
     * @param usageMinutes uso real de ese día, en minutos.
     * @return puntos sumados, o `null` si ese día ya tenía el bono.
     * @throws Exception si no se pudo guardar.
     */
    suspend fun claimLimitBonus(
        uid: String,
        date: String,
        limitMinutes: Int,
        usageMinutes: Int
    ): Int?
}