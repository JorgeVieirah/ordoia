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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.ui.components.GlassCard
import io.github.jorgevieirah.ordoia.ui.components.OrdoBackground
import io.github.jorgevieirah.ordoia.ui.theme.Accent
import io.github.jorgevieirah.ordoia.ui.theme.LocalGlass
import io.github.jorgevieirah.ordoia.ui.theme.OrdoIATheme
import io.github.jorgevieirah.ordoia.ui.theme.listColor

@Composable
fun OnboardingRoute(viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lists by viewModel.startLists.collectAsStateWithLifecycle()
    // A cor escolhida já aparece na própria tela, antes de gravar.
    OrdoIATheme(accent = state.accent) {
        OnboardingScreen(
            state = state,
            startLists = lists,
            onNameChange = viewModel::onNameChange,
            onAccentChange = viewModel::onAccentChange,
            onStart = viewModel::start,
            onSkip = viewModel::skip,
        )
    }
}

@Composable
fun OnboardingScreen(
    state: OnboardingViewModel.UiState,
    startLists: List<TaskList>,
    onNameChange: (String) -> Unit,
    onAccentChange: (Accent) -> Unit,
    onStart: () -> Unit,
    onSkip: () -> Unit,
) {
    val glass = LocalGlass.current
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    OrdoBackground(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(colors.primary, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(36.dp))
            }
            Text(
                stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
            )
            Text(
                stringResource(R.string.onboarding_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )

            SectionLabel(stringResource(R.string.onboarding_name_label), top = 28.dp)
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                placeholder = { Text(stringResource(R.string.onboarding_name_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = glass.card,
                    focusedContainerColor = glass.card,
                    unfocusedBorderColor = glass.border,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            SectionLabel(stringResource(R.string.onboarding_accent_label))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Accent.entries.forEach { accent ->
                    val selected = accent == state.accent
                    val description = stringResource(R.string.onboarding_accent_item, accent.label)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .border(3.dp, if (selected) colors.onSurface else Color.Transparent, CircleShape)
                            .padding(5.dp)
                            .background(accent.dark, CircleShape)
                            .selectable(selected = selected, role = Role.RadioButton, onClick = { onAccentChange(accent) })
                            .semantics { contentDescription = description },
                    )
                }
            }

            SectionLabel(stringResource(R.string.onboarding_lists_label))
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    startLists.forEach { list ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.heightIn(min = 44.dp),
                        ) {
                            Box(Modifier.size(10.dp).background(listColor(list.color), CircleShape))
                            Text(list.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            Text(
                stringResource(R.string.onboarding_lists_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 32.dp)) {
                OutlinedButton(
                    onClick = onSkip,
                    enabled = !state.saving,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.onboarding_skip)) }
                Button(
                    onClick = onStart,
                    enabled = !state.saving,
                    modifier = Modifier.weight(2f).heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.onboarding_start)) }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, top: androidx.compose.ui.unit.Dp = 20.dp) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = top, bottom = 8.dp),
    )
}

@Preview
@Composable
private fun OnboardingPreview() {
    OrdoIATheme {
        OnboardingScreen(
            state = OnboardingViewModel.UiState(name = "Jorge"),
            startLists = listOf(
                TaskList("1", "Trabalho", 0xFF005CBD.toInt(), 0, false),
                TaskList("2", "Faculdade (IC)", 0xFF994700.toInt(), 1, false),
                TaskList("3", "Outros projetos", 0xFF8622D9.toInt(), 2, false),
            ),
            onNameChange = {}, onAccentChange = {}, onStart = {}, onSkip = {},
        )
    }
}
