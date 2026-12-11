package com.mhealt.app.domain.model.mindfulness

/**
 * Grupos de tareas de mindfulness con movimiento ligero.
 *
 * @property label nombre que ve el usuario.
 * @property description de qué trata el grupo.
 * @since 0.16.0
 */
enum class MindfulnessCategory(val label: String, val description: String) {
    /** Recorrer el cuerpo con la atención, sin cambiar nada. */
    ESCANEO_CORPORAL("Escaneo corporal", "Recorre tu cuerpo con la atención y nota cómo está."),

    /** Posturas suaves de yoga. */
    YOGA("Yoga", "Posturas suaves para moverte y respirar con calma."),

    /** Movimientos lentos y continuos de tai chi. */
    TAICHI("Tai chi", "Movimientos lentos y continuos que unen cuerpo y respiración."),

    /** Estiramientos para soltar el cuerpo después de usar el celular. */
    ESTIRAMIENTOS("Estiramientos", "Suelta cuello, hombros, espalda y manos."),

    /** Tensar y soltar grupos de músculos (relajación progresiva). */
    RELAJACION_MUSCULAR("Relajación muscular", "Tensa y suelta los músculos para bajar la tensión."),

    /** Tareas del hogar hechas con atención plena. */
    TAREAS_HOGAR("Limpieza y hogar", "Convierte una tarea de la casa en un momento de atención plena.")
}
