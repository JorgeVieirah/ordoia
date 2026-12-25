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
package io.github.jorgevieirah.ordoia.ui.onboarding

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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomProfileRepository
import io.github.jorgevieirah.ordoia.ui.testing.waitForText

/** Primeiro uso (H02, H03). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = TALL_SCREEN)
class OnboardingScreenTest {

    @get:Rule(order = 0)
    val main = MainDispatcherRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private lateinit var db: OrdoDatabase
    private lateinit var profile: RoomProfileRepository
    private lateinit var lists: RoomListRepository

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        val clock = TestClock.saturdayMorning()
        profile = RoomProfileRepository(db, clock)
        lists = RoomListRepository(db, clock)
        runBlocking { profile.ensureInitialData() }
        val vm = OnboardingViewModel(profile, lists)
        compose.setContent { TestHost { OnboardingRoute(viewModel = vm) } }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun mostra_as_listas_iniciais_e_comecar_grava_o_nome() {
        compose.waitForText("Faculdade (IC)")
        compose.onNodeWithText("Trabalho").assertIsDisplayed()
        compose.onNodeWithText("Outros projetos").assertIsDisplayed()

        compose.onNode(hasSetTextAction()).performTextInput("Jorge")
        compose.onNodeWithText("Começar").performClick()

        compose.waitForData { profile.observe().first().let { it.onboardingDone && it.nickname == "Jorge" } }
    }

    @Test
    fun pular_fecha_o_primeiro_uso_sem_nome() {
        compose.onNodeWithText("Pular").performClick()

        compose.waitForData { profile.observe().first().let { it.onboardingDone && it.nickname == null } }
    }
}
