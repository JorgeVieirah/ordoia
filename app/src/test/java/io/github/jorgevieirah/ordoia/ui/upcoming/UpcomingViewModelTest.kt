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
package io.github.jorgevieirah.ordoia.ui.upcoming

import android.app.Application
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.data.repository.TestClock
import io.github.jorgevieirah.ordoia.data.repository.inMemoryDatabase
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
import org.junit.Assert.assertNotNull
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
class UpcomingViewModelTest {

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
    fun mostra_7_dias_de_amanha_em_diante_sem_hoje_nem_o_oitavo_dia() = runTest {
        tasks.capture("Hoje", dueDate = sabado)
        tasks.capture("Amanhã", dueDate = sabado.plusDays(1))
        tasks.capture("Daqui a 7 dias", dueDate = sabado.plusDays(7))
        tasks.capture("Daqui a 8 dias", dueDate = sabado.plusDays(8))
        val vm = UpcomingViewModel(tasks, clock)

        val days = vm.state.first { !it.loading }.days
        assertEquals((1L..7L).map { sabado.plusDays(it) }, days.map { it.date })
        assertEquals(listOf("Amanhã"), days.first().tasks.map { it.title })
        assertEquals(listOf("Daqui a 7 dias"), days.last().tasks.map { it.title })
        assertTrue(days.drop(1).dropLast(1).all { it.tasks.isEmpty() })
    }

    @Test
    fun adiada_em_hoje_aparece_amanha() = runTest {
        val id = tasks.capture("Ligar para o orientador", dueDate = sabado)
        val vm = UpcomingViewModel(tasks, clock)
        assertTrue(vm.state.first { !it.loading }.days.all { it.tasks.isEmpty() })

        tasks.postponeToTomorrow(id)

        val amanha = vm.state.first { it.days.first().tasks.isNotEmpty() }.days.first()
        assertEquals(sabado.plusDays(1), amanha.date)
        assertEquals(listOf(id), amanha.tasks.map { it.id })
    }

    @Test
    fun concluir_tira_do_dia_e_desfazer_devolve() = runTest {
        val id = tasks.capture("Entregar relatório", dueDate = sabado.plusDays(2))
        val vm = UpcomingViewModel(tasks, clock)
        val task = vm.state.first { s -> s.days.any { it.tasks.isNotEmpty() } }.days[1].tasks.single()

        vm.complete(task)

        assertEquals(id, vm.events.first())
        assertNotNull(tasks.observeTask(id).first()!!.completedAt)
        assertTrue(vm.state.first { s -> s.days.all { it.tasks.isEmpty() } }.days[1].tasks.isEmpty())

        vm.undoComplete(id)

        assertNull(tasks.observeTask(id).first { it!!.completedAt == null }!!.completedAt)
        assertEquals(listOf(id), vm.state.first { it.days[1].tasks.isNotEmpty() }.days[1].tasks.map { it.id })
    }
}
