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
import io.github.jorgevieirah.ordoia.domain.model.DeleteListMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ListAndProfileRepositoryTest {

    private lateinit var db: OrdoDatabase
    private lateinit var clock: TestClock
    private lateinit var tasks: RoomTaskRepository
    private lateinit var lists: RoomListRepository
    private lateinit var tags: RoomTagRepository
    private lateinit var profile: RoomProfileRepository

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        clock = TestClock.saturdayMorning()
        tags = RoomTagRepository(db, clock)
        tasks = RoomTaskRepository(db, tags, clock)
        lists = RoomListRepository(db, clock)
        profile = RoomProfileRepository(db, clock)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun primeiro_uso_cria_as_3_listas_uma_vez_so() = runTest {
        profile.ensureInitialData()
        profile.ensureInitialData()

        val ativas = lists.observeActive().first()
        assertEquals(listOf("Trabalho", "Faculdade (IC)", "Outros projetos"), ativas.map { it.name })
        assertEquals(3, ativas.map { it.color }.toSet().size)
        assertFalse(profile.observe().first().onboardingDone)
    }

    @Test
    fun lista_mostra_numero_de_tarefas_abertas() = runTest {
        val id = lists.create("IC 2027", 0)
        tasks.capture("Passo 1", listId = id)
        val feito = tasks.capture("Passo 2", listId = id)
        tasks.complete(feito)

        assertEquals(1, lists.observeList(id).first()!!.openTaskCount)
    }

    @Test
    fun criar_renomear_reordenar_e_arquivar_lista() = runTest {
        val a = lists.create("A", 1)
        val b = lists.create("B", 2)
        lists.rename(a, "  Alfa ")
        lists.setColor(a, 9)
        lists.reorder(listOf(b, a))

        assertEquals(listOf("B", "Alfa"), lists.observeActive().first().map { it.name })
        assertEquals(9, lists.observeList(a).first()!!.color)

        lists.archive(b)
        assertEquals(listOf("Alfa"), lists.observeActive().first().map { it.name })
        assertEquals(listOf("B"), lists.observeArchived().first().map { it.name })
        assertTrue(lists.observeArchived().first().single().isArchived)
    }

    @Test
    fun excluir_lista_movendo_tarefas_para_a_caixa_de_entrada() = runTest {
        val id = lists.create("Projeto", 0)
        val tarefa = tasks.capture("Tarefa", listId = id)

        lists.delete(id, DeleteListMode.MOVE_TASKS_TO_INBOX)

        assertNull(lists.observeList(id).first())
        assertEquals(listOf(tarefa), tasks.observeInbox().first().map { it.id })
    }

    @Test
    fun excluir_lista_junto_com_as_tarefas() = runTest {
        val id = lists.create("Projeto", 0)
        val tarefa = tasks.capture("Tarefa", listId = id)

        lists.delete(id, DeleteListMode.DELETE_TASKS)

        assertNull(lists.observeList(id).first())
        assertTrue(tasks.observeInbox().first().isEmpty())
        assertNull(tasks.observeTask(tarefa).first())
    }

    @Test
    fun nome_e_cor_do_perfil() = runTest {
        profile.setNickname("  Jorge ")
        profile.setAccentColor(7)
        profile.completeOnboarding()

        val p = profile.observe().first()
        assertEquals("Jorge", p.nickname)
        assertEquals(7, p.accentColor)
        assertTrue(p.onboardingDone)
    }

    @Test
    fun apagar_todos_os_dados_volta_ao_primeiro_uso() = runTest {
        profile.ensureInitialData()
        profile.setNickname("Jorge")
        profile.completeOnboarding()
        val listId = lists.create("Extra", 0)
        val t = tasks.capture("Tarefa", listId = listId)
        tasks.addTag(t, "leitura")
        tasks.addSubtask(t, "Passo")

        profile.eraseAllData()

        val p = profile.observe().first()
        assertNull(p.nickname)
        assertFalse(p.onboardingDone)
        assertTrue(tags.observeAll().first().isEmpty())
        assertNull(tasks.observeTask(t).first())
        assertEquals(listOf("Trabalho", "Faculdade (IC)", "Outros projetos"), lists.observeActive().first().map { it.name })
    }

    @Test
    fun renomear_e_trocar_a_cor_ao_mesmo_tempo_nao_perde_nenhuma_das_duas() = runTest {
        val id = lists.create("Projeto", 1)
        repeat(20) { i ->
            coroutineScope {
                launch(Dispatchers.IO) { lists.rename(id, "Projeto $i") }
                launch(Dispatchers.IO) { lists.setColor(id, 100 + i) }
            }
            val list = lists.observeList(id).first()!!
            assertEquals("Projeto $i", list.name)
            assertEquals(100 + i, list.color)
        }
    }
}
