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
package io.github.jorgevieirah.ordoia.app

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.jorgevieirah.ordoia.MainActivity
import io.github.jorgevieirah.ordoia.OrdoApplication
import io.github.jorgevieirah.ordoia.ui.testing.MainDispatcherRule
import io.github.jorgevieirah.ordoia.ui.testing.TALL_SCREEN
import io.github.jorgevieirah.ordoia.ui.testing.WAIT_MS
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A biblioteca de navegação aceita, por padrão, um endereço interno que abre qualquer
 * tela. Outro app não pode usar isso: o OrdoIA sempre abre em Hoje.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = OrdoApplication::class, qualifiers = TALL_SCREEN)
class ExternalLinkTest {

    @get:Rule(order = 0)
    val main = MainDispatcherRule()

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    @Test
    fun outro_app_nao_abre_uma_tela_interna() {
        val app = ApplicationProvider.getApplicationContext<OrdoApplication>()
        runBlocking { app.profileRepository.completeOnboarding() }
        val intent = Intent(app, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .setData(Uri.parse("android-app://androidx.navigation/configuracoes"))

        ActivityScenario.launch<MainActivity>(intent).use {
            // Hoje tem este campo; Configurações, não.
            compose.waitUntil(WAIT_MS) {
                compose.onAllNodesWithText("Anotar tarefa para hoje").fetchSemanticsNodes().isNotEmpty()
            }
        }
    }
}
