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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Cores das listas (A2). O banco guarda a cor do tema claro; no tema escuro
 * a tela usa o tom claro correspondente, que tem contraste sobre o fundo escuro.
 */
private val darkVariants: Map<Int, Color> = mapOf(
    0xFF005CBD.toInt() to Color(0xFFACC7FF), // Trabalho, azul
    0xFF994700.toInt() to Color(0xFFFFB68A), // Faculdade, laranja
    0xFF8622D9.toInt() to Color(0xFFDEB7FF), // Outros projetos, roxo
    0xFF006D3A.toInt() to Color(0xFF7DD88E), // verde
    0xFFB02F5D.toInt() to Color(0xFFFFB1C4), // rosa
)

/** Cores que a pessoa pode escolher para uma lista, na ordem do protótipo. */
val ListPalette: List<Int> = darkVariants.keys.toList()

@Composable
fun listColor(stored: Int?): Color {
    if (stored == null) return MaterialTheme.colorScheme.outline
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (isDark) darkVariants[stored] ?: Color(stored) else Color(stored)
}
