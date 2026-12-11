package com.mhealt.app.domain.model.mindfulness

import com.mhealt.app.domain.model.mindfulness.DayMoment.MANANA
import com.mhealt.app.domain.model.mindfulness.DayMoment.NOCHE
import com.mhealt.app.domain.model.mindfulness.DayMoment.TARDE
import com.mhealt.app.domain.model.mindfulness.MindfulnessCategory.ESCANEO_CORPORAL
import com.mhealt.app.domain.model.mindfulness.MindfulnessCategory.ESTIRAMIENTOS
import com.mhealt.app.domain.model.mindfulness.MindfulnessCategory.RELAJACION_MUSCULAR
import com.mhealt.app.domain.model.mindfulness.MindfulnessCategory.TAICHI
import com.mhealt.app.domain.model.mindfulness.MindfulnessCategory.TAREAS_HOGAR
import com.mhealt.app.domain.model.mindfulness.MindfulnessCategory.YOGA

/**
 * Las 40 tareas de mindfulness con movimiento ligero, en seis grupos.
 *
 * Cada tarea dice en qué momentos del día conviene sugerirla:
 * - en la mañana, las que despiertan el cuerpo con suavidad (saludo al sol, tai chi, estiramientos de pie);
 * - en la tarde, las que cortan la jornada y sueltan la tensión de estar sentado o con el celular;
 * - en la noche, las más tranquilas (escaneo acostado, relajación progresiva, posturas de descanso).
 *
 * Son ejercicios suaves; las instrucciones piden no forzar y detenerse si algo duele.
 *
 * @since 0.16.0
 */
object MindfulnessCatalog {

    /** Todas las tareas, ordenadas por grupo. */
    val tasks: List<MindfulnessTask> = listOf(

        // ── Escaneo corporal ────────────────────────────────────────────────
        MindfulnessTask(
            1, ESCANEO_CORPORAL, "Escaneo de 3 minutos",
            "Recorre tu cuerpo de los pies a la cabeza, sin cambiar nada.",
            listOf(
                "Siéntate cómodo con la espalda recta y los pies apoyados en el suelo.",
                "Cierra los ojos o baja la mirada y respira hondo tres veces.",
                "Lleva la atención a los pies: nota el contacto con el suelo, la temperatura, el peso.",
                "Sube despacio por piernas, cadera, abdomen, pecho, brazos, cuello y cara.",
                "Si encuentras tensión, solo nótala y deja que la respiración pase por ahí.",
                "Termina con tres respiraciones y abre los ojos."
            ),
            3, setOf(MANANA, TARDE, NOCHE)
        ),
        MindfulnessTask(
            2, ESCANEO_CORPORAL, "Pies en la tierra",
            "Siente tu peso y encuentra tu centro de pie.",
            listOf(
                "Ponte de pie, con los pies separados al ancho de la cadera.",
                "Nota cómo se reparte tu peso entre los dos pies.",
                "Inclínate muy despacio hacia adelante y hacia atrás, sintiendo cómo cambia el apoyo.",
                "Haz lo mismo de lado a lado.",
                "Quédate quieto en el punto donde te sientas más equilibrado y respira ahí."
            ),
            2, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            3, ESCANEO_CORPORAL, "Escaneo antes de dormir",
            "Acostado, suelta cada parte del cuerpo antes de dormir.",
            listOf(
                "Acuéstate boca arriba, con los brazos a los lados y las palmas hacia arriba.",
                "Respira lento y deja que el colchón sostenga todo tu peso.",
                "Recorre con la atención cada parte: dedos de los pies, pies, tobillos, pantorrillas, rodillas…",
                "Al llegar a cada zona, imagina que se vuelve pesada y se afloja.",
                "Sigue por la cadera, la espalda, los hombros, los brazos, el cuello y la cara.",
                "Si te distraes, vuelve sin juzgarte a la última zona que recuerdes."
            ),
            8, setOf(NOCHE)
        ),
        MindfulnessTask(
            4, ESCANEO_CORPORAL, "Manos atentas",
            "Observa tus manos con curiosidad durante dos minutos.",
            listOf(
                "Deja el celular y apoya las manos sobre las piernas, con las palmas hacia arriba.",
                "Nota la temperatura, el hormigueo o el pulso en las palmas y los dedos.",
                "Cierra las manos muy despacio, sintiendo cada dedo al doblarse.",
                "Ábrelas igual de despacio y estira los dedos.",
                "Repite cinco veces, siguiendo el movimiento con toda tu atención."
            ),
            2, setOf(MANANA, TARDE, NOCHE)
        ),
        MindfulnessTask(
            5, ESCANEO_CORPORAL, "Caminata consciente",
            "Camina despacio sintiendo cada paso.",
            listOf(
                "Busca un espacio donde puedas dar unos diez pasos en línea recta.",
                "Camina más lento de lo normal.",
                "Nota cómo se apoya el talón, luego la planta y por último los dedos.",
                "Siente cómo pasa el peso de una pierna a la otra.",
                "Al llegar al final, gira con calma y vuelve.",
                "Si la mente se va, regresa a la sensación de los pies."
            ),
            5, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            6, ESCANEO_CORPORAL, "Busca la tensión",
            "Encuentra dónde guardas la tensión y suéltala con la respiración.",
            listOf(
                "Siéntate o acuéstate y respira hondo dos veces.",
                "Revisa la mandíbula: si está apretada, separa un poco los dientes.",
                "Revisa los hombros: si están subidos, déjalos caer.",
                "Revisa el abdomen: si está tenso, deja que se mueva con la respiración.",
                "Revisa las manos: si están cerradas, ábrelas.",
                "Respira tres veces más imaginando que el aire llega a cada una de esas zonas."
            ),
            4, setOf(TARDE, NOCHE)
        ),

        // ── Yoga ───────────────────────────────────────────────────────────
        MindfulnessTask(
            7, YOGA, "Saludo al sol suave",
            "Una secuencia corta para despertar el cuerpo.",
            listOf(
                "De pie, junta las palmas frente al pecho y respira.",
                "Al inhalar, sube los brazos por los lados hasta arriba.",
                "Al exhalar, inclínate hacia adelante doblando las rodillas lo que necesites.",
                "Al inhalar, sube el pecho a media altura con las manos en las piernas.",
                "Al exhalar, vuelve a inclinarte; al inhalar, sube despacio con los brazos arriba.",
                "Baja las manos al pecho. Repite la secuencia cuatro o cinco veces, sin prisa."
            ),
            5, setOf(MANANA)
        ),
        MindfulnessTask(
            8, YOGA, "Postura de la montaña",
            "Quédate de pie, firme y quieto, respirando.",
            listOf(
                "Párate con los pies juntos o un poco separados y los brazos a los lados.",
                "Reparte el peso por igual entre los pies.",
                "Estira la columna como si un hilo te jalara desde la coronilla.",
                "Relaja los hombros y la cara.",
                "Quédate quieto y respira lento, sintiendo el cuerpo firme como una montaña."
            ),
            2, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            9, YOGA, "Gato y vaca",
            "Mueve la columna al ritmo de la respiración.",
            listOf(
                "Apóyate en manos y rodillas: manos bajo los hombros y rodillas bajo la cadera.",
                "Al inhalar, deja bajar el abdomen y sube la mirada (vaca).",
                "Al exhalar, redondea la espalda y lleva el mentón al pecho (gato).",
                "Sigue alternando despacio, guiado por la respiración.",
                "Haz entre ocho y diez repeticiones y vuelve al centro."
            ),
            3, setOf(MANANA, TARDE, NOCHE)
        ),
        MindfulnessTask(
            10, YOGA, "Postura del niño",
            "Descansa la espalda y la mente con la frente en el suelo.",
            listOf(
                "Arrodíllate y siéntate sobre los talones; separa un poco las rodillas.",
                "Inclínate hacia adelante y apoya la frente en el suelo o en un cojín.",
                "Deja los brazos estirados al frente o junto al cuerpo.",
                "Respira hacia la espalda: siente cómo se abre al inhalar.",
                "Quédate así, soltando un poco más en cada exhalación."
            ),
            3, setOf(TARDE, NOCHE)
        ),
        MindfulnessTask(
            11, YOGA, "Postura del árbol",
            "Busca el equilibrio en un pie con la mirada fija.",
            listOf(
                "De pie, pasa el peso al pie izquierdo.",
                "Apoya la planta del pie derecho en el tobillo o la pantorrilla izquierda (nunca en la rodilla).",
                "Fija la mirada en un punto quieto y junta las manos frente al pecho.",
                "Respira cinco veces; si pierdes el equilibrio, apoya el pie y vuelve a empezar.",
                "Cambia de pierna y repite."
            ),
            3, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            12, YOGA, "Piernas en la pared",
            "Descansa con las piernas en alto para preparar el sueño.",
            listOf(
                "Siéntate de lado junto a una pared.",
                "Gira y acuéstate boca arriba mientras subes las piernas por la pared.",
                "Acerca la cadera a la pared lo que te resulte cómodo.",
                "Deja los brazos a los lados y cierra los ojos.",
                "Respira lento y siente cómo se aflojan las piernas.",
                "Para salir, dobla las rodillas y gira hacia un lado."
            ),
            5, setOf(NOCHE)
        ),
        MindfulnessTask(
            13, YOGA, "Torsión sentado",
            "Gira suave la columna para soltar la espalda.",
            listOf(
                "Siéntate con la espalda recta, en una silla o en el suelo.",
                "Al inhalar, estira la columna hacia arriba.",
                "Al exhalar, gira el tronco hacia la derecha; apoya la mano izquierda en la rodilla derecha.",
                "Respira tres veces en la torsión sin forzar.",
                "Vuelve al centro y repite hacia la izquierda."
            ),
            3, setOf(TARDE, NOCHE)
        ),

        // ── Tai chi ────────────────────────────────────────────────────────
        MindfulnessTask(
            14, TAICHI, "Subir y bajar los brazos",
            "El movimiento de inicio del tai chi, lento y continuo.",
            listOf(
                "De pie, pies al ancho de los hombros y rodillas un poco dobladas.",
                "Al inhalar, sube los brazos al frente hasta la altura de los hombros, con las muñecas sueltas.",
                "Al exhalar, baja las manos despacio hasta la cadera, doblando un poco más las rodillas.",
                "Mantén el movimiento suave, como si movieras las manos dentro del agua.",
                "Repite diez veces."
            ),
            3, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            15, TAICHI, "Separar la crin del caballo",
            "Pasos lentos con los brazos que se abren en diagonal.",
            listOf(
                "De pie con las rodillas sueltas, imagina que sostienes una pelota frente a la cadera.",
                "Da un paso al frente con el pie izquierdo, apoyando primero el talón.",
                "Mientras pasas el peso al frente, sube la mano izquierda en diagonal hasta la altura de los ojos y baja la derecha junto a la cadera.",
                "Junta las manos otra vez como si sostuvieras la pelota.",
                "Repite el paso con el lado derecho.",
                "Sigue alternando, lento y sin pausas, mientras respiras con calma."
            ),
            5, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            16, TAICHI, "Manos como nubes",
            "Las manos dibujan círculos mientras el cuerpo gira.",
            listOf(
                "De pie, pies algo más abiertos que los hombros y rodillas dobladas.",
                "Pon la mano derecha a la altura de la cara y la izquierda a la altura del ombligo.",
                "Gira despacio la cintura hacia la derecha, llevando las manos contigo.",
                "Cambia la posición de las manos (la de arriba baja, la de abajo sube) y gira hacia la izquierda.",
                "Sigue girando de lado a lado, como nubes que pasan, con la mirada siguiendo la mano de arriba."
            ),
            5, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            17, TAICHI, "Abrir y cerrar",
            "Abre el pecho al inhalar y recógelo al exhalar.",
            listOf(
                "De pie o sentado, pon las manos frente al pecho, con las palmas mirándose.",
                "Al inhalar, separa las manos despacio, como si estiraras una banda elástica.",
                "Al exhalar, acércalas sin que se toquen.",
                "Nota la sensación entre las palmas.",
                "Repite doce veces, cada vez más lento."
            ),
            3, setOf(MANANA, TARDE, NOCHE)
        ),
        MindfulnessTask(
            18, TAICHI, "Caminata de tai chi",
            "Pasos muy lentos pasando el peso de un pie al otro.",
            listOf(
                "De pie con las rodillas dobladas y las manos en la cintura.",
                "Pasa todo el peso a la pierna derecha.",
                "Adelanta el pie izquierdo apoyando primero el talón, sin poner peso.",
                "Pasa el peso despacio al pie izquierdo mientras apoyas toda la planta.",
                "Trae el pie derecho junto al izquierdo y repite con el otro lado.",
                "Avanza diez pasos y vuelve, sin perder la lentitud."
            ),
            4, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            19, TAICHI, "Sostener la esfera",
            "Quédate quieto abrazando una esfera imaginaria.",
            listOf(
                "De pie, pies al ancho de los hombros y rodillas un poco dobladas.",
                "Sube los brazos frente al pecho, redondeados, como si abrazaras un árbol o una pelota grande.",
                "Relaja los hombros y deja los dedos separados.",
                "Respira lento por la nariz y quédate quieto.",
                "Si los brazos se cansan, bájalos un poco y sigue respirando."
            ),
            3, setOf(MANANA, TARDE, NOCHE)
        ),

        // ── Estiramientos ──────────────────────────────────────────────────
        MindfulnessTask(
            20, ESTIRAMIENTOS, "Cuello libre",
            "Suelta el cuello después de mirar la pantalla.",
            listOf(
                "Siéntate con la espalda recta y los hombros relajados.",
                "Inclina la cabeza hacia la derecha, acercando la oreja al hombro. Respira tres veces.",
                "Vuelve al centro y repite hacia la izquierda.",
                "Lleva el mentón al pecho y respira tres veces.",
                "Gira la cabeza despacio para mirar sobre cada hombro."
            ),
            2, setOf(MANANA, TARDE, NOCHE)
        ),
        MindfulnessTask(
            21, ESTIRAMIENTOS, "Círculos de hombros",
            "Afloja los hombros con círculos lentos.",
            listOf(
                "De pie o sentado, deja los brazos sueltos.",
                "Sube los hombros hacia las orejas al inhalar.",
                "Llévalos hacia atrás y bájalos al exhalar.",
                "Haz diez círculos hacia atrás y diez hacia adelante.",
                "Termina dejando caer los hombros y sintiendo el espacio en el cuello."
            ),
            2, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            22, ESTIRAMIENTOS, "Muñecas y dedos",
            "Estira las manos cansadas de escribir y deslizar.",
            listOf(
                "Estira el brazo derecho al frente con la palma hacia arriba.",
                "Con la otra mano, lleva suave los dedos hacia abajo. Respira tres veces.",
                "Gira la palma hacia abajo y lleva los dedos hacia ti. Respira tres veces.",
                "Repite con el brazo izquierdo.",
                "Abre y cierra las manos varias veces y sacúdelas suavemente."
            ),
            2, setOf(TARDE, NOCHE)
        ),
        MindfulnessTask(
            23, ESTIRAMIENTOS, "Estiramiento completo",
            "Estírate de pies a manos como al despertar.",
            listOf(
                "De pie, entrelaza los dedos y sube los brazos por encima de la cabeza.",
                "Empuja las palmas hacia el techo y ponte en puntas de pie si puedes.",
                "Respira tres veces sintiendo todo el cuerpo largo.",
                "Inclínate un poco a la derecha y luego a la izquierda.",
                "Baja los brazos despacio y nota la sensación en el cuerpo."
            ),
            3, setOf(MANANA)
        ),
        MindfulnessTask(
            24, ESTIRAMIENTOS, "Flexión hacia adelante",
            "Deja colgar el tronco y suelta la espalda.",
            listOf(
                "De pie, pies al ancho de la cadera y rodillas dobladas.",
                "Al exhalar, inclínate hacia adelante y deja colgar la cabeza y los brazos.",
                "Agarra los codos con las manos y balancéate un poco de lado a lado.",
                "Respira hacia la parte baja de la espalda.",
                "Para subir, dobla más las rodillas y sube vértebra por vértebra, con la cabeza al final."
            ),
            3, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            25, ESTIRAMIENTOS, "Espalda en la silla",
            "Tres estiramientos de espalda sin levantarte.",
            listOf(
                "Siéntate al borde de la silla con los pies apoyados.",
                "Entrelaza las manos al frente y empuja hacia adelante redondeando la espalda. Respira tres veces.",
                "Lleva las manos detrás de la cabeza y abre los codos, mirando un poco hacia arriba. Respira tres veces.",
                "Gira el tronco hacia cada lado, apoyándote en el respaldo.",
                "Vuelve al centro y siéntate derecho un momento."
            ),
            3, setOf(TARDE)
        ),
        MindfulnessTask(
            26, ESTIRAMIENTOS, "Pecho abierto",
            "Abre el pecho en el marco de una puerta.",
            listOf(
                "Párate en el marco de una puerta.",
                "Apoya los antebrazos en los lados del marco, con los codos a la altura de los hombros.",
                "Da un pequeño paso al frente hasta sentir el estiramiento en el pecho.",
                "Respira hondo cinco veces, sin forzar.",
                "Sal despacio y deja caer los brazos."
            ),
            2, setOf(TARDE)
        ),
        MindfulnessTask(
            27, ESTIRAMIENTOS, "Estiramiento lateral",
            "Alarga los costados al ritmo de la respiración.",
            listOf(
                "De pie o sentado, sube el brazo derecho por encima de la cabeza.",
                "Al exhalar, inclínate hacia la izquierda, sintiendo el costado derecho largo.",
                "Respira tres veces hacia las costillas que se abren.",
                "Vuelve al centro y repite con el otro brazo.",
                "Haz dos rondas por lado."
            ),
            2, setOf(MANANA, TARDE, NOCHE)
        ),

        // ── Relajación muscular ────────────────────────────────────────────
        MindfulnessTask(
            28, RELAJACION_MUSCULAR, "Relajación progresiva completa",
            "Tensa y suelta todo el cuerpo, de los pies a la cara.",
            listOf(
                "Acuéstate o siéntate cómodo y cierra los ojos.",
                "Tensa los pies durante cinco segundos y suéltalos de golpe. Nota la diferencia durante diez segundos.",
                "Haz lo mismo con las piernas, los glúteos, el abdomen y las manos.",
                "Sigue con los brazos, los hombros, el cuello y la cara.",
                "Tensa solo lo que puedas sin que duela.",
                "Al final, respira lento y siente todo el cuerpo flojo y pesado."
            ),
            10, setOf(NOCHE)
        ),
        MindfulnessTask(
            29, RELAJACION_MUSCULAR, "Puños y brazos",
            "Suelta la tensión de brazos y manos.",
            listOf(
                "Siéntate con los brazos apoyados en las piernas.",
                "Cierra los puños con fuerza y tensa los antebrazos durante cinco segundos.",
                "Suelta de golpe y nota cómo se relajan durante diez segundos.",
                "Dobla los codos y tensa los bíceps cinco segundos; suelta.",
                "Repite la secuencia tres veces."
            ),
            3, setOf(TARDE, NOCHE)
        ),
        MindfulnessTask(
            30, RELAJACION_MUSCULAR, "Rostro relajado",
            "Afloja la frente, los ojos y la mandíbula.",
            listOf(
                "Cierra los ojos y respira lento.",
                "Sube las cejas y arruga la frente cinco segundos; suelta.",
                "Aprieta los ojos cinco segundos; suelta.",
                "Aprieta los dientes y los labios cinco segundos; suelta y deja la boca entreabierta.",
                "Nota cómo se siente la cara floja y quédate así unas respiraciones."
            ),
            3, setOf(TARDE, NOCHE)
        ),
        MindfulnessTask(
            31, RELAJACION_MUSCULAR, "Hombros que sueltan",
            "Sube los hombros, aguanta y déjalos caer.",
            listOf(
                "Siéntate o párate derecho.",
                "Sube los hombros hacia las orejas tanto como puedas.",
                "Mantén la tensión cinco segundos.",
                "Déjalos caer de golpe con una exhalación larga.",
                "Repite cinco veces y nota cómo bajan cada vez un poco más."
            ),
            2, setOf(TARDE, NOCHE)
        ),
        MindfulnessTask(
            32, RELAJACION_MUSCULAR, "Piernas pesadas",
            "Relaja las piernas antes de dormir.",
            listOf(
                "Acuéstate boca arriba.",
                "Estira las puntas de los pies hacia adelante y tensa las pantorrillas cinco segundos; suelta.",
                "Lleva las puntas hacia ti cinco segundos; suelta.",
                "Aprieta los muslos y las rodillas cinco segundos; suelta.",
                "Imagina que las piernas se hunden en la cama, pesadas y tibias.",
                "Repite dos veces más."
            ),
            4, setOf(NOCHE)
        ),
        MindfulnessTask(
            33, RELAJACION_MUSCULAR, "Cinco zonas",
            "Una versión corta de la relajación progresiva.",
            listOf(
                "Siéntate cómodo y respira hondo.",
                "Tensa y suelta las manos y los brazos.",
                "Tensa y suelta la cara y el cuello.",
                "Tensa y suelta los hombros y la espalda.",
                "Tensa y suelta el abdomen.",
                "Tensa y suelta las piernas y los pies. Cada vez: cinco segundos de tensión y diez de soltar."
            ),
            6, setOf(TARDE, NOCHE)
        ),

        // ── Limpieza y hogar ───────────────────────────────────────────────
        MindfulnessTask(
            34, TAREAS_HOGAR, "Lavar los platos con atención",
            "Lava los platos sintiendo el agua, la espuma y el movimiento.",
            listOf(
                "Deja el celular en otro lugar.",
                "Siente la temperatura del agua en las manos.",
                "Lava cada plato como si fuera el único: mira su forma, nota su peso.",
                "Fíjate en el olor del jabón y el sonido del agua.",
                "Si te distraes pensando en otra cosa, vuelve a las sensaciones de las manos."
            ),
            10, setOf(TARDE, NOCHE)
        ),
        MindfulnessTask(
            35, TAREAS_HOGAR, "Tender la cama",
            "Empieza el día con una tarea pequeña y completa.",
            listOf(
                "Antes de empezar, respira hondo una vez.",
                "Estira las sábanas despacio, sintiendo la tela con las manos.",
                "Acomoda la almohada y la cobija con movimientos lentos.",
                "Usa todo el cuerpo: dobla las rodillas en lugar de la espalda.",
                "Al terminar, mira la cama ordenada y reconoce que ya hiciste algo bueno por ti."
            ),
            3, setOf(MANANA)
        ),
        MindfulnessTask(
            36, TAREAS_HOGAR, "Regar las plantas",
            "Cuida tus plantas con calma, una por una.",
            listOf(
                "Llena la regadera o un vaso, notando el peso que va tomando.",
                "Acércate a cada planta y obsérvala: el color, las hojas nuevas, la tierra.",
                "Riega despacio, mirando cómo el agua entra en la tierra.",
                "Si alguna hoja está seca, quítala con cuidado.",
                "Respira hondo cerca de las plantas antes de seguir con la siguiente."
            ),
            4, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            37, TAREAS_HOGAR, "Barrer con calma",
            "Barre un espacio con movimientos lentos y rítmicos.",
            listOf(
                "Elige un solo espacio: tu cuarto, la cocina o la entrada.",
                "Toma la escoba con las manos relajadas y la espalda derecha.",
                "Barre con movimientos largos y lentos, al ritmo de la respiración.",
                "Nota el sonido de la escoba y cómo se va limpiando el piso.",
                "Termina recogiendo el polvo y mirando el espacio limpio."
            ),
            8, setOf(MANANA, TARDE)
        ),
        MindfulnessTask(
            38, TAREAS_HOGAR, "Doblar la ropa",
            "Dobla cada prenda despacio y con atención.",
            listOf(
                "Pon la ropa limpia sobre la cama.",
                "Toma una prenda y nota su textura, su olor y su color.",
                "Dóblala despacio, alisando con las manos.",
                "Apílala con cuidado antes de tomar la siguiente.",
                "Si te apuras, baja el ritmo y vuelve a sentir la tela."
            ),
            8, setOf(TARDE, NOCHE)
        ),
        MindfulnessTask(
            39, TAREAS_HOGAR, "Ordenar un rincón",
            "Ordena solo un rincón pequeño, sin prisa.",
            listOf(
                "Elige un lugar pequeño: el escritorio, un cajón o la mesa de noche.",
                "Saca todo y limpia la superficie.",
                "Toma cada objeto y decide con calma si se queda, se guarda en otro lugar o se va.",
                "Vuelve a poner lo que se queda, de forma ordenada.",
                "Mira el resultado y respira hondo."
            ),
            6, setOf(TARDE)
        ),
        MindfulnessTask(
            40, TAREAS_HOGAR, "Preparar una bebida caliente",
            "Prepara un té, aromática o café prestando atención a cada paso.",
            listOf(
                "Pon el agua a calentar y escucha cómo va cambiando el sonido.",
                "Prepara la taza y nota los colores y olores de lo que vas a tomar.",
                "Sirve despacio y mira el vapor.",
                "Sostén la taza con las dos manos y siente el calor.",
                "Toma los primeros sorbos sin hacer nada más, notando el sabor."
            ),
            5, setOf(MANANA, TARDE, NOCHE)
        )
    )

    /**
     * Tarea con ese id.
     *
     * @param id id de la tarea.
     * @return la tarea, o `null` si no existe.
     */
    fun byId(id: Int): MindfulnessTask? = tasks.firstOrNull { it.id == id }

    /**
     * Tareas de un grupo, en el orden del catálogo.
     *
     * @param category grupo buscado.
     */
    fun byCategory(category: MindfulnessCategory): List<MindfulnessTask> =
        tasks.filter { it.category == category }

    /**
     * Tareas que conviene sugerir en un momento del día.
     *
     * @param moment momento del día.
     */
    fun forMoment(moment: DayMoment): List<MindfulnessTask> =
        tasks.filter { moment in it.moments }
}
