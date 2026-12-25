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
package io.github.jorgevieirah.ordoia.ui.list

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
import androidx.lifecycle.SavedStateHandle
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.ui.testing.waitForDescription
import io.github.jorgevieirah.ordoia.ui.testing.waitForText
import io.github.jorgevieirah.ordoia.ui.theme.ListPalette
import org.junit.Assert.assertEquals

/** Menu da lista: arquivar (H15). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = TALL_SCREEN)
class ListDetailScreenTest {

    @get:Rule(order = 0)
    val main = MainDispatcherRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private lateinit var db: OrdoDatabase
    private lateinit var lists: RoomListRepository
    private lateinit var listId: String
    private var archived: String? = null

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        val clock = TestClock.saturdayMorning()
        val tasks = RoomTaskRepository(db, RoomTagRepository(db, clock), clock)
        lists = RoomListRepository(db, clock)
        listId = runBlocking {
            lists.create("Projeto X", ListPalette[2]).also { tasks.capture("Primeira tarefa", listId = it) }
        }
        val vm = ListDetailViewModel(SavedStateHandle(mapOf(ListDetailViewModel.ARG_LIST_ID to listId)), tasks, lists, clock)
        compose.setContent {
            TestHost { snackbar ->
                ListDetailRoute(
                    snackbar = snackbar,
                    onBack = {},
                    onOpenTask = {},
                    onArchived = { archived = it },
                    onDeleted = {},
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
    fun mostra_as_tarefas_e_arquivar_pelo_menu_tira_a_lista_das_ativas() {
        compose.waitForText("Primeira tarefa")
        compose.waitForDescription("Opções da lista")
        compose.onNodeWithContentDescription("Opções da lista").performClick()
        compose.waitForText("Arquivar lista")
        compose.onNodeWithText("Arquivar lista").performClick()

        compose.waitUntil(5_000) { archived != null }
        assertEquals(listId, archived)
        compose.waitForData { lists.observeActive().first().none { it.id == listId } }
    }
}
