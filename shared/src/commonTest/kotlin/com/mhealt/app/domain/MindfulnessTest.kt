package com.mhealt.app.domain

import com.mhealt.app.domain.model.mindfulness.DayMoment
import com.mhealt.app.domain.model.mindfulness.MindfulnessCatalog
import com.mhealt.app.domain.model.mindfulness.MindfulnessCategory
import com.mhealt.app.domain.usecase.MindfulnessReminderRules
import com.mhealt.app.domain.usecase.SuggestMindfulnessTaskUseCase
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class MindfulnessTest {

    @Test
    fun catalogoTiene40TareasSinIdsRepetidos() {
        val tasks = MindfulnessCatalog.tasks
        assertEquals(40, tasks.size)
        assertEquals(40, tasks.map { it.id }.toSet().size)
    }

    @Test
    fun cadaGrupoYCadaMomentoTienenTareas() {
        MindfulnessCategory.entries.forEach {
            assertTrue(MindfulnessCatalog.byCategory(it).size >= 5, "Pocas tareas en $it")
        }
        DayMoment.entries.forEach {
            assertTrue(MindfulnessCatalog.forMoment(it).size >= 15, "Pocas tareas en $it")
        }
    }

    @Test
    fun cadaTareaTienePasosDuracionYMomento() {
        MindfulnessCatalog.tasks.forEach {
            assertTrue(it.steps.size >= 3, "Tarea ${it.id} sin pasos")
            assertTrue(it.durationMinutes in 1..15, "Tarea ${it.id} con duración rara")
            assertTrue(it.moments.isNotEmpty(), "Tarea ${it.id} sin momento")
        }
    }

    @Test
    fun momentoSegunLaHora() {
        assertEquals(DayMoment.MANANA, DayMoment.fromHour(7))
        assertEquals(DayMoment.TARDE, DayMoment.fromHour(15))
        assertEquals(DayMoment.NOCHE, DayMoment.fromHour(21))
        assertEquals(DayMoment.NOCHE, DayMoment.fromHour(2))
    }

    @Test
    fun laSugerenciaRespetaElMomentoYNoRepite() {
        val suggest = SuggestMindfulnessTaskUseCase(random = Random(7))
        repeat(200) {
            val hour = it % 24
            val task = suggest(hour, excludeId = 9)!!
            assertTrue(DayMoment.fromHour(hour) in task.moments)
            assertNotEquals(9, task.id)
        }
    }

    @Test
    fun lasTareasDeDormirSoloSalenDeNoche() {
        val suggest = SuggestMindfulnessTaskUseCase(random = Random(1))
        repeat(300) { assertNotEquals(3, suggest(9)!!.id) }
    }

    @Test
    fun recordatorioSoloEnHorarioYConIntervalo() {
        val hora = 60 * 60_000L
        assertTrue(MindfulnessReminderRules.isDue(3 * hora, 10, 0, 120))
        assertFalse(MindfulnessReminderRules.isDue(hora, 10, 0, 120))
        assertFalse(MindfulnessReminderRules.isDue(5 * hora, 23, 0, 30))
        assertFalse(MindfulnessReminderRules.isDue(5 * hora, 6, 0, 30))
    }
}
