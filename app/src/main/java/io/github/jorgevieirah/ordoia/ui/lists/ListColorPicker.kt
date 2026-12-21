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
package io.github.jorgevieirah.ordoia.ui.lists

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.ui.theme.ListPalette
import io.github.jorgevieirah.ordoia.ui.theme.listColor

/** Nomes das cores de [ListPalette], na mesma ordem, para leitores de tela. */
private val colorNames = listOf(
    R.string.color_blue,
    R.string.color_orange,
    R.string.color_purple,
    R.string.color_green,
    R.string.color_pink,
)

/** Bolinhas de cor para escolher a cor de uma lista. */
@Composable
fun ListColorPicker(selected: Int?, onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ListPalette.forEachIndexed { index, stored ->
            val isSelected = stored == selected
            val description = stringResource(R.string.list_color_item, stringResource(colorNames[index]))
            Box(
                Modifier
                    .size(48.dp)
                    .border(3.dp, if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                    .padding(6.dp)
                    .background(listColor(stored), CircleShape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onPick(stored) })
                    .semantics { contentDescription = description },
            )
        }
    }
}
