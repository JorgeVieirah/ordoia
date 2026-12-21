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

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.jorgevieirah.ordoia.ui.MainViewModel
import io.github.jorgevieirah.ordoia.ui.OrdoApp
import io.github.jorgevieirah.ordoia.ui.components.OrdoBackground
import io.github.jorgevieirah.ordoia.ui.onboarding.OnboardingRoute
import io.github.jorgevieirah.ordoia.ui.theme.OrdoIATheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OrdoRoot(viewModel) { dark ->
                // Ícones da barra de status claros no tema escuro e escuros no tema claro.
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
        }
    }
}

@Composable
private fun OrdoRoot(viewModel: MainViewModel, onDarkThemeChange: (Boolean) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dark = (state as? MainViewModel.UiState.Ready)?.appearance?.darkTheme ?: true
    LaunchedEffect(dark) { onDarkThemeChange(dark) }
    when (val s = state) {
        // Enquanto lê o perfil, mostra só o fundo, para não piscar a tela errada.
        MainViewModel.UiState.Loading -> OrdoIATheme { OrdoBackground(Modifier.fillMaxSize()) {} }
        MainViewModel.UiState.Onboarding -> OnboardingRoute()
        is MainViewModel.UiState.Ready -> OrdoIATheme(
            darkTheme = s.appearance.darkTheme,
            glass = s.appearance.glass,
            accent = s.accent,
        ) {
            OrdoApp(inboxCount = s.inboxCount, nickname = s.nickname)
        }
    }
}
