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
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.TestClock
import io.github.jorgevieirah.ordoia.data.repository.inMemoryDatabase
import io.github.jorgevieirah.ordoia.ui.testing.MainDispatcherRule
import io.github.jorgevieirah.ordoia.ui.testing.TALL_SCREEN
import io.github.jorgevieirah.ordoia.ui.testing.TestHost
import io.github.jorgevieirah.ordoia.ui.testing.waitForData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.ui.testing.waitForText
import org.junit.Assert.assertEquals

/** Tela da Tarefa: editar sem botão Salvar e excluir (H12). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = TALL_SCREEN)
class TaskDetailScreenTest {

    @get:Rule(order = 0)
    val main = MainDispatcherRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private lateinit var db: OrdoDatabase
    private lateinit var tasks: RoomTaskRepository
    private lateinit var taskId: String
    private var backs = 0
    private var deleted: String? = null

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        val clock = TestClock.saturdayMorning()
        val tags = RoomTagRepository(db, clock)
        tasks = RoomTaskRepository(db, tags, clock)
        val lists = RoomListRepository(db, clock)
        taskId = runBlocking { tasks.capture("Ler artigo") }
        val vm = TaskDetailViewModel(
            SavedStateHandle(mapOf(TaskDetailViewModel.ARG_TASK_ID to taskId)),
            tasks,
            lists,
            tags,
            clock,
        )
        compose.setContent {
            TestHost { snackbar ->
                TaskDetailRoute(
                    snackbar = snackbar,
                    onBack = { backs++ },
                    onDeleted = { deleted = it },
                    onOpenTag = {},
                    viewModel = vm,
                )
            }
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun mudar_o_titulo_e_voltar_salva_sem_botao_salvar() {
        compose.waitForText("Ler artigo")
        compose.onNodeWithText("Ler artigo").performTextReplacement("Ler artigo da IC")
        compose.onNodeWithContentDescription("Voltar").performClick()

        compose.waitForData { tasks.observeTask(taskId).first()?.title == "Ler artigo da IC" }
        assertEquals(1, backs)
    }

    @Test
    fun excluir_some_da_caixa_e_avisa_quem_abriu() {
        compose.waitForText("Ler artigo")
        compose.onNodeWithContentDescription("Excluir tarefa").performClick()

        compose.waitUntil(5_000) { deleted != null }
        assertEquals(taskId, deleted)
        compose.waitForData { tasks.observeInbox().first().isEmpty() }
    }
}
