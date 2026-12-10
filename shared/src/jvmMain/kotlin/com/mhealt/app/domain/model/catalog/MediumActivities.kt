package com.mhealt.app.domain.model.catalog

import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityTask

/**
 * Contiene las actividades saludables de dificultad media.
 * Incluye ejercicios de autorregulación, reflexión sobre el uso del
 * smartphone y planificación de pausas. Cada actividad otorga 10 puntos.
 *
 * @since 0.5.0
 */
object MediumActivities {

    /** Actividades de dificultad media del catálogo. */
    val activities = listOf(

        ActivityTask(
            36, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Observa las ganas de mirar el teléfono",
            "Cuando quieras mirar el teléfono, espera cinco minutos. Nota si las ganas aumentan o disminuyen; después decide qué hacer.",
            5
        ),

        ActivityTask(
            43, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Haz una pausa y decide",
            "Detente, respira una vez y pregúntate cómo te sientes. Luego elige qué hacer.",
            3
        ),

        ActivityTask(
            47, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Revisa un momento de uso del teléfono",
            "Mira el registro de hoy y elige una vez que usaste el teléfono. Anota qué hacías y cómo te sentías.",
            5
        ),

        ActivityTask(
            49, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Haz una sola tarea por cinco minutos",
            "Elige una tarea sencilla y haz solo esa tarea durante cinco minutos. Si te distraes, vuelve a ella.",
            5
        ),

        ActivityTask(
            55, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Pausa entre estudio y descanso",
            "Al cerrar un bloque de estudio, haz tres minutos de respiración y nota cansancio, inquietud o energía antes de elegir la siguiente actividad.",
            3
        ),

        ActivityTask(
            56, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Deja el teléfono en otro lugar",
            "Durante cinco minutos, deja el teléfono fuera de tu alcance y haz una actividad que hayas elegido.",
            5
        ),

        ActivityTask(
            58, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Anota qué te distrajo",
            "Al terminar una tarea, escribe qué te distrajo y qué hiciste para volver a ella.",
            5
        ),

        ActivityTask(
            60, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Elige una acción para la próxima hora",
            "Haz una pausa y completa: Durante la próxima hora voy a ___. Elige una acción concreta.",
            5
        ),

        ActivityTask(
            32, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Respira sentado por cinco minutos",
            "Siéntate cómodamente y presta atención a tu respiración. Cuando te distraigas, vuelve a ella.",
            7
        ),

        ActivityTask(
            33, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Caminata consciente",
            "Camina en un lugar seguro durante cinco minutos. Alterna atención entre plantas de los pies, movimiento y entorno; no camines mirando la pantalla.",
            5
        ),

        ActivityTask(
            40, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Escucha y vuelve a la respiración",
            "Durante cinco minutos, presta atención a los sonidos. Cada vez que te distraigas, vuelve a escuchar o nota una respiración.",
            6
        ),

        ActivityTask(
            41, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Actividad cotidiana sin pantalla",
            "Realiza una tarea breve, como ordenar el escritorio o lavar una taza, prestando atención a movimientos y sensaciones, sin reproducir contenido en el teléfono.",
            5
        ),

        ActivityTask(
            42, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Deja pasar los pensamientos",
            "Siéntate cinco minutos. Cuando aparezca un pensamiento, nota que está ahí y vuelve a lo que oyes o sientes.",
            5
        ),

        ActivityTask(
            44, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Nota lo que pasa a tu alrededor",
            "Durante cinco minutos, nota por turnos los sonidos, las sensaciones de tu cuerpo y los pensamientos que aparecen.",
            5
        ),

        ActivityTask(
            48, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Revisa tu atención",
            "Cuenta diez exhalaciones hacia atrás. Si te pierdes, empieza donde estés; al final nota cómo está tu atención.",
            5
        ),

        ActivityTask(
            50, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Presta atención a una sensación",
            "Elige una sensación, como el contacto de la ropa o de la silla. Nota cómo se siente durante cinco minutos.",
            5
        ),

        ActivityTask(
            51, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Espera antes de enviar un mensaje",
            "Antes de enviar un mensaje que no sea urgente, respira tres veces. Revisa si dice lo que quieres expresar.",
            3
        ),

        ActivityTask(
            53, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Mirada consciente a la naturaleza",
            "Observa una planta, cielo o paisaje por cinco minutos. Nota formas, colores y cambios, regresando a la observación cuando surjan pensamientos.",
            5
        ),

        ActivityTask(
            57, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Escucha por cinco minutos",
            "Siéntate cinco minutos y escucha los sonidos del lugar. Si te distraes, vuelve a escuchar.",
            6
        ),

        ActivityTask(
            59, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Caminar y detenerse",
            "Camina conscientemente dos minutos; detente un minuto para notar postura y respiración; reanuda dos minutos con atención al entorno.",
            5
        ),

        ActivityTask(
            31, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Revisa cómo se siente tu cuerpo",
            "Durante cinco minutos, nota cómo se sienten tus pies, piernas, manos, hombros y cara, en ese orden.",
            6
        ),

        ActivityTask(
            37, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Dibuja dónde sientes una emoción",
            "Elige una emoción que sientas ahora. Dibuja o escribe en qué parte del cuerpo la notas.",
            5
        ),

        ActivityTask(
            46, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Háblate con amabilidad",
            "Piensa en una dificultad pequeña y di: Esto me cuesta; puedo dar un paso a la vez.",
            5
        ),

        ActivityTask(
            54, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Nota cuatro partes de tu cuerpo",
            "Durante cinco minutos, nota cómo se sienten tus manos, mandíbula, hombros y abdomen. No tienes que cambiar nada.",
            6
        ),

        ActivityTask(
            52, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Yoga consciente suave",
            "Realiza cinco minutos de movimientos suaves que ya conozcas, sincronizando atención con sensaciones y respiración; evita posturas nuevas o dolorosas.",
            5
        ),

        ActivityTask(
            34, "Mindfulness", ActivityDifficulty.MEDIUM,
            "Comida consciente, tres bocados",
            "Elige tres bocados de una comida. Antes de cada uno nota aspecto, olor, textura y sabor; después continúa a tu ritmo habitual.",
            5
        ),

    ActivityTask(
    39, "Mindfulness", ActivityDifficulty.MEDIUM,
    "Estiramiento atento sentado",
    "Haz tres estiramientos suaves y cómodos de cuello, manos y espalda, manteniendo atención en las sensaciones. Detente ante dolor o mareo.",
    5
    ),

    ActivityTask(
    115, "Habilidades blandas", ActivityDifficulty.MEDIUM,
    "Haz un plan para una distracción",
    "Completa: «Si tomo el teléfono mientras estudio, lo dejaré a un lado y volveré a ___». Elige una acción posible.",
    5
    ),

    ActivityTask(
    116, "Habilidades blandas", ActivityDifficulty.MEDIUM,
    "Priorizar con criterios",
    "Elige cuatro tareas y puntúa importancia y plazo de 1 a 3. Selecciona una prioridad y explica el criterio usado.",
    7
    ),

    ActivityTask(
    120, "Habilidades blandas", ActivityDifficulty.MEDIUM,
    "Resuelve un problema en cuatro pasos",
    "Escribe el problema, piensa en tres soluciones y elige una que puedas probar con poco riesgo.",
    8
    ),

    ActivityTask(
    121, "Habilidades blandas", ActivityDifficulty.MEDIUM,
    "Negociar una pausa en equipo",
    "Practica proponer una pausa o cambio de horario en una tarea grupal, incluyendo la necesidad propia y una alternativa que considere al grupo.",
    8
    ),

    ActivityTask(
    124, "Habilidades blandas", ActivityDifficulty.MEDIUM,
    "Planifica una meta de la semana",
    "Elige una meta para esta semana. Anota dos acciones y cuándo harás cada una.",
    8
    ),

    ActivityTask(
    125, "Habilidades blandas", ActivityDifficulty.MEDIUM,
    "Prepara una pausa para conversar",
    "Piensa en una conversación que te preocupe un poco. Anota cómo notarás que necesitas una pausa y qué dirás.",
    6
    ),

    ActivityTask(
    127, "Habilidades blandas", ActivityDifficulty.MEDIUM,
    "Reparte una tarea en equipo",
    "Para una tarea grupal, anota quién hará cada parte y cuándo debe estar lista.",
    8
    ),

    ActivityTask(
    128, "Habilidades blandas", ActivityDifficulty.MEDIUM,
    "Practica decir que no",
    "Usa una situación inventada. Practica rechazar una invitación con una frase clara y amable.",
    5
    ),

    ActivityTask(
    129, "Habilidades blandas", ActivityDifficulty.MEDIUM,
    "Pide lo que necesitas",
    "Piensa en una situación cotidiana y escribe una petición concreta que podrías hacer la próxima vez.",
    7
    ),

    ActivityTask(
    130, "Habilidades blandas", ActivityDifficulty.MEDIUM,
    "Prepara una disculpa",
    "Escribe qué hiciste, cómo pudo afectar a alguien y qué harás para corregirlo.",
    7
    )
    )
}