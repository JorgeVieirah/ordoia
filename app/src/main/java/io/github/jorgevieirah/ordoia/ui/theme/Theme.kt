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
package io.github.jorgevieirah.ordoia.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Cores do efeito vidro (A2): fundo com manchas de cor e cartões translúcidos.
 * Sem vidro, os cartões usam as cores sólidas do Material 3.
 */
@Immutable
data class GlassColors(
    val enabled: Boolean,
    val background: Color,
    val card: Color,
    val border: Color,
    val separator: Color,
    val sheet: Color,
    val blobs: List<Color>,
)

private val DarkGlass = GlassColors(
    enabled = true,
    background = Color(0xFF0D0E1C),
    card = Color.White.copy(alpha = 0.07f),
    border = Color.White.copy(alpha = 0.13f),
    separator = Color.White.copy(alpha = 0.09f),
    sheet = Color(0xFF1E1F34).copy(alpha = 0.92f),
    blobs = listOf(
        Color(0xFF3D4FD4).copy(alpha = 0.55f),
        Color(0xFF8622D9).copy(alpha = 0.38f),
        Color(0xFF005CBD).copy(alpha = 0.35f),
    ),
)

private val LightGlass = GlassColors(
    enabled = true,
    background = Color(0xFFEEF0FF),
    card = Color.White.copy(alpha = 0.55f),
    border = Color.White.copy(alpha = 0.8f),
    separator = Color(0xFF1B1B1F).copy(alpha = 0.08f),
    sheet = Color.White.copy(alpha = 0.92f),
    blobs = listOf(
        Color(0xFF3D4FD4).copy(alpha = 0.30f),
        Color(0xFF8622D9).copy(alpha = 0.22f),
        Color(0xFF005CBD).copy(alpha = 0.22f),
    ),
)

val LocalGlass = staticCompositionLocalOf { DarkGlass }

/**
 * Tema do OrdoIA. O padrão é escuro com vidro, como aprovado na A2.
 * A troca de tema e de vidro nas Configurações chega num PR seguinte.
 */
@Composable
fun OrdoIATheme(
    darkTheme: Boolean = true,
    glass: Boolean = true,
    accent: Accent = Accent.DEFAULT,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) DarkColors else LightColors
    val colors = if (darkTheme) {
        base.copy(primary = accent.dark, onPrimary = accent.onDark)
    } else {
        base.copy(primary = accent.light)
    }
    val glassColors = when {
        glass && darkTheme -> DarkGlass
        glass -> LightGlass
        else -> GlassColors(
            enabled = false,
            background = colors.surface,
            card = colors.surfaceContainer,
            border = Color.Transparent,
            separator = colors.outlineVariant,
            sheet = colors.surfaceContainerLow,
            blobs = emptyList(),
        )
    }
    CompositionLocalProvider(LocalGlass provides glassColors) {
        MaterialTheme(colorScheme = colors, typography = OrdoTypography, content = content)
    }
}
