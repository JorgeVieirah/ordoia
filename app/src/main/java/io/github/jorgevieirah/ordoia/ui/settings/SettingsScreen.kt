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
package io.github.jorgevieirah.ordoia.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.ui.components.GlassCard
import io.github.jorgevieirah.ordoia.ui.theme.Accent
import io.github.jorgevieirah.ordoia.ui.theme.LocalGlass

@Composable
fun SettingsRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val name by viewModel.name.collectAsStateWithLifecycle()
    val leave = {
        viewModel.flushName()
        onBack()
    }
    BackHandler(onBack = leave)
    SettingsScreen(
        state = state,
        name = name ?: state.nickname,
        onBack = leave,
        onNameChange = viewModel::onNameChange,
        onAccent = viewModel::setAccent,
        onDarkTheme = viewModel::setDarkTheme,
        onGlass = viewModel::setGlass,
        onErase = viewModel::eraseAll,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsViewModel.UiState,
    name: String,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onAccent: (Accent) -> Unit,
    onDarkTheme: (Boolean) -> Unit,
    onGlass: (Boolean) -> Unit,
    onErase: (String) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalGlass.current
    val focus = LocalFocusManager.current
    var eraseOpen by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val version = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    Column(modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(
                stringResource(R.string.title_settings),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
        ) {
            SectionLabel(stringResource(R.string.settings_profile))
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = onNameChange,
                        label = { Text(stringResource(R.string.settings_name_label)) },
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
                    Text(
                        stringResource(R.string.onboarding_accent_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Accent.entries.forEach { accent ->
                            val selected = accent == state.accent
                            val description = stringResource(R.string.onboarding_accent_item, accent.label)
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .border(3.dp, if (selected) colors.onSurface else Color.Transparent, CircleShape)
                                    .padding(5.dp)
                                    .background(if (state.appearance.darkTheme) accent.dark else accent.light, CircleShape)
                                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onAccent(accent) })
                                    .semantics { contentDescription = description },
                            )
                        }
                    }
                }
            }

            SectionLabel(stringResource(R.string.settings_appearance))
            GlassCard(Modifier.fillMaxWidth()) {
                SwitchRow(
                    title = stringResource(R.string.settings_dark_theme),
                    hint = stringResource(R.string.settings_dark_theme_hint),
                    checked = state.appearance.darkTheme,
                    onChange = onDarkTheme,
                )
                HorizontalDivider(color = glass.separator)
                SwitchRow(
                    title = stringResource(R.string.settings_glass),
                    hint = stringResource(R.string.settings_glass_hint),
                    checked = state.appearance.glass,
                    onChange = onGlass,
                )
            }

            SectionLabel(stringResource(R.string.settings_data))
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        stringResource(R.string.settings_data_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { eraseOpen = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                        border = BorderStroke(1.dp, colors.error),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                        Text(stringResource(R.string.settings_erase))
                    }
                }
            }

            Text(
                stringResource(R.string.settings_about, version),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            )
        }
    }

    if (eraseOpen) {
        EraseDialog(
            onConfirm = { typed -> if (onErase(typed)) eraseOpen = false },
            onDismiss = { eraseOpen = false },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun SwitchRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // O toque é tratado pela linha inteira; o Switch só mostra o estado.
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Confirmação de apagar tudo: só libera com APAGAR digitado (A2). */
@Composable
private fun EraseDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var typed by rememberSaveable { mutableStateOf("") }
    val ready = SettingsViewModel.isConfirmation(typed)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = colors.error) },
        title = { Text(stringResource(R.string.erase_title)) },
        text = {
            Column {
                Text(stringResource(R.string.erase_text, SettingsViewModel.CONFIRM_WORD))
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    placeholder = { Text(SettingsViewModel.CONFIRM_WORD) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (ready) onConfirm(typed) }),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(typed) },
                enabled = ready,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
            ) { Text(stringResource(R.string.erase_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
