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
package io.github.jorgevieirah.ordoia.ui.capture

import android.app.Application
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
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
class CaptureViewModelTest {

    private lateinit var db: OrdoDatabase
    private lateinit var clock: TestClock
    private lateinit var tasks: RoomTaskRepository
    private lateinit var lists: RoomListRepository
    private lateinit var vm: CaptureViewModel
    private val sabado = LocalDate.parse("2026-12-19")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        clock = TestClock.saturdayMorning()
        tasks = RoomTaskRepository(db, RoomTagRepository(db, clock), clock)
        lists = RoomListRepository(db, clock)
        vm = CaptureViewModel(tasks, lists, clock)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun em_hoje_nasce_com_prazo_de_hoje() = runTest {
        assertTrue(vm.capture("  Ler artigo  ", CaptureTarget.Today))

        assertEquals(CaptureTarget.Today, vm.events.first())
        val hoje = tasks.observeToday(sabado).first()
        assertEquals(listOf("Ler artigo"), hoje.today.map { it.title })
        assertNull(hoje.today.single().listId)
    }

    @Test
    fun nas_outras_telas_vai_para_a_caixa_sem_lista_e_sem_prazo() = runTest {
        assertTrue(vm.capture("Comprar café", CaptureTarget.Inbox))

        assertEquals(CaptureTarget.Inbox, vm.events.first())
        val item = tasks.observeInbox().first().single()
        assertEquals("Comprar café", item.title)
        assertNull(item.listId)
        assertNull(item.dueDate)
    }

    @Test
    fun dentro_da_lista_nasce_na_lista() = runTest {
        val listId = lists.create("Trabalho", ListPalette[0])
        val target = CaptureTarget.InList(listId)

        assertTrue(vm.capture("Enviar proposta", target))

        assertEquals(target, vm.events.first())
        assertEquals(listOf("Enviar proposta"), tasks.observeByList(listId).first().map { it.title })
        assertTrue(tasks.observeInbox().first().isEmpty())
    }

    @Test
    fun titulo_vazio_ou_so_espacos_nao_salva() = runTest {
        assertFalse(vm.capture("", CaptureTarget.Inbox))
        assertFalse(vm.capture("   ", CaptureTarget.Today))

        assertTrue(tasks.observeInbox().first().isEmpty())
        assertTrue(tasks.observeToday(sabado).first().today.isEmpty())
    }

    @Test
    fun desfazer_exclusao_e_arquivamento_feitos_em_outra_tela() = runTest {
        val taskId = tasks.capture("Pagar boleto")
        tasks.delete(taskId)
        assertTrue(tasks.observeInbox().first().isEmpty())

        vm.undoDelete(taskId)
        assertEquals(listOf(taskId), tasks.observeInbox().first { it.isNotEmpty() }.map { it.id })

        val listId = lists.create("Projeto X", ListPalette[2])
        lists.archive(listId)
        assertTrue(lists.observeActive().first().none { it.id == listId })

        vm.unarchiveList(listId)
        assertTrue(lists.observeActive().first { l -> l.any { it.id == listId } }.any { it.id == listId })
    }
}
