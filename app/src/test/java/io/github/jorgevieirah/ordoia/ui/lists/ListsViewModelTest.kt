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
package io.github.jorgevieirah.ordoia.ui.lists

import android.app.Application
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomProfileRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.data.repository.TestClock
import io.github.jorgevieirah.ordoia.data.repository.inMemoryDatabase
import io.github.jorgevieirah.ordoia.ui.theme.ListPalette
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ListsViewModelTest {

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

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun viewModel() = ListsViewModel(lists, tasks, tags, clock)

    @Test
    fun cartoes_contam_abertas_e_para_hoje() = runTest {
        RoomProfileRepository(db, clock).ensureInitialData()
        val trabalho = lists.observeActive().first().first { it.name == "Trabalho" }
        tasks.capture("Relatório", listId = trabalho.id, dueDate = sabado)
        tasks.capture("Atrasada", listId = trabalho.id, dueDate = sabado.minusDays(2))
        tasks.capture("Semana que vem", listId = trabalho.id, dueDate = sabado.plusDays(7))

        val state = viewModel().state.first { !it.loading && it.lists.any { c -> c.list.openTaskCount == 3 } }
        val card = state.lists.first { it.list.id == trabalho.id }
        assertEquals(3, card.list.openTaskCount)
        assertEquals(2, card.todayCount)
        assertEquals(3, state.lists.size)
    }

    @Test
    fun criar_lista_exige_nome() = runTest {
        val vm = viewModel()
        assertFalse(vm.create("   ", ListPalette.first()))

        assertTrue(vm.create(" Leituras ", ListPalette[3]))
        assertEquals(ListsViewModel.Message.Created("Leituras"), vm.events.first())
        val created = lists.observeActive().first().single()
        assertEquals("Leituras", created.name)
        assertEquals(ListPalette[3], created.color)
    }

    @Test
    fun etiquetas_so_aparecem_com_tarefas_abertas() = runTest {
        val a = tasks.capture("Ler capítulo 2")
        val b = tasks.capture("Fichar artigo")
        tasks.addTag(a, "leitura")
        tasks.addTag(b, "leitura")
        tasks.addTag(b, "ic")
        tasks.complete(b)

        val state = viewModel().state.first { !it.loading && it.tags.isNotEmpty() }
        assertEquals(listOf("leitura" to 1), state.tags.map { it.tag.name to it.openCount })
    }

    @Test
    fun arquivada_aparece_e_reativa() = runTest {
        val id = lists.create("Viagem", ListPalette.first())
        lists.archive(id)
        val vm = viewModel()

        val archived = vm.state.first { it.archived.isNotEmpty() }.archived.single()
        vm.unarchive(archived)
        assertEquals(ListsViewModel.Message.Unarchived("Viagem"), vm.events.first())
        assertEquals(listOf("Viagem"), lists.observeActive().first().map { it.name })
    }
}
