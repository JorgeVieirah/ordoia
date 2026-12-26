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
package io.github.jorgevieirah.ordoia.ui.task

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.data.repository.TestClock
import io.github.jorgevieirah.ordoia.data.repository.inMemoryDatabase
import io.github.jorgevieirah.ordoia.domain.model.RecurrenceType
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TaskDetailViewModelTest {

    private lateinit var db: OrdoDatabase
    private lateinit var clock: TestClock
    private lateinit var tags: RoomTagRepository
    private lateinit var tasks: RoomTaskRepository
    private lateinit var lists: RoomListRepository
    private val sabado = LocalDate.parse("2026-12-19")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        clock = TestClock.saturdayMorning()
        tags = RoomTagRepository(db, clock)
        tasks = RoomTaskRepository(db, tags, clock)
        lists = RoomListRepository(db, clock)
    }

    // ViewModels criados no teste; o escopo deles é cancelado antes de fechar o banco
    // e devolver o Dispatchers.Main, senão um salvamento atrasado ainda pode rodar.
    private val created = mutableListOf<TaskDetailViewModel>()

    @After
    fun tearDown() {
        created.forEach { it.viewModelScope.cancel() }
        db.close()
        Dispatchers.resetMain()
    }

    private fun viewModel(id: String) =
        TaskDetailViewModel(SavedStateHandle(mapOf(TaskDetailViewModel.ARG_TASK_ID to id)), tasks, lists, tags, clock)
            .also { created += it }

    @Test
    fun repetir_sem_prazo_coloca_prazo_de_hoje_e_avisa() = runTest {
        val id = tasks.capture("Academia")
        val vm = viewModel(id)

        vm.setRecurrence(RecurrenceType.WEEKLY)
        assertEquals(TaskDetailViewModel.Message.RepeatNeedsDue, vm.events.first())
        val salvo = tasks.observeTask(id).first()!!
        assertEquals(sabado, salvo.dueDate)
        assertEquals(setOf(DayOfWeek.SATURDAY), salvo.recurrence.weekDays)
    }

    @Test
    fun semanal_nao_deixa_ficar_sem_nenhum_dia() = runTest {
        val id = tasks.capture("Academia", dueDate = sabado)
        val vm = viewModel(id)
        vm.setRecurrence(RecurrenceType.WEEKLY)
        tasks.observeTask(id).first { it!!.recurrence.type == RecurrenceType.WEEKLY }

        vm.toggleWeekDay(DayOfWeek.MONDAY)
        tasks.observeTask(id).first { DayOfWeek.MONDAY in it!!.recurrence.weekDays }
        vm.toggleWeekDay(DayOfWeek.SATURDAY)
        tasks.observeTask(id).first { DayOfWeek.SATURDAY !in it!!.recurrence.weekDays }

        // Segunda é o último dia marcado: o toque é ignorado.
        vm.toggleWeekDay(DayOfWeek.MONDAY)
        vm.toggleWeekDay(DayOfWeek.TUESDAY)
        val dias = tasks.observeTask(id).first { DayOfWeek.TUESDAY in it!!.recurrence.weekDays }!!.recurrence.weekDays
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY), dias)
    }

    @Test
    fun sem_prazo_tira_a_repeticao() = runTest {
        val id = tasks.capture("Academia", dueDate = sabado)
        val vm = viewModel(id)
        vm.setRecurrence(RecurrenceType.DAILY)
        tasks.observeTask(id).first { it!!.recurrence.isRepeating }

        vm.setDue(null)
        val salvo = tasks.observeTask(id).first { it!!.dueDate == null }!!
        assertTrue(!salvo.recurrence.isRepeating)
    }

    @Test
    fun titulo_vazio_mantem_o_anterior() = runTest {
        val id = tasks.capture("Título bom")
        val vm = viewModel(id)
        vm.onTitleChange("   ")
        vm.onNotesChange("Uma nota")
        vm.saveText()

        val salvo = tasks.observeTask(id).first { it!!.notes != null }!!
        assertEquals("Título bom", salvo.title)
        assertEquals("Uma nota", salvo.notes)
    }

    @Test
    fun etiquetas_e_subtarefas() = runTest {
        val id = tasks.capture("Relatório")
        val vm = viewModel(id)
        vm.addTag("#IC")
        vm.addSubtask("Introdução")

        val salvo = tasks.observeTask(id).first { it!!.tags.isNotEmpty() && it.subtasks.isNotEmpty() }!!
        assertEquals(listOf("IC"), salvo.tags.map { it.name })
        assertEquals(listOf("Introdução"), salvo.subtasks.map { it.title })

        vm.removeTag(salvo.tags.single().id)
        assertTrue(tasks.observeTask(id).first { it!!.tags.isEmpty() }!!.tags.isEmpty())
    }

    @Test
    fun etiqueta_so_com_cerquilha_e_ignorada() = runTest {
        val id = tasks.capture("Relatório")
        val vm = viewModel(id)
        vm.addTag("#")
        vm.addTag(" ## ")
        vm.addTag("IC")

        val salvo = tasks.observeTask(id).first { it!!.tags.isNotEmpty() }!!
        assertEquals(listOf("IC"), salvo.tags.map { it.name })
    }

    @Test
    fun titulo_e_notas_gigantes_sao_cortados_no_limite() = runTest {
        val id = tasks.capture("Relatório")
        val vm = viewModel(id)
        vm.title.first { it != null }
        vm.onTitleChange("a".repeat(3_000_000))
        vm.onNotesChange("b".repeat(3_000_000))
        vm.saveText()

        val salvo = tasks.observeTask(id).first { it!!.notes != null }!!
        assertEquals(500, salvo.title.length)
        assertEquals(20_000, salvo.notes!!.length)
    }

    @Test
    fun excluir_chama_o_retorno() = runTest {
        val id = tasks.capture("Apagar isto")
        val vm = viewModel(id)
        var chamado = false
        vm.delete { chamado = true }

        tasks.observeTask(id).first { it == null }
        assertNull(tasks.observeTask(id).first())
        assertTrue(chamado)
    }
}
