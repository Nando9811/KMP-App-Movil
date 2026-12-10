package com.mhealt.app.domain.model.consent

/**
 * Tarjeta del resumen del consentimiento.
 *
 * @property title título corto, por ejemplo "Qué datos usamos".
 * @property text explicación en una o dos frases.
 * @since 0.12.0
 */
data class ConsentCard(
    val title: String,
    val text: String
)

/**
 * Sección del documento completo del consentimiento.
 *
 * @property title título numerado, por ejemplo "5. Datos que se recogen".
 * @property paragraphs párrafos de la sección.
 * @property bullets lista de puntos que va después de los párrafos; puede estar vacía.
 * @property closing párrafo que va después de la lista, o `null`.
 * @since 0.12.0
 */
data class ConsentSection(
    val title: String,
    val paragraphs: List<String> = emptyList(),
    val bullets: List<String> = emptyList(),
    val closing: String? = null
)

/**
 * Texto de los términos de uso y la autorización de tratamiento de datos.
 *
 * Si se cambia cualquier texto que afecte lo que la persona autoriza, hay que
 * subir [VERSION]: así la app vuelve a pedir la aceptación a todos.
 * [CONTACT] es un valor de ejemplo: cámbialo antes de publicar la app.
 *
 * @since 0.12.0
 */
object ConsentDocument {

    /**
     * Versión del texto. Se guarda junto con la aceptación.
     *
     * 2.0: texto general de términos y privacidad.
     * 2.1: versión de prueba; los datos se guardan solo en el celular.
     */
    const val VERSION = "2.1"

    /** Correo de contacto que se muestra en el resumen y en el documento. */
    const val CONTACT = "contacto@ejemplo.com"

    /** Título del documento completo. */
    const val TITLE = "Términos y privacidad"

    /** Título de la pantalla de resumen. */
    const val SUMMARY_TITLE = "Antes de empezar"

    /** Texto bajo el título del resumen. */
    const val SUMMARY_INTRO =
        "Lee lo más importante sobre tus datos y decide si quieres usar Equilibria."

    /** Tarjetas del resumen, en orden. */
    val summaryCards = listOf(
        ConsentCard(
            "Para qué sirve",
            "Equilibria te ayuda a usar menos el celular con avisos de vibración y " +
                    "sonido, tareas, pausas y una mascota que refleja tu uso."
        ),
        ConsentCard(
            "Qué datos usamos",
            "El nombre con el que quieres que te llamemos, " +
                    "tu edad, sexo y qué estudias, tu tiempo de uso total y por tipo de app " +
                    "(sin nombres de apps), los encendidos de pantalla, cómo recibes y " +
                    "respondes a los avisos, tu configuración, tus respuestas del NMP-Q " +
                    "y tu progreso. Esta es una versión de prueba: todo se guarda solo en este celular."
        ),
        ConsentCard(
            "Quién los ve",
            "Nadie más: en esta versión de prueba no se envía nada a ningún servidor."
        ),
        ConsentCard(
            "Puedes darte de baja",
            "Cuando quieras, desde Perfil. Decides si borramos tus datos o los conservamos."
        ),
        ConsentCard(
            "Dudas",
            CONTACT
        )
    )

    /** Casillas que hay que marcar para aceptar, en orden. */
    val checkboxes = listOf(
        "Tengo entre 18 y 26 años.",
        "Leí la información y acepto los términos de uso.",
        "Autorizo el uso de mis datos, incluidas mis respuestas del NMP-Q, " +
                "como se explica arriba."
    )

    /** Secciones del documento completo, en orden. */
    val sections = listOf(
        ConsentSection(
            "1. Qué es Equilibria",
            paragraphs = listOf(
                "Equilibria es una aplicación de bienestar digital que ayuda a regular el " +
                        "uso del smartphone con avisos de vibración y sonido, tareas, pausas " +
                        "saludables y una mascota virtual."
            )
        ),
        ConsentSection(
            "2. Quién puede usarla",
            paragraphs = listOf("Personas entre 18 y 26 años.")
        ),
        ConsentSection(
            "3. Datos que se recogen",
            paragraphs = listOf("Se guardan en tu celular los siguientes datos:"),
            bullets = listOf(
                "El nombre con el que quieres que te llamemos, tu edad, tu sexo " +
                        "(masculino, femenino, otro o prefiero no decirlo) y qué estudias, " +
                        "que indicas al configurar tu cuenta.",
                "Respuestas y puntaje del cuestionario NMP-Q.",
                "Tiempo de uso diario del celular y veces que enciendes la pantalla.",
                "Tiempo de uso por tipo de aplicación (redes sociales, mensajería, video, " +
                        "música, juegos, navegador y otras), sin los nombres de las apps.",
                "Tiempo de uso y aperturas de Equilibria.",
                "Avisos de la app: cuántos recibes de cada tipo, si sonaron o vibraron, si " +
                        "el modo silencio los calló, si los abriste y cuántos minutos usaste " +
                        "otras apps en los 15 minutos siguientes.",
                "Tu configuración (sonido, volumen, vibración, avisos del límite, intervenciones, " +
                        "recordatorios, límite diario y modo concentración) y la hora de cada " +
                        "cambio.",
                "Tareas que empiezas y cancelas, y cuánto duraron antes de cancelarlas.",
                "Puntos, actividades, insignias, rachas y retos dentro de la app.",
                "Versión de Equilibria y de Android de tu celular."
            ),
            closing = "En esta versión de prueba ningún dato sale de tu celular: no hay " +
                    "servidor ni cuenta en línea. La app no accede a tus contactos, tus " +
                    "llamadas ni tu ubicación."
        ),
        ConsentSection(
            "4. Para qué se usan",
            paragraphs = listOf(
                "Solo para que la app funcione: medir tu uso, mostrar tu progreso y guardar " +
                        "tu configuración."
            )
        ),
        ConsentSection(
            "5. Dónde se guardan y quién accede",
            paragraphs = listOf(
                "Los datos se guardan en un archivo privado de la app dentro de tu celular. " +
                        "Nadie más tiene acceso a ellos."
            )
        ),
        ConsentSection(
            "6. Tiempo de conservación",
            paragraphs = listOf(
                "Los datos se conservan mientras la app esté instalada. Al darte de baja " +
                        "puedes borrarlos, y al desinstalar la app se borran todos."
            )
        ),
        ConsentSection(
            "7. Privacidad",
            paragraphs = listOf(
                "La app solo observa estadísticas de uso que Android ya registra y no " +
                        "modifica tu celular ni otras aplicaciones (salvo el modo \"No " +
                        "molestar\" durante las tareas, si tú lo activas). Para proteger tu " +
                        "privacidad no se guardan los nombres de las aplicaciones, solo el " +
                        "tiempo por tipo de app."
            )
        ),
        ConsentSection(
            "8. Baja y eliminación de datos",
            paragraphs = listOf(
                "Puedes darte de baja en cualquier momento desde Perfil → Darme de baja. " +
                        "Al hacerlo, la app deja de recoger datos. Los datos recogidos hasta " +
                        "ese momento se conservan, salvo que elijas borrarlos en la misma opción."
            )
        ),
        ConsentSection(
            "9. Tus derechos",
            paragraphs = listOf(
                "Puedes conocer, actualizar, corregir y eliminar tus datos, y revocar esta " +
                        "autorización en cualquier momento. Las respuestas del NMP-Q se " +
                        "relacionan con tu bienestar y se consideran datos sensibles, así que " +
                        "no estás obligado a entregarlas."
            )
        ),
        ConsentSection(
            "10. Contacto",
            bullets = listOf(CONTACT)
        ),
        ConsentSection(
            "11. Declaración",
            paragraphs = listOf(
                "Al marcar las casillas y tocar \"Acepto y continúo\", declaras que tienes " +
                        "entre 18 y 26 años; que leíste y entendiste esta información y " +
                        "aceptas los términos de uso; y que autorizas el tratamiento de tus " +
                        "datos personales, incluidos los sensibles, en los términos aquí descritos."
            )
        )
    )
}
