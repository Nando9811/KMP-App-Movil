package com.mhealt.app.domain.model.catalog

import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityTask

/**
 * Contiene las actividades saludables de dificultad difícil.
 * Reúne retos de mayor duración relacionados con la autorregulación,
 * la reducción del uso automático del smartphone y la atención consciente.
 * Cada actividad otorga 20 puntos al completarse.
 *
 * @since 0.5.0
 */
object HardActivities {

    /** Actividades difíciles del catálogo. */
    val activities = listOf(

        ActivityTask(
            61, "Mindfulness", ActivityDifficulty.HARD,
            "Escaneo corporal de diez minutos",
            "Durante diez minutos, nota cómo se siente tu cuerpo desde los pies hasta la cabeza. Si algo te incomoda, puedes parar.",
            15
        ),

        ActivityTask(
            63, "Mindfulness", ActivityDifficulty.HARD,
            "Caminata atenta de quince minutos",
            "Camina quince minutos por una ruta segura. Nota tus pasos y lo que ves. No uses el teléfono mientras caminas.",
            15
        ),

        ActivityTask(
            66, "Mindfulness", ActivityDifficulty.HARD,
            "Espera antes de revisar el teléfono",
            "Cuando quieras revisar el teléfono, espera cinco minutos. Nota si las ganas cambian y luego decide libremente.",
            7
        ),

        ActivityTask(
            68, "Mindfulness", ActivityDifficulty.HARD,
            "Haz tres pausas durante el día",
            "Haz una pausa de tres minutos en la mañana, otra en la tarde y otra en la noche. En cada una, nota tu respiración.",
            9
        ),

        ActivityTask(
            69, "Mindfulness", ActivityDifficulty.HARD,
            "Bloque de estudio consciente",
            "Haz un bloque de 15 minutos en una sola tarea elegida. Antes define el propósito; al notar distracción, anótala y retorna a la tarea.",
            15
        ),

        ActivityTask(
            70, "Mindfulness", ActivityDifficulty.HARD,
            "Recuerda un uso automático del teléfono",
            "Piensa en una vez que abriste el teléfono sin planearlo. Anota dónde estabas, qué sentías y qué hiciste después.",
            10
        ),

        ActivityTask(
            72, "Mindfulness", ActivityDifficulty.HARD,
            "Paseo con cuatro focos de atención",
            "En un paseo seguro, presta atención por turnos a los sonidos, lo que ves, tus pasos y tu respiración.",
            12
        ),

        ActivityTask(
            75, "Mindfulness", ActivityDifficulty.HARD,
            "Actividad digital con intención",
            "Antes de usar una app, escribe propósito y duración prevista; úsala sin alternar con otras apps y al terminar compara intención y uso observado.",
            10
        ),

        ActivityTask(
            76, "Mindfulness", ActivityDifficulty.HARD,
            "Espera diez minutos sin mirar el teléfono",
            "Durante una espera, deja el teléfono guardado por diez minutos si te resulta cómodo. Nota lo que pasa a tu alrededor.",
            10
        ),

        ActivityTask(
            78, "Mindfulness", ActivityDifficulty.HARD,
            "Busca un patrón en tus métricas",
            "Revisa una semana de uso. Elige un patrón y escribe cuándo aparece. No supongas por qué ocurre.",
            12
        ),

        ActivityTask(
            79, "Mindfulness", ActivityDifficulty.HARD,
            "Estudio y pausa consciente",
            "Completa 10 minutos de estudio, luego tres minutos de pausa atenta sin pantalla y otros 10 minutos de estudio. Registra cómo cambió la disposición.",
            23
        ),

        ActivityTask(
            80, "Mindfulness", ActivityDifficulty.HARD,
            "Camina sin mirar el teléfono",
            "En un lugar seguro, camina diez minutos y nota tus pasos y el entorno. Guarda el teléfono.",
            10
        ),

        ActivityTask(
            82, "Mindfulness", ActivityDifficulty.HARD,
            "Prepara un momento sin teléfono",
            "Elige quince minutos del día para dejar el teléfono en un lugar seguro y hacer una actividad sencilla. Al final, anota cómo te fue.",
            15
        ),

        ActivityTask(
            85, "Mindfulness", ActivityDifficulty.HARD,
            "Haz una pausa al terminar el día",
            "Al final del día, respira cinco veces y nota cómo te sientes. Después decide si quieres abrir redes o hacer otra cosa.",
            10
        ),

        ActivityTask(
            86, "Mindfulness", ActivityDifficulty.HARD,
            "Haz una pausa antes de responder",
            "Cuando llegue una notificación que no sea urgente, respira una vez y decide si responder ahora o después.",
            3
        ),

        ActivityTask(
            88, "Mindfulness", ActivityDifficulty.HARD,
            "Haz una tarea de casa con atención",
            "Durante diez minutos, lava, ordena o limpia algo. Concéntrate en cada paso y deja el teléfono a un lado.",
            12
        ),

        ActivityTask(
            89, "Mindfulness", ActivityDifficulty.HARD,
            "Revisa tus pausas de la semana",
            "Mira cuándo hiciste pausas esta semana. Elige una que te sirvió y un momento para probar otra.",
            15
        ),

        ActivityTask(
            90, "Mindfulness", ActivityDifficulty.HARD,
            "Elige y practica una actividad",
            "Elige respirar, caminar atento o revisar cómo se siente tu cuerpo. Practica diez minutos y anota qué te resultó fácil o difícil.",
            15
        )
    )
}