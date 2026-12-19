/*
 * Copyright 2026 The OrdoIA Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.jorgevieirah.ordoia.data.repository

import android.app.Application
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.domain.model.Priority
import io.github.jorgevieirah.ordoia.domain.model.Recurrence
import io.github.jorgevieirah.ordoia.domain.model.TaskDraft
import java.time.DayOfWeek.MONDAY
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TaskRepositoryTest {

    private lateinit var db: OrdoDatabase
    private lateinit var clock: TestClock
    private lateinit var tasks: RoomTaskRepository
    private lateinit var lists: RoomListRepository

    private val today = LocalDate.parse("2026-12-19")

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        clock = TestClock.saturdayMorning()
        tasks = RoomTaskRepository(db, RoomTagRepository(db, clock), clock)
        lists = RoomListRepository(db, clock)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun captura_sem_lista_vai_para_a_caixa_de_entrada() = runTest {
        val id = tasks.capture("  Ler artigo da IC  ")

        val inbox = tasks.observeInbox().first()
        assertEquals(listOf(id), inbox.map { it.id })
        assertEquals("Ler artigo da IC", inbox.single().title)
        assertNull(inbox.single().dueDate)
    }

    @Test(expected = IllegalArgumentException::class)
    fun titulo_vazio_nao_e_salvo() = runTest {
        tasks.capture("   ")
    }

    @Test
    fun caixa_de_entrada_inclui_tarefa_sem_lista_com_prazo_e_sai_ao_ganhar_lista() = runTest {
        val listId = lists.create("Trabalho", 0)
        val id = tasks.capture("Relatório", dueDate = today)
        assertEquals(1, tasks.observeInbox().first().size)

        tasks.update(id, TaskDraft(title = "Relatório", listId = listId, dueDate = today))

        assertTrue(tasks.observeInbox().first().isEmpty())
        assertEquals(listOf(id), tasks.observeByList(listId).first().map { it.id })
    }

    @Test
    fun hoje_mostra_atrasadas_primeiro_e_ordena_por_prioridade() = runTest {
        val baixa = tasks.capture("Baixa hoje", dueDate = today)
        val alta = tasks.capture("Alta hoje", dueDate = today)
        val atrasada = tasks.capture("Atrasada", dueDate = today.minusDays(2))
        tasks.capture("Amanhã", dueDate = today.plusDays(1))
        tasks.capture("Sem prazo")
        tasks.update(baixa, TaskDraft("Baixa hoje", dueDate = today, priority = Priority.LOW))
        tasks.update(alta, TaskDraft("Alta hoje", dueDate = today, priority = Priority.HIGH))

        val hoje = tasks.observeToday(today).first()

        assertEquals(listOf(atrasada), hoje.overdue.map { it.id })
        assertEquals(listOf(alta, baixa), hoje.today.map { it.id })
        assertEquals(3, hoje.remainingCount)
        assertEquals(0, hoje.doneCount)
    }

    @Test
    fun concluir_atualiza_o_contador_e_desfazer_reabre() = runTest {
        val id = tasks.capture("Pagar boleto", dueDate = today)

        tasks.complete(id)
        var hoje = tasks.observeToday(today).first()
        assertEquals(1, hoje.doneCount)
        assertEquals(0, hoje.remainingCount)

        tasks.reopen(id)
        hoje = tasks.observeToday(today).first()
        assertEquals(0, hoje.doneCount)
        assertEquals(1, hoje.remainingCount)
    }

    @Test
    fun lista_arquivada_some_de_hoje_e_proximos_dias() = runTest {
        val listId = lists.create("Projeto encerrado", 0)
        tasks.capture("Tarefa velha", listId = listId, dueDate = today)
        tasks.capture("Tarefa futura", listId = listId, dueDate = today.plusDays(2))

        lists.archive(listId)

        assertTrue(tasks.observeToday(today).first().today.isEmpty())
        assertTrue(tasks.observeUpcoming(today.plusDays(1)).first().all { it.tasks.isEmpty() })
        lists.unarchive(listId)
        assertEquals(1, tasks.observeToday(today).first().today.size)
    }

    @Test
    fun proximos_dias_traz_7_dias_com_dias_vazios() = runTest {
        val amanha = today.plusDays(1)
        val id = tasks.capture("Entrega", dueDate = today.plusDays(3))
        tasks.capture("Fora da janela", dueDate = today.plusDays(8))

        val dias = tasks.observeUpcoming(amanha).first()

        assertEquals(7, dias.size)
        assertEquals(amanha, dias.first().date)
        assertEquals(today.plusDays(7), dias.last().date)
        assertEquals(listOf(id), dias[2].tasks.map { it.id })
        assertEquals(1, dias.sumOf { it.tasks.size })
    }

    @Test
    fun adiar_para_amanha_tira_de_hoje() = runTest {
        val id = tasks.capture("Atrasada", dueDate = today.minusDays(1))

        tasks.postponeToTomorrow(id)

        assertTrue(tasks.observeToday(today).first().overdue.isEmpty())
        assertEquals(listOf(id), tasks.observeUpcoming(today.plusDays(1)).first().first().tasks.map { it.id })
    }

    @Test
    fun concluir_repetida_cria_a_proxima_com_lista_etiquetas_notas_e_subtarefas() = runTest {
        val listId = lists.create("Faculdade (IC)", 0)
        // 2026-12-21 é segunda-feira.
        val segunda = LocalDate.parse("2026-12-21")
        val id = tasks.capture("Reunião da IC", listId = listId, dueDate = segunda)
        tasks.update(
            id,
            TaskDraft(
                title = "Reunião da IC",
                notes = "Levar slides",
                listId = listId,
                dueDate = segunda,
                priority = Priority.HIGH,
                recurrence = Recurrence.weekly(MONDAY),
            ),
        )
        tasks.addTag(id, "#reunião")
        val sub = tasks.addSubtask(id, "Preparar pauta")
        tasks.setSubtaskDone(sub, true)

        val result = tasks.complete(id)

        val next = requireNotNull(result.nextOccurrence)
        assertEquals(LocalDate.parse("2026-12-28"), next.dueDate)
        assertFalse(next.needsReschedule)
        val detail = tasks.observeTask(next.taskId).first()!!
        assertEquals(listId, detail.listId)
        assertEquals(Priority.HIGH, detail.priority)
        assertEquals("Levar slides", detail.notes)
        assertEquals(listOf("reunião"), detail.tags.map { it.name })
        assertEquals(listOf("Preparar pauta"), detail.subtasks.map { it.title })
        assertFalse(detail.subtasks.single().isDone)
        assertNull(detail.completedAt)
    }

    @Test
    fun desfazer_conclusao_apaga_a_proxima_ocorrencia_sem_duplicar() = runTest {
        val id = tasks.capture("Beber água", dueDate = today)
        tasks.update(id, TaskDraft("Beber água", dueDate = today, recurrence = Recurrence.DAILY))

        val next = tasks.complete(id).nextOccurrence!!
        tasks.reopen(id)

        assertNull(tasks.observeTask(next.taskId).first())
        assertTrue(tasks.observeUpcoming(today.plusDays(1)).first().all { it.tasks.isEmpty() })
        // Concluir de novo cria uma só.
        tasks.complete(id)
        assertEquals(1, tasks.observeUpcoming(today.plusDays(1)).first().sumOf { it.tasks.size })
    }

    @Test
    fun repetida_concluida_com_atraso_pede_para_redefinir_o_prazo() = runTest {
        // Prazo segunda 14/12; concluída no sábado 19/12.
        val segundaPassada = LocalDate.parse("2026-12-14")
        val id = tasks.capture("Relatório semanal", dueDate = segundaPassada)
        tasks.update(id, TaskDraft("Relatório semanal", dueDate = segundaPassada, recurrence = Recurrence.weekly(MONDAY)))

        val next = tasks.complete(id).nextOccurrence!!

        assertEquals(LocalDate.parse("2026-12-14").plusWeeks(1), next.dueDate)
        assertTrue(next.needsReschedule)
        assertEquals(LocalDate.parse("2026-12-21"), next.suggestedDate)
    }

    @Test(expected = IllegalArgumentException::class)
    fun repeticao_sem_prazo_e_recusada() = runTest {
        val id = tasks.capture("Sem prazo")
        tasks.update(id, TaskDraft("Sem prazo", recurrence = Recurrence.DAILY))
    }

    @Test
    fun concluir_com_subtarefas_abertas_pode_concluir_todas() = runTest {
        val id = tasks.capture("Escrever relatório da IC")
        tasks.addSubtask(id, "Introdução")
        tasks.addSubtask(id, "Resultados")
        assertTrue(tasks.observeTask(id).first()!!.hasOpenSubtasks)

        tasks.complete(id, completeSubtasks = true)

        val detail = tasks.observeTask(id).first()!!
        assertNotNull(detail.completedAt)
        assertFalse(detail.hasOpenSubtasks)
    }

    @Test
    fun subtarefas_mostram_progresso_e_podem_ser_reordenadas() = runTest {
        val id = tasks.capture("Projeto")
        val a = tasks.addSubtask(id, "A")
        val b = tasks.addSubtask(id, "B")
        val c = tasks.addSubtask(id, "C")
        tasks.setSubtaskDone(b, true)

        tasks.reorderSubtasks(id, listOf(c, a, b))

        val item = tasks.observeInbox().first().single()
        assertEquals(1, item.subtasksDone)
        assertEquals(3, item.subtasksTotal)
        assertEquals(listOf("C", "A", "B"), tasks.observeTask(id).first()!!.subtasks.map { it.title })
    }

    @Test
    fun excluir_some_de_todas_as_telas_e_desfazer_traz_de_volta() = runTest {
        val id = tasks.capture("Engano", dueDate = today)

        tasks.delete(id)
        assertTrue(tasks.observeInbox().first().isEmpty())
        assertTrue(tasks.observeToday(today).first().today.isEmpty())
        assertNull(tasks.observeTask(id).first())

        tasks.undoDelete(id)
        assertEquals(listOf(id), tasks.observeInbox().first().map { it.id })
    }

    @Test
    fun excluidas_ha_mais_de_30_dias_sao_apagadas_de_vez() = runTest {
        val velha = tasks.capture("Velha")
        tasks.delete(velha)
        clock.advance(Duration.ofDays(31))
        val recente = tasks.capture("Recente")
        tasks.delete(recente)

        assertEquals(1, tasks.purgeDeleted())
        assertNull(db.taskDao().getById(velha))
        assertNotNull(db.taskDao().getById(recente))
    }

    @Test
    fun etiqueta_e_reaproveitada_sem_diferenca_de_maiusculas() = runTest {
        val a = tasks.capture("Ler capítulo")
        val b = tasks.capture("Ler artigo")
        val tag = tasks.addTag(a, "#Leitura")
        val same = tasks.addTag(b, "leitura")

        assertEquals(tag.id, same.id)
        assertEquals(setOf(a, b), tasks.observeByTag(tag.id).first().map { it.id }.toSet())

        tasks.removeTag(a, tag.id)
        assertEquals(listOf(b), tasks.observeByTag(tag.id).first().map { it.id })
    }
}
