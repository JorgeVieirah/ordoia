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
package io.github.jorgevieirah.ordoia.ui.settings

import android.app.Application
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomProfileRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.data.repository.TestClock
import io.github.jorgevieirah.ordoia.data.repository.inMemoryDatabase
import io.github.jorgevieirah.ordoia.domain.repository.Appearance
import io.github.jorgevieirah.ordoia.domain.repository.AppearanceRepository
import io.github.jorgevieirah.ordoia.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

/** Aparência em memória, no lugar das SharedPreferences. */
private class FakeAppearance : AppearanceRepository {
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SettingsViewModelTest {

    private lateinit var db: OrdoDatabase
    private lateinit var clock: TestClock
    private lateinit var profile: RoomProfileRepository
    private lateinit var appearance: FakeAppearance

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        clock = TestClock.saturdayMorning()
        profile = RoomProfileRepository(db, clock)
        appearance = FakeAppearance()
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun nome_cor_e_aparencia_salvam() = runTest {
        profile.ensureInitialData()
        profile.completeOnboarding()
        val vm = SettingsViewModel(profile, appearance)

        vm.onNameChange("Jorge ")
        vm.flushName()
        vm.setAccent(Accent.VERDE)
        vm.setDarkTheme(false)
        vm.setGlass(false)

        val saved = profile.observe().first { it.nickname != null && it.accentColor != null }
        assertEquals("Jorge", saved.nickname)
        assertEquals(Accent.VERDE, Accent.fromStored(saved.accentColor))
        assertEquals(Appearance(darkTheme = false, glass = false), appearance.value.value)
    }

    @Test
    fun apagar_exige_a_palavra_e_volta_ao_primeiro_uso() = runTest {
        profile.ensureInitialData()
        profile.setNickname("Jorge")
        profile.completeOnboarding()
        val tasks = RoomTaskRepository(db, RoomTagRepository(db, clock), clock)
        tasks.capture("Algo para apagar")
        appearance.setGlass(false)
        val vm = SettingsViewModel(profile, appearance)

        assertFalse(vm.eraseAll("apagar"))
        assertFalse(profile.observe().first().nickname.isNullOrEmpty())

        assertTrue(vm.eraseAll(" APAGAR "))
        val after = profile.observe().first { !it.onboardingDone && it.nickname == null }
        assertFalse(after.onboardingDone)
        assertTrue(tasks.observeInbox().first().isEmpty())
        assertEquals(Appearance(), appearance.value.value)
        // As listas iniciais voltam para o próximo primeiro uso.
        assertEquals(3, RoomListRepository(db, clock).observeActive().first { it.size == 3 }.size)
    }
}
