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
package io.github.jorgevieirah.ordoia.ui.testing

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import io.github.jorgevieirah.ordoia.ui.theme.OrdoIATheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Apoio dos testes de interface (A6). Rodam com Robolectric, sem emulador.
 *
 * O banco Room responde em outra thread, então os testes esperam com [waitUntil]
 * em vez de confiar só no waitForIdle do Compose.
 */
const val WAIT_MS = 5_000L

/** Tela grande o bastante para a LazyColumn compor tudo sem rolar. */
const val TALL_SCREEN = "w411dp-h1800dp-xxhdpi"

@Composable
fun TestHost(content: @Composable (SnackbarHostState) -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    OrdoIATheme {
        Box(Modifier) {
            content(snackbar)
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
    }
}

fun ComposeContentTestRule.waitForText(text: String, substring: Boolean = false) =
    waitUntil(WAIT_MS) { onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }

fun ComposeContentTestRule.waitForTextGone(text: String) =
    waitUntil(WAIT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }

fun ComposeContentTestRule.waitForDescription(description: String) =
    waitUntil(WAIT_MS) { onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty() }

/** Espera uma condição sobre o banco, deixando a interface andar entre as tentativas. */
fun ComposeContentTestRule.waitForData(condition: suspend () -> Boolean) =
    waitUntil(WAIT_MS) { runBlocking { condition() } }

/**
 * Troca o Dispatchers.Main dos ViewModels por um que roda na hora, como nos testes
 * de ViewModel. Sem isso, as transações do Room esperam o looper principal do
 * Robolectric enquanto o teste espera o banco, e nada anda.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
