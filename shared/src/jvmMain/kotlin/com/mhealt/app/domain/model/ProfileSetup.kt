package com.mhealt.app.domain.model

import com.mhealt.app.domain.model.nmpq.Demographics

/**
 * Datos que el usuario llena al configurar su cuenta, justo después de
 * iniciar sesión por primera vez.
 *
 * Se guardan en `users/{uid}` (campos `preferredName`, `age`, `sex`,
 * `program` y `setupCompletedAt`). La edad, el sexo y el programa se
 * reutilizan en el NMP-Q inicial para no volver a preguntarlos. El límite
 * diario también se elige en esa pantalla. El sonido de los avisos se
 * elige en Perfil → Ajustes de la app.
 *
 * @property preferredName nombre con el que quiere que la app lo llame.
 * @property age edad en años, de [Demographics.MIN_AGE] a [Demographics.MAX_AGE].
 * @property program programa académico que estudia.
 * @property sex una de [Demographics.SEX_OPTIONS], o `null` en cuentas que llenaron sus datos
 *   antes de que se pidiera aquí.
 * @since 0.13.0
 */
data class ProfileSetup(
    val preferredName: String,
    val age: Int,
    val program: String,
    val sex: String? = null
) {
    /** Reglas de los datos iniciales. */
    companion object {
        /** Largo mínimo del nombre. */
        const val NAME_MIN_LENGTH = 2
        /** Largo máximo del nombre. */
        const val NAME_MAX_LENGTH = 30
        /** Largo mínimo del programa. */
        const val PROGRAM_MIN_LENGTH = 3
        /** Largo máximo del programa. */
        const val PROGRAM_MAX_LENGTH = 60

        /**
         * Revisa los datos y devuelve el primer problema encontrado.
         *
         * @return el mensaje para mostrar, o `null` si todo está bien.
         */
        fun validate(preferredName: String, age: Int?, program: String, sex: String?): String? = when {
            preferredName.trim().length !in NAME_MIN_LENGTH..NAME_MAX_LENGTH ->
                "Escribe tu nombre (de $NAME_MIN_LENGTH a $NAME_MAX_LENGTH letras)."
            !preferredName.trim().all { it.isLetter() || it == ' ' } ->
                "El nombre solo puede tener letras y espacios."
            age == null || age !in Demographics.MIN_AGE..Demographics.MAX_AGE ->
                "Equilibria es para personas de ${Demographics.MIN_AGE} a ${Demographics.MAX_AGE} años."
            sex !in Demographics.SEX_OPTIONS ->
                "Elige una opción de sexo."
            program.trim().length !in PROGRAM_MIN_LENGTH..PROGRAM_MAX_LENGTH ->
                "Escribe qué estudias (por ejemplo, Diseño gráfico)."
            else -> null
        }
    }
}
