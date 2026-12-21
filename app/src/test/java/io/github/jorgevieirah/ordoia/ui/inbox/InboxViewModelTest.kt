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
package io.github.jorgevieirah.ordoia.ui.inbox

import android.app.Application
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomProfileRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.data.repository.TestClock
import io.github.jorgevieirah.ordoia.data.repository.inMemoryDatabase
import io.github.jorgevieirah.ordoia.domain.model.Priority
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
class InboxViewModelTest {

    private lateinit var db: OrdoDatabase
    private lateinit var clock: TestClock
    private lateinit var tasks: RoomTaskRepository
    private lateinit var lists: RoomListRepository
    private val sabado = LocalDate.parse("2026-12-19")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        clock = TestClock.saturdayMorning()
        tasks = RoomTaskRepository(db, RoomTagRepository(db, clock), clock)
        lists = RoomListRepository(db, clock)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun dar_uma_lista_tira_da_caixa_e_desfazer_devolve() = runTest {
        RoomProfileRepository(db, clock).ensureInitialData()
        val id = tasks.capture("Ler artigo")
        val vm = InboxViewModel(tasks, lists, clock)
        val trabalho = lists.observeActive().first().first()
        val item = tasks.observeInbox().first().single()

        vm.moveToList(item, trabalho)
        val msg = vm.events.first() as InboxViewModel.Message.Moved
        assertEquals("Trabalho", msg.listName)
        assertTrue(tasks.observeInbox().first().isEmpty())

        vm.undoMove(id)
        assertEquals(listOf("Ler artigo"), tasks.observeInbox().first { it.isNotEmpty() }.map { it.title })
    }

    @Test
    fun prioridade_gira_e_prazo_fica_na_caixa() = runTest {
        tasks.capture("Comprar cabo")
        val vm = InboxViewModel(tasks, lists, clock)
        var item = tasks.observeInbox().first().single()

        vm.cyclePriority(item)
        item = tasks.observeInbox().first { it.single().priority != Priority.NONE }.single()
        assertEquals(Priority.HIGH, item.priority)

        vm.setDue(item, sabado.plusDays(1))
        item = tasks.observeInbox().first { it.single().dueDate != null }.single()
        assertEquals(sabado.plusDays(1), item.dueDate)
    }

    @Test
    fun excluir_e_desfazer() = runTest {
        val id = tasks.capture("Ligar para o banco")
        val vm = InboxViewModel(tasks, lists, clock)

        vm.delete(tasks.observeInbox().first().single())
        assertEquals(InboxViewModel.Message.Deleted(id), vm.events.first())
        assertTrue(tasks.observeInbox().first().isEmpty())

        vm.undoDelete(id)
        assertEquals(1, tasks.observeInbox().first { it.isNotEmpty() }.size)
    }

    @Test
    fun ordem_da_prioridade() {
        assertEquals(Priority.HIGH, InboxViewModel.nextPriority(Priority.NONE))
        assertEquals(Priority.MEDIUM, InboxViewModel.nextPriority(Priority.HIGH))
        assertEquals(Priority.LOW, InboxViewModel.nextPriority(Priority.MEDIUM))
        assertEquals(Priority.NONE, InboxViewModel.nextPriority(Priority.LOW))
    }
}
