package com.mhealt.app.data.remote.firebase

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.DailyProgress
import com.mhealt.app.domain.model.PersonalTaskResult
import com.mhealt.app.domain.model.TaskCompletionResult
import kotlinx.coroutines.tasks.await

/**
 * Guarda en Firestore las actividades completadas y los puntos.
 * Estructura:
 *   users/{uid}                                  -> totalPoints
 *   users/{uid}/dailyProgress/{yyyy-MM-dd}       -> date, points, completedTaskIds, pauses,
 *                                                   taskIds, swappedSlots, personalTaskTitles,
 *                                                   limitMet, updatedAt
 *   users/{uid}/activities/{fecha}_task_{id}     -> tarea del catálogo
 *   users/{uid}/activities/{fecha}_pause_{n}     -> pausa saludable número n del día
 *   users/{uid}/activities/{fecha}_personal_{n}  -> tarea personal número n del día
 *   users/{uid}/activities/{fecha}_limit         -> bono por cumplir el límite ese día
 * El ID de cada actividad combina fecha, tipo y referencia: registrar dos veces
 * la misma actividad no crea otro documento ni suma puntos.
 *
 * @since 0.8.0
 */
class FirestoreProgressDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun userRef(uid: String) = firestore.collection(USERS).document(uid)
    private fun progressRef(uid: String, date: String) =
        userRef(uid).collection(DAILY_PROGRESS).document(date)
    private fun activityRef(uid: String, id: String) =
        userRef(uid).collection(ACTIVITIES).document(id)

    /**
     * Lee `totalPoints` de `users/{uid}`.
     *
     * @param uid ID del usuario en Firebase.
     * @return los puntos, o 0 si el campo no existe.
     */
    suspend fun getTotalPoints(uid: String): Int {
        val snapshot = userRef(uid).get().await()
        return snapshot.getLong(FIELD_TOTAL_POINTS)?.toInt() ?: 0
    }

    /**
     * Lee el progreso de un día.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`; es el ID del documento en `dailyProgress`.
     * @return el progreso, o uno vacío si ese día no tiene documento.
     */
    suspend fun getDailyProgress(uid: String, date: String): DailyProgress {
        val snapshot = progressRef(uid, date).get().await()
        if (!snapshot.exists()) return DailyProgress(date)

        return DailyProgress(
            date = date,
            points = snapshot.getLong(FIELD_POINTS)?.toInt() ?: 0,
            completedTaskIds = snapshot.intList(FIELD_COMPLETED_TASK_IDS).toSet(),
            pauses = snapshot.getLong(FIELD_PAUSES)?.toInt() ?: 0,
            taskIds = snapshot.intList(FIELD_TASK_IDS),
            swappedSlots = snapshot.intList(FIELD_SWAPPED_SLOTS).toSet(),
            personalTaskTitles = snapshot.stringList(FIELD_PERSONAL_TASK_TITLES),
            limitMet = snapshot.getBoolean(FIELD_LIMIT_MET) ?: false
        )
    }

    /**
     * Registra una tarea del catálogo como completada.
     *
     * El ID de la actividad es `{fecha}_task_{id}`: si ya existe, no se suma nada. Los puntos nunca pasan de [DailyProgress.MAX_DAILY_POINTS] en el día; lo que sobra se pierde. Todo se guarda en una transacción: la actividad, el progreso del día y `totalPoints` del perfil, o nada.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`; es el ID del documento en `dailyProgress`.
     * @param task tarea completada.
     * @return puntos sumados y si se llegó al tope, o `AlreadyDone` si ya estaba registrada.
     * @throws Exception si falla la transacción (por ejemplo, sin conexión o sin documento de perfil).
     */
    suspend fun completeTask(uid: String, date: String, task: ActivityTask): TaskCompletionResult {
        val activityRef = activityRef(uid, "${date}_${TYPE_TASK}_${task.id}")
        val progressRef = progressRef(uid, date)
        val userRef = userRef(uid)

        return firestore.runTransaction { transaction ->
            if (transaction.get(activityRef).exists()) {
                return@runTransaction TaskCompletionResult.AlreadyDone
            }

            val currentPoints = transaction.get(progressRef).getLong(FIELD_POINTS)?.toInt() ?: 0
            val remaining = (DailyProgress.MAX_DAILY_POINTS - currentPoints).coerceAtLeast(0)
            val awarded = minOf(task.points, remaining)

            transaction.set(
                activityRef,
                hashMapOf(
                    FIELD_DATE to date,
                    FIELD_TYPE to TYPE_TASK,
                    FIELD_REF_ID to task.id,
                    FIELD_TITLE to task.title,
                    FIELD_DIFFICULTY to task.difficulty.name,
                    FIELD_BASE_POINTS to task.points,
                    FIELD_POINTS_AWARDED to awarded,
                    FIELD_COMPLETED_AT to FieldValue.serverTimestamp()
                )
            )

            transaction.set(
                progressRef,
                hashMapOf(
                    FIELD_DATE to date,
                    FIELD_POINTS to currentPoints + awarded,
                    FIELD_COMPLETED_TASK_IDS to FieldValue.arrayUnion(task.id),
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            if (awarded > 0) {
                transaction.update(userRef, FIELD_TOTAL_POINTS, FieldValue.increment(awarded.toLong()))
            }

            TaskCompletionResult.Completed(
                awardedPoints = awarded,
                capReached = currentPoints + awarded >= DailyProgress.MAX_DAILY_POINTS
            )
        }.await()
    }

    /**
     * Registra una pausa saludable terminada.
     *
     * Cada pausa crea `{fecha}_pause_{pauseId}`. Si ese documento ya existe (por ejemplo, porque se reintentó tras un corte de conexión), no se vuelve a contar y se devuelve [TaskCompletionResult.AlreadyDone] (0.13.0). Solo las primeras [DailyProgress.MAX_PAID_PAUSES] del día dan puntos; las demás se guardan con 0. Los puntos nunca pasan de [DailyProgress.MAX_DAILY_POINTS] en el día; lo que sobra se pierde. Todo se guarda en una transacción: la actividad, el progreso del día y `totalPoints` del perfil, o nada.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`; es el ID del documento en `dailyProgress`.
     * @param durationMinutes duración de la pausa, en minutos.
     * @param pauseId identificador único de la pausa.
     * @return puntos sumados, si se llegó al tope y si ya no quedan pausas con puntos.
     * @throws Exception si falla la transacción (por ejemplo, sin conexión o sin documento de perfil).
     */
    suspend fun completePause(
        uid: String,
        date: String,
        durationMinutes: Int,
        pauseId: String
    ): TaskCompletionResult {
        val progressRef = progressRef(uid, date)
        val userRef = userRef(uid)
        val activityRef = activityRef(uid, "${date}_${TYPE_PAUSE}_$pauseId")

        return firestore.runTransaction { transaction ->
            // La misma pausa no se cuenta dos veces.
            if (transaction.get(activityRef).exists()) {
                return@runTransaction TaskCompletionResult.AlreadyDone
            }
            val progressSnapshot = transaction.get(progressRef)
            val currentPoints = progressSnapshot.getLong(FIELD_POINTS)?.toInt() ?: 0
            val currentPauses = progressSnapshot.getLong(FIELD_PAUSES)?.toInt() ?: 0

            val pauseNumber = currentPauses + 1

            val isPaid = currentPauses < DailyProgress.MAX_PAID_PAUSES
            val remaining = (DailyProgress.MAX_DAILY_POINTS - currentPoints).coerceAtLeast(0)
            val awarded = if (isPaid) minOf(DailyProgress.pausePointsFor(durationMinutes), remaining) else 0

            transaction.set(
                activityRef,
                hashMapOf(
                    FIELD_DATE to date,
                    FIELD_TYPE to TYPE_PAUSE,
                    FIELD_REF_ID to pauseNumber,
                    FIELD_TITLE to "Pausa saludable",
                    FIELD_DURATION_MINUTES to durationMinutes,
                    FIELD_BASE_POINTS to DailyProgress.pausePointsFor(durationMinutes),
                    FIELD_POINTS_AWARDED to awarded,
                    FIELD_COMPLETED_AT to FieldValue.serverTimestamp()
                )
            )

            transaction.set(
                progressRef,
                hashMapOf(
                    FIELD_DATE to date,
                    FIELD_POINTS to currentPoints + awarded,
                    FIELD_PAUSES to pauseNumber,
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            if (awarded > 0) {
                transaction.update(userRef, FIELD_TOTAL_POINTS, FieldValue.increment(awarded.toLong()))
            }

            TaskCompletionResult.Completed(
                awardedPoints = awarded,
                capReached = currentPoints + awarded >= DailyProgress.MAX_DAILY_POINTS,
                pauseLimitReached = !isPaid
            )
        }.await()
    }

    /**
     * Guarda la lista de tareas del día después de un cambio y marca la posición como cambiada.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`; es el ID del documento en `dailyProgress`.
     * @param taskIds IDs de las tareas del día ya con el cambio.
     * @param slot posición que se cambió.
     * @throws Exception si no se pudo guardar.
     */
    suspend fun saveTaskSwap(uid: String, date: String, taskIds: List<Int>, slot: Int) {
        progressRef(uid, date).set(
            hashMapOf(
                FIELD_DATE to date,
                FIELD_TASK_IDS to taskIds,
                FIELD_SWAPPED_SLOTS to FieldValue.arrayUnion(slot),
                FIELD_UPDATED_AT to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    /**
     * Registra una tarea personal ya realizada.
     *
     * Cada tarea crea `{fecha}_personal_{n}`; se permiten [DailyProgress.MAX_PERSONAL_TASKS] al día. Los puntos nunca pasan de [DailyProgress.MAX_DAILY_POINTS] en el día; lo que sobra se pierde. Todo se guarda en una transacción: la actividad, el progreso del día y `totalPoints` del perfil, o nada.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`; es el ID del documento en `dailyProgress`.
     * @param title nombre ya limpio de la tarea.
     * @param difficulty dificultad elegida; define los puntos.
     * @return puntos sumados, o `LimitReached` si ya hay el máximo del día.
     * @throws Exception si falla la transacción (por ejemplo, sin conexión o sin documento de perfil).
     */
    suspend fun completePersonalTask(
        uid: String,
        date: String,
        title: String,
        difficulty: ActivityDifficulty
    ): PersonalTaskResult {
        val progressRef = progressRef(uid, date)
        val userRef = userRef(uid)

        return firestore.runTransaction { transaction ->
            val progressSnapshot = transaction.get(progressRef)
            val currentPoints = progressSnapshot.getLong(FIELD_POINTS)?.toInt() ?: 0
            val currentTitles = progressSnapshot.stringList(FIELD_PERSONAL_TASK_TITLES)

            if (currentTitles.size >= DailyProgress.MAX_PERSONAL_TASKS) {
                return@runTransaction PersonalTaskResult.LimitReached
            }

            val taskNumber = currentTitles.size + 1
            val activityRef = activityRef(uid, "${date}_${TYPE_PERSONAL}_$taskNumber")

            val remaining = (DailyProgress.MAX_DAILY_POINTS - currentPoints).coerceAtLeast(0)
            val awarded = minOf(difficulty.points, remaining)

            transaction.set(
                activityRef,
                hashMapOf(
                    FIELD_DATE to date,
                    FIELD_TYPE to TYPE_PERSONAL,
                    FIELD_REF_ID to taskNumber,
                    FIELD_TITLE to title,
                    FIELD_DIFFICULTY to difficulty.name,
                    FIELD_BASE_POINTS to difficulty.points,
                    FIELD_POINTS_AWARDED to awarded,
                    FIELD_COMPLETED_AT to FieldValue.serverTimestamp()
                )
            )

            transaction.set(
                progressRef,
                hashMapOf(
                    FIELD_DATE to date,
                    FIELD_POINTS to currentPoints + awarded,
                    FIELD_PERSONAL_TASK_TITLES to currentTitles + title,
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            if (awarded > 0) {
                transaction.update(userRef, FIELD_TOTAL_POINTS, FieldValue.increment(awarded.toLong()))
            }

            PersonalTaskResult.Registered(
                awardedPoints = awarded,
                capReached = currentPoints + awarded >= DailyProgress.MAX_DAILY_POINTS
            )
        }.await()
    }

    /**
     * Registra una respiración guiada completada.
     *
     * Crea `{fecha}_breathing_{sessionId}` y suma [DailyProgress.BREATHING_POINTS] solo si es la primera del día (campo `breathings` del progreso). Los puntos nunca pasan de [DailyProgress.MAX_DAILY_POINTS] en el día. Todo se guarda en una transacción.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param sessionId identificador único del ejercicio, creado al empezarlo.
     * @return puntos sumados, o [TaskCompletionResult.AlreadyDone] si ese ejercicio ya estaba guardado.
     * @throws Exception si falla la transacción.
     * @since 0.13.0
     */
    suspend fun completeBreathing(uid: String, date: String, sessionId: String): TaskCompletionResult {
        val progressRef = progressRef(uid, date)
        val userRef = userRef(uid)
        val activityRef = activityRef(uid, "${date}_${TYPE_BREATHING}_$sessionId")

        return firestore.runTransaction { transaction ->
            if (transaction.get(activityRef).exists()) {
                return@runTransaction TaskCompletionResult.AlreadyDone
            }
            val progressSnapshot = transaction.get(progressRef)
            val currentPoints = progressSnapshot.getLong(FIELD_POINTS)?.toInt() ?: 0
            val currentBreathings = progressSnapshot.getLong(FIELD_BREATHINGS)?.toInt() ?: 0

            val isPaid = currentBreathings == 0
            val remaining = (DailyProgress.MAX_DAILY_POINTS - currentPoints).coerceAtLeast(0)
            val awarded = if (isPaid) minOf(DailyProgress.BREATHING_POINTS, remaining) else 0

            transaction.set(
                activityRef,
                hashMapOf(
                    FIELD_DATE to date,
                    FIELD_TYPE to TYPE_BREATHING,
                    FIELD_REF_ID to currentBreathings + 1,
                    FIELD_TITLE to "Respiración guiada",
                    FIELD_BASE_POINTS to DailyProgress.BREATHING_POINTS,
                    FIELD_POINTS_AWARDED to awarded,
                    FIELD_COMPLETED_AT to FieldValue.serverTimestamp()
                )
            )
            transaction.set(
                progressRef,
                hashMapOf(
                    FIELD_DATE to date,
                    FIELD_POINTS to currentPoints + awarded,
                    FIELD_BREATHINGS to currentBreathings + 1,
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            if (awarded > 0) {
                transaction.update(userRef, FIELD_TOTAL_POINTS, FieldValue.increment(awarded.toLong()))
            }

            TaskCompletionResult.Completed(
                awardedPoints = awarded,
                capReached = currentPoints + awarded >= DailyProgress.MAX_DAILY_POINTS,
                pauseLimitReached = !isPaid
            )
        }.await()
    }

    /**
     * Registra el bono por cumplir el límite en un día ya terminado.
     *
     * Crea `{fecha}_limit` y marca `limitMet` en el progreso del día; si ya existía, no suma nada. Los puntos nunca pasan de [DailyProgress.MAX_DAILY_POINTS] en el día; lo que sobra se pierde. Todo se guarda en una transacción: la actividad, el progreso del día y `totalPoints` del perfil, o nada.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`; es el ID del documento en `dailyProgress`.
     * @param limitMinutes límite de ese día, en minutos.
     * @param usageMinutes uso real de ese día, en minutos.
     * @return puntos sumados, o `null` si ese día ya tenía el bono.
     * @throws Exception si falla la transacción (por ejemplo, sin conexión o sin documento de perfil).
     */
    suspend fun claimLimitBonus(
        uid: String,
        date: String,
        limitMinutes: Int,
        usageMinutes: Int
    ): Int? {
        val activityRef = activityRef(uid, "${date}_${TYPE_LIMIT}")
        val progressRef = progressRef(uid, date)
        val userRef = userRef(uid)

        return firestore.runTransaction { transaction ->
            if (transaction.get(activityRef).exists()) {
                return@runTransaction null
            }

            val currentPoints = transaction.get(progressRef).getLong(FIELD_POINTS)?.toInt() ?: 0
            val remaining = (DailyProgress.MAX_DAILY_POINTS - currentPoints).coerceAtLeast(0)
            val awarded = minOf(DailyProgress.LIMIT_BONUS_POINTS, remaining)

            transaction.set(
                activityRef,
                hashMapOf(
                    FIELD_DATE to date,
                    FIELD_TYPE to TYPE_LIMIT,
                    FIELD_REF_ID to 0,
                    FIELD_TITLE to "Límite diario cumplido",
                    FIELD_LIMIT_MINUTES to limitMinutes,
                    FIELD_USAGE_MINUTES to usageMinutes,
                    FIELD_BASE_POINTS to DailyProgress.LIMIT_BONUS_POINTS,
                    FIELD_POINTS_AWARDED to awarded,
                    FIELD_COMPLETED_AT to FieldValue.serverTimestamp()
                )
            )

            transaction.set(
                progressRef,
                hashMapOf(
                    FIELD_DATE to date,
                    FIELD_POINTS to currentPoints + awarded,
                    FIELD_LIMIT_MET to true,
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            if (awarded > 0) {
                transaction.update(userRef, FIELD_TOTAL_POINTS, FieldValue.increment(awarded.toLong()))
            }

            awarded
        }.await()
    }

    // Lee un arreglo de números de Firestore (llegan como Long) y lo convierte a Int.
    private fun DocumentSnapshot.intList(field: String): List<Int> =
        (get(field) as? List<*>)
            ?.mapNotNull { (it as? Number)?.toInt() }
            ?: emptyList()

    // Lee un arreglo de textos de Firestore.
    private fun DocumentSnapshot.stringList(field: String): List<String> =
        (get(field) as? List<*>)
            ?.mapNotNull { it as? String }
            ?: emptyList()

    private companion object {
        const val USERS = "users"
        const val DAILY_PROGRESS = "dailyProgress"
        const val ACTIVITIES = "activities"
        const val TYPE_TASK = "task"
        const val TYPE_PAUSE = "pause"
        const val TYPE_PERSONAL = "personal"
        const val TYPE_LIMIT = "limit"
        const val TYPE_BREATHING = "breathing"

        const val FIELD_TOTAL_POINTS = "totalPoints"
        const val FIELD_DATE = "date"
        const val FIELD_POINTS = "points"
        const val FIELD_COMPLETED_TASK_IDS = "completedTaskIds"
        const val FIELD_PAUSES = "pauses"
        const val FIELD_BREATHINGS = "breathings"
        const val FIELD_TASK_IDS = "taskIds"
        const val FIELD_SWAPPED_SLOTS = "swappedSlots"
        const val FIELD_PERSONAL_TASK_TITLES = "personalTaskTitles"
        const val FIELD_LIMIT_MET = "limitMet"
        const val FIELD_UPDATED_AT = "updatedAt"
        const val FIELD_TYPE = "type"
        const val FIELD_REF_ID = "refId"
        const val FIELD_TITLE = "title"
        const val FIELD_DIFFICULTY = "difficulty"
        const val FIELD_DURATION_MINUTES = "durationMinutes"
        const val FIELD_LIMIT_MINUTES = "limitMinutes"
        const val FIELD_USAGE_MINUTES = "usageMinutes"
        const val FIELD_BASE_POINTS = "basePoints"
        const val FIELD_POINTS_AWARDED = "pointsAwarded"
        const val FIELD_COMPLETED_AT = "completedAt"
    }
}