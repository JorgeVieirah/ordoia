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
package io.github.jorgevieirah.ordoia.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jorgevieirah.ordoia.ui.theme.LocalGlass

/** Fundo do app: cor base e três manchas de cor suaves (efeito vidro). */
@Composable
fun OrdoBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val glass = LocalGlass.current
    // Posição (x, y) e raio de cada mancha, relativos à tela, como no protótipo.
    val spots = listOf(Triple(0.12f, 0.08f, 0.42f), Triple(0.95f, 0.38f, 0.38f), Triple(0.20f, 0.92f, 0.45f))
    Box(
        modifier = modifier
            .background(glass.background)
            .drawBehind {
                val diag = kotlin.math.hypot(size.width, size.height)
                glass.blobs.zip(spots).forEach { (color, spot) ->
                    val (x, y, r) = spot
                    val center = Offset(size.width * x, size.height * y)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(color, Color.Transparent),
                            center = center,
                            radius = diag * r,
                        ),
                    )
                }
            },
        content = content,
    )
}

/** Modificador de cartão de vidro: fundo translúcido, borda clara e cantos arredondados. */
@Composable
fun Modifier.glass(shape: Shape = RoundedCornerShape(16.dp)): Modifier {
    val glass = LocalGlass.current
    return this
        .clip(shape)
        .background(glass.card, shape)
        .border(1.dp, glass.border, shape)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.glass(RoundedCornerShape(corner)), content = content)
}
