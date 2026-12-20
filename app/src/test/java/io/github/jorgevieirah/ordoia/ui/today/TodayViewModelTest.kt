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
package io.github.jorgevieirah.ordoia.ui.today

import android.app.Application
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.data.repository.TestClock
import io.github.jorgevieirah.ordoia.data.repository.inMemoryDatabase
import io.github.jorgevieirah.ordoia.domain.model.Recurrence
import io.github.jorgevieirah.ordoia.domain.model.TaskDraft
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TodayViewModelTest {

    private lateinit var db: OrdoDatabase
    private lateinit var clock: TestClock
    private lateinit var tasks: RoomTaskRepository
    private val sabado = LocalDate.parse("2026-12-19")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        clock = TestClock.saturdayMorning()
        tasks = RoomTaskRepository(db, RoomTagRepository(db, clock), clock)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun captura_rapida_entra_com_prazo_de_hoje() = runTest {
        val vm = TodayViewModel(tasks, clock)
        vm.onQuickChange("  Ler artigo  ")
        vm.submitQuick()

        assertEquals(TodayViewModel.Message.Captured, vm.events.first())
        val hoje = tasks.observeToday(sabado).first()
        assertEquals(listOf("Ler artigo"), hoje.today.map { it.title })
        assertEquals("", vm.quick.value)
    }

    @Test
    fun titulo_vazio_nao_salva_nada() = runTest {
        val vm = TodayViewModel(tasks, clock)
        vm.onQuickChange("   ")
        vm.submitQuick()

        assertTrue(tasks.observeToday(sabado).first().today.isEmpty())
    }

    @Test
    fun concluir_e_desfazer() = runTest {
        val id = tasks.capture("Pagar boleto", dueDate = sabado)
        val vm = TodayViewModel(tasks, clock)
        val item = tasks.observeToday(sabado).first().today.single()

        vm.complete(item)
        val msg = vm.events.first() as TodayViewModel.Message.Completed
        assertEquals(id, msg.taskId)
        assertEquals(1, tasks.observeToday(sabado).first().doneCount)

        vm.undoComplete(id)
        val depois = tasks.observeToday(sabado).first { it.today.isNotEmpty() }
        assertEquals(0, depois.doneCount)
    }

    @Test
    fun repetida_atrasada_pede_novo_prazo_e_aceita_a_sugestao() = runTest {
        // Diária que venceu na quarta: concluída no sábado, a próxima (quinta) já passou.
        val id = tasks.capture("Tomar água", dueDate = sabado.minusDays(3))
        tasks.update(id, TaskDraft(title = "Tomar água", dueDate = sabado.minusDays(3), recurrence = Recurrence.DAILY))
        val vm = TodayViewModel(tasks, clock)
        val item = tasks.observeToday(sabado).first().overdue.single()

        vm.complete(item)
        val next = (vm.events.first() as TodayViewModel.Message.Completed).next!!
        assertTrue(next.needsReschedule)
        assertEquals(sabado, next.suggestedDate)

        vm.acceptSuggestedDate(next)
        val hoje = tasks.observeToday(sabado).first { it.today.isNotEmpty() }
        assertEquals(listOf("Tomar água"), hoje.today.map { it.title })
        assertTrue(hoje.overdue.isEmpty())
    }

    @Test
    fun adiar_manda_para_amanha_e_desfazer_volta() = runTest {
        val id = tasks.capture("Revisar slides", dueDate = sabado)
        val vm = TodayViewModel(tasks, clock)
        val item = tasks.observeToday(sabado).first().today.single()

        vm.postpone(item)
        val msg = vm.events.first() as TodayViewModel.Message.Postponed
        assertEquals(sabado, msg.previousDue)
        assertTrue(tasks.observeToday(sabado).first().today.isEmpty())

        vm.undoPostpone(id, msg.previousDue)
        assertEquals(1, tasks.observeToday(sabado).first { it.today.isNotEmpty() }.today.size)
    }
}
