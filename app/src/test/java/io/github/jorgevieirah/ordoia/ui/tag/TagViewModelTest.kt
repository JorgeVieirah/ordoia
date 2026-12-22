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
package io.github.jorgevieirah.ordoia.ui.tag

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.data.repository.TestClock
import io.github.jorgevieirah.ordoia.data.repository.inMemoryDatabase
import io.github.jorgevieirah.ordoia.ui.theme.ListPalette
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TagViewModelTest {

    private lateinit var db: OrdoDatabase
    private lateinit var clock: TestClock
    private lateinit var tags: RoomTagRepository
    private lateinit var tasks: RoomTaskRepository
    private lateinit var lists: RoomListRepository
    private lateinit var tagId: String

    @Before
    fun setUp() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        clock = TestClock.saturdayMorning()
        tags = RoomTagRepository(db, clock)
        tasks = RoomTaskRepository(db, tags, clock)
        lists = RoomListRepository(db, clock)
        tagId = tags.getOrCreate("leitura").id
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun viewModel() =
        TagViewModel(SavedStateHandle(mapOf(TagViewModel.ARG_TAG_ID to tagId)), tasks, tags, clock)

    @Test
    fun mostra_a_etiqueta_e_as_tarefas_abertas_de_listas_diferentes() = runTest {
        val trabalho = lists.create("Trabalho", ListPalette[0])
        val faculdade = lists.create("Faculdade", ListPalette[1])
        val a = tasks.capture("Ler relatório", listId = trabalho)
        val b = tasks.capture("Ler artigo", listId = faculdade)
        tasks.capture("Sem etiqueta", listId = trabalho)
        tasks.addTag(a, "leitura")
        tasks.addTag(b, "Leitura")

        val state = viewModel().state.first { it.tasks.size == 2 }

        assertEquals("leitura", state.tag?.name)
        assertEquals(setOf(a, b), state.tasks.map { it.id }.toSet())
    }

    @Test
    fun concluir_tira_da_lista_e_desfazer_devolve() = runTest {
        val id = tasks.capture("Ler capítulo 3")
        tasks.addTag(id, "leitura")
        val vm = viewModel()
        val task = vm.state.first { it.tasks.isNotEmpty() }.tasks.single()

        vm.complete(task)

        assertEquals(id, vm.events.first())
        assertNotNull(tasks.observeTask(id).first()!!.completedAt)
        assertTrue(vm.state.first { it.tasks.isEmpty() }.tasks.isEmpty())

        vm.undoComplete(id)
        assertEquals(listOf(id), vm.state.first { it.tasks.isNotEmpty() }.tasks.map { it.id })
    }
}
