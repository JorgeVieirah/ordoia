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
package io.github.jorgevieirah.ordoia
package io.github.jorgevieirah.ordoia.ui.list

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.data.repository.TestClock
import io.github.jorgevieirah.ordoia.data.repository.inMemoryDatabase
import io.github.jorgevieirah.ordoia.domain.model.DeleteListMode
import io.github.jorgevieirah.ordoia.domain.model.Recurrence
import io.github.jorgevieirah.ordoia.domain.model.toDraft
import io.github.jorgevieirah.ordoia.ui.theme.ListPalette
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
class ListDetailViewModelTest {

    private lateinit var db: OrdoDatabase
    private lateinit var clock: TestClock
    private lateinit var tasks: RoomTaskRepository
    private lateinit var lists: RoomListRepository
    private lateinit var listId: String
    private val sabado = LocalDate.parse("2026-12-19")

    @Before
    fun setUp() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        clock = TestClock.saturdayMorning()
        tasks = RoomTaskRepository(db, RoomTagRepository(db, clock), clock)
        lists = RoomListRepository(db, clock)
        listId = lists.create("Faculdade", ListPalette[1])
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun viewModel() =
        ListDetailViewModel(SavedStateHandle(mapOf(ListDetailViewModel.ARG_LIST_ID to listId)), tasks, lists, clock)

    @Test
    fun captura_rapida_entra_na_lista() = runTest {
        val vm = viewModel()
        vm.onQuickChange("  Entregar exercícios ")
        vm.submitQuick()

        assertEquals(ListDetailViewModel.Message.Captured, vm.events.first())
        assertEquals("", vm.quick.value)
        val item = tasks.observeByList(listId).first { it.isNotEmpty() }.single()
        assertEquals("Entregar exercícios", item.title)
        assertNull(item.dueDate)
        assertTrue(tasks.observeInbox().first().isEmpty())
    }

    @Test
    fun concluir_separa_abertas_e_concluidas_e_reabre() = runTest {
        val id = tasks.capture("Ler artigo", listId = listId)
        tasks.capture("Revisar slides", listId = listId)
        val vm = viewModel()
        val task = vm.state.first { it.open.size == 2 }.open.first { it.id == id }

        vm.toggle(task)
        assertEquals(ListDetailViewModel.Message.Completed(id), vm.events.first())
        val state = vm.state.first { it.done.isNotEmpty() }
        assertEquals(listOf("Revisar slides"), state.open.map { it.title })
        assertEquals(listOf("Ler artigo"), state.done.map { it.title })

        vm.toggle(state.done.single())
        assertEquals(2, vm.state.first { it.done.isEmpty() }.open.size)
    }

    @Test
    fun repetida_concluida_nao_reabre_pela_lista() = runTest {
        val id = tasks.capture("Academia", listId = listId, dueDate = sabado)
        val detail = tasks.observeTask(id).first()!!
        tasks.update(id, detail.toDraft().copy(recurrence = Recurrence.DAILY))
        tasks.complete(id)
        val vm = viewModel()
        val done = vm.state.first { it.done.isNotEmpty() }.done.single()

        vm.toggle(done)
        // Continua concluída e a próxima ocorrência continua lá.
        val state = vm.state.first { !it.loading }
        assertEquals(listOf(id), state.done.map { it.id })
        assertEquals(1, state.open.size)
    }

    @Test
    fun renomear_ignora_nome_vazio_e_muda_cor() = runTest {
        val vm = viewModel()
        vm.state.first { it.list != null }

        vm.rename("   ")
        vm.rename(" IC ")
        vm.setColor(ListPalette[4])
        val list = lists.observeList(listId).first { it != null && it.name == "IC" && it.color == ListPalette[4] }!!
        assertEquals("IC", list.name)
    }

    @Test
    fun arquivar_e_excluir_movendo_para_a_caixa() = runTest {
        tasks.capture("Pendência", listId = listId)
        val vm = viewModel()

        vm.archive()
        assertEquals(ListDetailViewModel.Message.Archived(listId), vm.events.first())
        assertTrue(lists.observeActive().first().isEmpty())

        vm.delete(DeleteListMode.MOVE_TASKS_TO_INBOX)
        assertEquals(ListDetailViewModel.Message.Deleted, vm.events.first())
        assertNull(lists.observeList(listId).first())
        assertEquals(listOf("Pendência"), tasks.observeInbox().first().map { it.title })
    }
}
