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

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

// Tema Material 3 da frente A2, gerado a partir da semente #3F51D6.

val LightColors = lightColorScheme(
    primary = Color(0xFF3D4FD4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDFE0FF),
    onPrimaryContainer = Color(0xFF000B62),
    secondaryContainer = Color(0xFFE0E0F9),
    onSecondaryContainer = Color(0xFF181A2C),
    tertiaryContainer = Color(0xFFFFD7F0),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    background = Color(0xFFFFFBFF),
    surface = Color(0xFFFFFBFF),
    surfaceContainer = Color(0xFFF0EDF1),
    surfaceContainerLow = Color(0xFFF6F2F7),
    onSurface = Color(0xFF1B1B1F),
    onBackground = Color(0xFF1B1B1F),
    onSurfaceVariant = Color(0xFF46464F),
    outline = Color(0xFF777680),
    outlineVariant = Color(0xFFC7C5D0),
    inverseSurface = Color(0xFF303034),
    inverseOnSurface = Color(0xFFF3EFF4),
    inversePrimary = Color(0xFFBCC2FF),
)

val DarkColors = darkColorScheme(
    primary = Color(0xFFBCC2FF),
    onPrimary = Color(0xFF00189A),
    primaryContainer = Color(0xFF1F33BC),
    onPrimaryContainer = Color(0xFFDFE0FF),
    secondaryContainer = Color(0xFF444559),
    onSecondaryContainer = Color(0xFFE0E0F9),
    tertiaryContainer = Color(0xFF5E3C54),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    background = Color(0xFF1B1B1F),
    surface = Color(0xFF1B1B1F),
    surfaceContainer = Color(0xFF2A2A2D),
    surfaceContainerLow = Color(0xFF1F1F23),
    onSurface = Color(0xFFE4E1E6),
    onBackground = Color(0xFFE4E1E6),
    onSurfaceVariant = Color(0xFFC7C5D0),
    outline = Color(0xFF90909A),
    outlineVariant = Color(0xFF46464F),
    inverseSurface = Color(0xFFE4E1E6),
    inverseOnSurface = Color(0xFF303034),
    inversePrimary = Color(0xFF3D4FD4),
)

/**
 * Cores de destaque oferecidas no primeiro uso (H03). O perfil guarda [light];
 * no tema escuro o app usa [dark], que tem contraste bom sobre o fundo escuro.
 */
enum class Accent(val label: String, val light: Color, val dark: Color, val onDark: Color) {
    INDIGO("Índigo", Color(0xFF3D4FD4), Color(0xFFBCC2FF), Color(0xFF00189A)),
    AZUL("Azul", Color(0xFF005CBD), Color(0xFFACC7FF), Color(0xFF002F65)),
    ROXO("Roxo", Color(0xFF8622D9), Color(0xFFDEB7FF), Color(0xFF4A0080)),
    ROSA("Rosa", Color(0xFFB02F5D), Color(0xFFFFB1C4), Color(0xFF65002E)),
    VERDE("Verde", Color(0xFF006D3A), Color(0xFF7DD88E), Color(0xFF00391A));

    val storedValue: Int get() = light.toArgb()

    companion object {
        val DEFAULT = INDIGO
        fun fromStored(value: Int?): Accent = entries.firstOrNull { it.storedValue == value } ?: DEFAULT
    }
}
