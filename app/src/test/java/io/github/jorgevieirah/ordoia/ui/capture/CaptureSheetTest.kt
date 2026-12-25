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
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.ui.testing.waitForText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

/** Janela do botão + (H04): título vazio não salva; salvar fecha a janela. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = TALL_SCREEN)
class CaptureSheetTest {

    @get:Rule(order = 0)
    val main = MainDispatcherRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private lateinit var db: OrdoDatabase
    private lateinit var tasks: RoomTaskRepository
    private var dismissed = 0

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        val clock = TestClock.saturdayMorning()
        tasks = RoomTaskRepository(db, RoomTagRepository(db, clock), clock)
        val vm = CaptureViewModel(tasks, RoomListRepository(db, clock), clock)
        compose.setContent {
            TestHost {
                CaptureSheet(
                    target = CaptureTarget.Inbox,
                    onSubmit = { vm.capture(it, CaptureTarget.Inbox) },
                    onDismiss = { dismissed++ },
                )
            }
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun so_espacos_nao_salva_e_titulo_salva_na_caixa_e_fecha() {
        compose.waitForText("Vai para a Caixa de entrada.")
        compose.onNode(hasSetTextAction()).performTextInput("   ")
        compose.onNodeWithContentDescription("Salvar").performClick()
        compose.waitForIdle()
        assertEquals(0, dismissed)
        assertTrue(runBlocking { tasks.observeInbox().first().isEmpty() })

        compose.onNode(hasSetTextAction()).performTextInput("Comprar café")
        compose.onNodeWithContentDescription("Salvar").performClick()

        compose.waitUntil(5_000) { dismissed == 1 }
        compose.waitForData { tasks.observeInbox().first().map { it.title } == listOf("Comprar café") }
    }
}
