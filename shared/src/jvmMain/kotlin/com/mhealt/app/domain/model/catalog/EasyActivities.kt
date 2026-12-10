package com.mhealt.app.domain.model.catalog

import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityTask

/**
 * Contiene las actividades saludables de dificultad fácil.
 * Reúne ejercicios breves de atención, pausas y uso consciente
 * del smartphone que otorgan 5 puntos al completarse.
 *
 * @since 0.5.0
 */
object EasyActivities {

    /** Actividades fáciles del catálogo. */
    val activities = listOf(

        ActivityTask(
            2, "Mindfulness", ActivityDifficulty.EASY,
            "Pausa antes de abrir una app",
            "Antes de abrir una app, pregúntate qué quieres hacer. Al terminar, revisa si lo hiciste.",
            1
        ),

        ActivityTask(
            10, "Mindfulness", ActivityDifficulty.EASY,
            "Transición consciente",
            "Al terminar una actividad, haz una pausa de tres respiraciones antes de comenzar la siguiente.",
            1
        ),

        ActivityTask(
            11, "Mindfulness", ActivityDifficulty.EASY,
            "Espera antes de revisar el teléfono",
            "Cuando quieras revisar el teléfono, espera tres respiraciones. Después decide si todavía quieres hacerlo.",
            1
        ),

        ActivityTask(
            16, "Mindfulness", ActivityDifficulty.EASY,
            "Busca tres colores",
            "Mira a tu alrededor y encuentra tres colores distintos. Nómbralos en silencio.",
            1
        ),

        ActivityTask(
            20, "Mindfulness", ActivityDifficulty.EASY,
            "Nota el apoyo de la silla",
            "Sentado, nota dónde tu cuerpo toca la silla durante un minuto: espalda, piernas o pies.",
            1
        ),

        ActivityTask(
            21, "Mindfulness", ActivityDifficulty.EASY,
            "Haz una tarea con atención",
            "Durante dos minutos, realiza una tarea sencilla y presta atención a cada paso.",
            2
        ),

        ActivityTask(
            22, "Mindfulness", ActivityDifficulty.EASY,
            "Vuelve a lo que estabas haciendo",
            "Cuando notes que te distrajiste, di en tu mente que te distrajiste y vuelve a tu actividad.",
            2
        ),

        ActivityTask(
            24, "Mindfulness", ActivityDifficulty.EASY,
            "Mira alrededor antes de tomar el teléfono",
            "Deja el teléfono boca abajo por dos minutos. Mira el lugar donde estás y nota qué ocurre a tu alrededor.",
            2
        ),

        ActivityTask(
            25, "Mindfulness", ActivityDifficulty.EASY,
            "Espera mirando tu entorno",
            "La próxima vez que esperes, guarda el teléfono por un minuto y mira lo que pasa a tu alrededor.",
            1
        ),

        ActivityTask(
            26, "Mindfulness", ActivityDifficulty.EASY,
            "Usa una app con un propósito",
            "Antes de abrir una app, di qué vas a hacer. Al cerrarla, revisa si completaste ese propósito.",
            2
        ),

        ActivityTask(
            28, "Mindfulness", ActivityDifficulty.EASY,
            "Micropausa hombros",
            "Nota los hombros durante tres respiraciones. Si es cómodo, permite que bajen al exhalar.",
            1
        ),

        ActivityTask(
            30, "Mindfulness", ActivityDifficulty.EASY,
            "Haz una pausa antes de dormir",
            "Antes de dormir, detente un minuto y nota cómo te sientes. No tienes que cambiar nada.",
            2
        ),

        ActivityTask(
            95, "Habilidades blandas", ActivityDifficulty.EASY,
            "Elige una meta pequeña",
            "Escribe una meta que puedas completar hoy y cómo sabrás que terminaste.",
            3
        ),

        ActivityTask(
            96, "Habilidades blandas", ActivityDifficulty.EASY,
            "Haz un plan si-entonces",
            "Completa: «Si ocurre ___, haré ___». Elige una situación que pueda pasar hoy.",
            3
        ),

        ActivityTask(
            97, "Habilidades blandas", ActivityDifficulty.EASY,
            "Prioridad de una tarea",
            "Anota tres tareas pendientes y elige una por importancia o urgencia. Define el primer paso de cinco minutos.",
            4
        ),

        ActivityTask(
            103, "Habilidades blandas", ActivityDifficulty.EASY,
            "Piensa antes de responder",
            "Antes de contestar un mensaje, piensa qué quieres lograr con tu respuesta.",
            2
        ),

        ActivityTask(
            105, "Habilidades blandas", ActivityDifficulty.EASY,
            "Compara dos opciones",
            "Ante una decisión pequeña, escribe dos opciones y una ventaja de cada una.",
            4
        ),

        ActivityTask(
            106, "Habilidades blandas", ActivityDifficulty.EASY,
            "Planificar un descanso",
            "Elige una pausa breve para hoy y define cuándo la harás con un plan «si-entonces».",
            2
        ),

        ActivityTask(
            108, "Habilidades blandas", ActivityDifficulty.EASY,
            "Identificar una distracción",
            "Nombra una distracción frecuente al estudiar y una acción pequeña para volver a la tarea.",
            3
        ),

        ActivityTask(
            110, "Habilidades blandas", ActivityDifficulty.EASY,
            "Revisar el tono de un mensaje",
            "Lee un mensaje que vas a enviar y verifica si expresa el propósito con claridad y respeto. Edita una frase si hace falta.",
            3
        )
    )
}