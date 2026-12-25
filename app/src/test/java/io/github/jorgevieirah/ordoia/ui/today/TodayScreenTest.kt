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
package io.github.jorgevieirah.ordoia.ui.today

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.data.repository.TestClock
import io.github.jorgevieirah.ordoia.data.repository.inMemoryDatabase
import io.github.jorgevieirah.ordoia.ui.testing.MainDispatcherRule
import io.github.jorgevieirah.ordoia.ui.testing.TALL_SCREEN
import io.github.jorgevieirah.ordoia.ui.testing.TestHost
import io.github.jorgevieirah.ordoia.ui.testing.waitForData
import io.github.jorgevieirah.ordoia.ui.testing.waitForDescription
import io.github.jorgevieirah.ordoia.ui.testing.waitForText
import io.github.jorgevieirah.ordoia.ui.testing.waitForTextGone
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Tela Hoje de verdade, com banco em memória (H04, H08, H09, H11). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = TALL_SCREEN)
class TodayScreenTest {

    @get:Rule(order = 0)
    val main = MainDispatcherRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private lateinit var db: OrdoDatabase
    private lateinit var clock: TestClock
    private lateinit var tasks: RoomTaskRepository
    private val sabado = LocalDate.parse("2026-12-19")

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        clock = TestClock.saturdayMorning()
        tasks = RoomTaskRepository(db, RoomTagRepository(db, clock), clock)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun showToday() {
        val vm = TodayViewModel(tasks, clock)
        compose.setContent {
            TestHost { snackbar ->
                TodayRoute(
                    nickname = "Jorge",
                    snackbar = snackbar,
                    onOpenInbox = {},
                    onOpenTask = {},
                    onOpenSettings = {},
                    viewModel = vm,
                )
            }
        }
        compose.onNodeWithText("Lista").performClick()
    }

    @Test
    fun vazio_mostra_nada_para_hoje_e_cumprimenta_pelo_nome() {
        showToday()

        compose.waitForText("Nada para hoje")
        compose.onNodeWithText("Olá, Jorge", substring = true).assertIsDisplayed()
        compose.onNodeWithText("0 de 0 feitas").assertIsDisplayed()
    }

    @Test
    fun campo_rapido_anota_para_hoje_e_fica_pronto_para_a_proxima() {
        showToday()

        compose.onNode(hasSetTextAction()).performTextInput("Ler artigo")
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.waitForDescription("Concluir: Ler artigo")
        compose.onNode(hasSetTextAction()).performTextInput("Revisar slides")
        compose.onNode(hasSetTextAction()).performImeAction()

        compose.waitForDescription("Concluir: Revisar slides")
        compose.waitForText("0 de 2 feitas")
        compose.waitForData { tasks.observeToday(sabado).first().today.size == 2 }
    }

    @Test
    fun concluir_tira_da_lista_atualiza_o_contador_e_desfazer_traz_de_volta() {
        runBlocking { tasks.capture("Entregar relatório", dueDate = sabado) }
        showToday()

        compose.waitForDescription("Concluir: Entregar relatório")
        compose.onNodeWithContentDescription("Concluir: Entregar relatório").performClick()

        // Em Hoje a concluída sai da lista e entra no contador.
        compose.waitForText("1 de 1 feitas")
        compose.waitForTextGone("Entregar relatório")

        compose.waitForText("Tarefa concluída")
        compose.onNodeWithText("Desfazer").performClick()
        compose.waitForDescription("Concluir: Entregar relatório")
        compose.waitForText("0 de 1 feitas")
    }

    @Test
    fun adiar_tira_de_hoje_e_manda_para_amanha() {
        val id = runBlocking { tasks.capture("Ligar para o orientador", dueDate = sabado) }
        showToday()

        compose.waitForDescription("Adiar para amanhã")
        compose.onNodeWithContentDescription("Adiar para amanhã").performClick()

        compose.waitForTextGone("Ligar para o orientador")
        compose.waitForText("Nada para hoje")
        compose.waitForData { tasks.observeTask(id).first()?.dueDate == sabado.plusDays(1) }
    }
}
