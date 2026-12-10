package com.mhealt.app.domain.model.nmpq

/**
 * Dimensiones (bloques) del NMP-Q.
 *
 * @property block número del bloque en el cuestionario (1 a 4).
 * @property title título corto que se muestra sobre el bloque.
 * @property scoreName nombre de la dimensión en la hoja de puntuación.
 * @since 0.10.0
 */
enum class NmpqDimension(val block: Int, val title: String, val scoreName: String) {
    /** No poder acceder a la información (ítems 1 a 4). */
    INFORMACION(1, "Información", "No poder acceder a la información"),
    /** Renunciar a la comodidad (ítems 5 a 9). */
    COMODIDAD(2, "Comodidad", "Renunciar a la comodidad"),
    /** No poder comunicarse (ítems 10 a 15). */
    COMUNICACION(3, "Comunicación", "No poder comunicarse"),
    /** Perder la conectividad (ítems 16 a 20). */
    CONECTIVIDAD(4, "Conectividad", "Perder la conectividad")
}

/**
 * Ítem del NMP-Q.
 *
 * @property number número del ítem (1 a 20); su respuesta va en la posición `number - 1`.
 * @property text enunciado que ve el usuario.
 * @property dimension dimensión a la que suma el ítem.
 * @since 0.10.0
 */
data class NmpqQuestion(
    val number: Int,
    val text: String,
    val dimension: NmpqDimension
)

/**
 * Ítems del Cuestionario de Nomofobia (NMP-Q), versión en español
 * (González-Cabrera et al., 2017; León-Mejía, 2021), tal como aparecen en
 * el instrumento de Equilibria. Escala de 1 (totalmente en desacuerdo)
 * a 7 (totalmente de acuerdo).
 *
 * @since 0.10.0
 */
object NmpqCatalog {

    /** Valor mínimo de la escala (totalmente en desacuerdo). */
    const val MIN_VALUE = 1
    /** Valor máximo de la escala (totalmente de acuerdo). */
    const val MAX_VALUE = 7
    /** Texto de ayuda con el significado de la escala. */
    const val SCALE_HINT =
        "1 = Totalmente en desacuerdo · 4 = Ni de acuerdo ni en desacuerdo · 7 = Totalmente de acuerdo"

    /** Presentación del cuestionario: duración y confidencialidad. */
    const val INTRO =
        "Este cuestionario trata sobre tu relación con el celular. " +
                "Toma unos 3 a 4 minutos. No hay respuestas correctas ni incorrectas: responde según lo que " +
                "sientes normalmente. Tus respuestas son confidenciales y solo se usan como se explica en " +
                "los términos y la privacidad."

    /** Los 20 ítems en orden, agrupados por bloque. */
    val questions: List<NmpqQuestion> = listOf(
        // Bloque 1 · Información
        NmpqQuestion(1, "Me sentiría incómodo(a) sin acceso constante a la información a través de mi smartphone", NmpqDimension.INFORMACION),
        NmpqQuestion(2, "Me sentiría irritado(a) si no pudiese buscar información en mi smartphone cuando quisiera", NmpqDimension.INFORMACION),
        NmpqQuestion(3, "Estaría nervioso(a) si no pudiese obtener noticias (p. ej., eventos, el tiempo, etc.) en mi smartphone", NmpqDimension.INFORMACION),
        NmpqQuestion(4, "Estaría irritado(a) si no pudiese usar mi smartphone y sus capacidades cuando quisiera", NmpqDimension.INFORMACION),

        // Bloque 2 · Comodidad
        NmpqQuestion(5, "Me asustaría quedarme sin batería en mi smartphone", NmpqDimension.COMODIDAD),
        NmpqQuestion(6, "Entraría en pánico si me quedase sin saldo o sobrepasase mi límite mensual de datos", NmpqDimension.COMODIDAD),
        NmpqQuestion(7, "Si me quedase sin señal de cobertura de datos o no pudiera conectarme al wifi, comprobaría constantemente si tengo señal o pudiera encontrar una red de wifi", NmpqDimension.COMODIDAD),
        NmpqQuestion(8, "Si no pudiese usar mi smartphone, tendría miedo a quedarme tirado en algún lugar", NmpqDimension.COMODIDAD),
        NmpqQuestion(9, "Si estuviese un rato sin poder comprobar mi smartphone, tendría deseos de poder mirarlo", NmpqDimension.COMODIDAD),

        // Bloque 3 · Comunicación
        NmpqQuestion(10, "Sentiría ansiedad si no pudiese comunicarme instantáneamente con mi familia y amigos", NmpqDimension.COMUNICACION),
        NmpqQuestion(11, "Estaría preocupado(a) porque mi familia y amigos no podrían contactar conmigo", NmpqDimension.COMUNICACION),
        NmpqQuestion(12, "Estaría nervioso(a) porque no podría recibir mensajes de texto y llamadas", NmpqDimension.COMUNICACION),
        NmpqQuestion(13, "Sentiría ansiedad porque no podría mantener el contacto con mi familia y amigos", NmpqDimension.COMUNICACION),
        NmpqQuestion(14, "Estaría nervioso(a) porque no podría saber si alguien había intentado contactar conmigo", NmpqDimension.COMUNICACION),
        NmpqQuestion(15, "Sentiría ansiedad porque se hubiese roto mi contacto continuo con mi familia y amigos", NmpqDimension.COMUNICACION),

        // Bloque 4 · Conectividad
        NmpqQuestion(16, "Estaría nervioso(a) porque estaría desconectado(a) de mi identidad en línea", NmpqDimension.CONECTIVIDAD),
        NmpqQuestion(17, "Estaría incómodo(a) porque no podría estar al día con las redes sociales y redes en línea", NmpqDimension.CONECTIVIDAD),
        NmpqQuestion(18, "Sentiría torpeza porque no podría comprobar mis notificaciones de actualizaciones de mis contactos y redes en línea", NmpqDimension.CONECTIVIDAD),
        NmpqQuestion(19, "Sentiría ansiedad porque no podría comprobar mi correo electrónico", NmpqDimension.CONECTIVIDAD),
        NmpqQuestion(20, "Me sentiría raro(a) porque no sabría qué hacer", NmpqDimension.CONECTIVIDAD)
    )

    /** Cantidad de ítems del cuestionario (20). */
    val totalQuestions: Int
        get() = questions.size

    /**
     * Ítems de una dimensión.
     *
     * @param dimension dimensión buscada.
     * @return ítems de esa dimensión, en orden.
     */
    fun questionsOf(dimension: NmpqDimension): List<NmpqQuestion> =
        questions.filter { it.dimension == dimension }
}