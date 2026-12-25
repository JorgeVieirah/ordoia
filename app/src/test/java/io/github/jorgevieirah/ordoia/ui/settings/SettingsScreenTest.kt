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
package io.github.jorgevieirah.ordoia.ui.settings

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
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import io.github.jorgevieirah.ordoia.data.repository.RoomProfileRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.domain.repository.Appearance
import io.github.jorgevieirah.ordoia.domain.repository.AppearanceRepository
import io.github.jorgevieirah.ordoia.ui.testing.waitForText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Aparência em memória, no lugar das SharedPreferences. */
private class MemoryAppearance : AppearanceRepository {
    val value = MutableStateFlow(Appearance())
    override fun observe(): Flow<Appearance> = value
    override suspend fun setDarkTheme(enabled: Boolean) {
        value.value = value.value.copy(darkTheme = enabled)
    }
    override suspend fun setGlass(enabled: Boolean) {
        value.value = value.value.copy(glass = enabled)
    }
    override suspend fun reset() {
        value.value = Appearance()
    }
}

/** Apagar todos os dados só com APAGAR digitado (H17). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = TALL_SCREEN)
class SettingsScreenTest {

    @get:Rule(order = 0)
    val main = MainDispatcherRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private lateinit var db: OrdoDatabase
    private lateinit var profile: RoomProfileRepository
    private lateinit var tasks: RoomTaskRepository

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        val clock = TestClock.saturdayMorning()
        profile = RoomProfileRepository(db, clock)
        tasks = RoomTaskRepository(db, RoomTagRepository(db, clock), clock)
        runBlocking {
            profile.ensureInitialData()
            profile.setNickname("Jorge")
            profile.completeOnboarding()
            tasks.capture("Algo para apagar")
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun apagar_so_libera_com_a_palavra_e_volta_ao_primeiro_uso() {
        val vm = SettingsViewModel(profile, MemoryAppearance())
        // Tela com estado fixo: só o Apagar passa pelo ViewModel de verdade.
        val fixed = SettingsViewModel.UiState(loading = false, nickname = "Jorge")
        compose.setContent {
            TestHost {
                SettingsScreen(
                    state = fixed,
                    name = "Jorge",
                    onBack = {},
                    onNameChange = {},
                    onAccent = {},
                    onDarkTheme = {},
                    onGlass = {},
                    onErase = vm::eraseAll,
                )
            }
        }

        compose.waitForText("Apagar todos os dados")
        compose.onNodeWithText("Apagar todos os dados").performClick()
        compose.waitForText("Apagar todos os dados?")

        val confirmar = compose.onNodeWithText("Apagar")
        confirmar.assertIsNotEnabled()
        val campo = compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()))
        campo.performTextInput("apagar")
        confirmar.assertIsNotEnabled()
        campo.performTextClearance()
        campo.performTextInput("APAGAR")
        confirmar.assertIsEnabled().performClick()

        compose.waitForData { profile.observe().first().let { !it.onboardingDone && it.nickname == null } }
        compose.waitForData { tasks.observeInbox().first().isEmpty() }
    }
}
