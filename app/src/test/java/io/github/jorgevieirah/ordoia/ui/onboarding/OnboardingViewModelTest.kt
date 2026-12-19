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
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomProfileRepository
import io.github.jorgevieirah.ordoia.data.repository.TestClock
import io.github.jorgevieirah.ordoia.data.repository.inMemoryDatabase
import io.github.jorgevieirah.ordoia.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class OnboardingViewModelTest {

    private lateinit var db: OrdoDatabase
    private lateinit var profile: RoomProfileRepository
    private lateinit var lists: RoomListRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        val clock = TestClock.saturdayMorning()
        profile = RoomProfileRepository(db, clock)
        lists = RoomListRepository(db, clock)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun comecar_grava_nome_e_cor_e_fecha_o_primeiro_uso() = runTest {
        val vm = OnboardingViewModel(profile, lists)
        vm.onNameChange("  Jorge ")
        vm.onAccentChange(Accent.VERDE)
        vm.start()

        val salvo = profile.observe().first { it.onboardingDone }
        assertEquals("Jorge", salvo.nickname)
        assertEquals(Accent.VERDE, Accent.fromStored(salvo.accentColor))
        assertEquals(3, lists.observeActive().first().size)
    }

    @Test
    fun pular_fecha_sem_nome_e_com_a_cor_padrao() = runTest {
        val vm = OnboardingViewModel(profile, lists)
        vm.onNameChange("Alguém")
        vm.skip()

        val salvo = profile.observe().first { it.onboardingDone }
        assertNull(salvo.nickname)
        assertEquals(Accent.DEFAULT, Accent.fromStored(salvo.accentColor))
    }

    @Test
    fun nome_tem_limite_de_tamanho() {
        val vm = OnboardingViewModel(profile, lists)
        vm.onNameChange("x".repeat(100))
        assertEquals(OnboardingViewModel.MAX_NAME, vm.state.value.name.length)
    }
}
