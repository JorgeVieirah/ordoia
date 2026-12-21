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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.ui.components.EmptyState
import io.github.jorgevieirah.ordoia.ui.components.ScreenHeader
import io.github.jorgevieirah.ordoia.ui.components.glass
import io.github.jorgevieirah.ordoia.ui.format.countLabel
import io.github.jorgevieirah.ordoia.ui.theme.ListPalette
import io.github.jorgevieirah.ordoia.ui.theme.LocalGlass
import io.github.jorgevieirah.ordoia.ui.theme.listColor
import kotlinx.coroutines.launch

@Composable
fun ListsRoute(
    snackbar: SnackbarHostState,
    onOpenList: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    viewModel: ListsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var newListOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            val text = when (message) {
                is ListsViewModel.Message.Created -> resources.getString(R.string.msg_list_created)
                is ListsViewModel.Message.Unarchived -> resources.getString(R.string.msg_list_unarchived)
            }
            scope.launch { snackbar.showSnackbar(text) }
        }
    }

    ListsScreen(
        state = state,
        onOpenList = onOpenList,
        onOpenTag = onOpenTag,
        onNewList = { newListOpen = true },
        onUnarchive = viewModel::unarchive,
    )
    if (newListOpen) {
        NewListSheet(onCreate = viewModel::create, onDismiss = { newListOpen = false })
    }
}

@Composable
fun ListsScreen(
    state: ListsViewModel.UiState,
    onOpenList: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    onNewList: () -> Unit,
    onUnarchive: (TaskList) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = stringResource(R.string.title_lists),
                subtitle = if (state.loading) null else countLabel(state.lists.size, R.string.lists_count_none, R.plurals.lists_count),
            )
        }
        items(state.lists, key = { it.list.id }) { card ->
            ListCardRow(card, onClick = { onOpenList(card.list.id) })
        }
        if (!state.loading && state.lists.isEmpty()) {
            item(key = "empty") {
                EmptyState(Icons.Rounded.Folder, stringResource(R.string.lists_empty_title), stringResource(R.string.lists_empty_text))
            }
        }
        item(key = "new") {
            OutlinedButton(
                onClick = onNewList,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text(stringResource(R.string.lists_new))
            }
        }
        if (state.tags.isNotEmpty()) {
            item(key = "tags") {
                SectionLabel(stringResource(R.string.lists_tags))
                FlowRow(
                    Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.tags.forEach { item ->
                        AssistChip(
                            onClick = { onOpenTag(item.tag.id) },
                            label = {
                                Row {
                                    Text("#" + item.tag.name, color = colors.primary)
                                    Text(
                                        item.openCount.toString(),
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
        if (state.archived.isNotEmpty()) {
            item(key = "archived-title") {
                SectionLabel(stringResource(R.string.lists_archived, state.archived.size))
            }
            items(state.archived, key = { "archived-" + it.id }) { list ->
                ArchivedRow(list, onUnarchive = { onUnarchive(list) })
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun ListCardRow(card: ListsViewModel.ListCard, onClick: () -> Unit) {
    val glass = LocalGlass.current
    val tint = listColor(card.list.color)
    val shape = RoundedCornerShape(16.dp)
    val open = card.list.openTaskCount
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .glass(shape)
            .background(tint.copy(alpha = if (glass.enabled) 0.16f else 0.10f), shape)
            .clickable(onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(Icons.Rounded.Folder, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f)) {
            Text(card.list.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(
                    R.string.lists_card_counts,
                    countLabel(open, R.string.lists_open_none, R.plurals.lists_open),
                    card.todayCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
private fun ArchivedRow(list: TaskList, onUnarchive: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .glass(RoundedCornerShape(16.dp))
            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(10.dp).background(listColor(list.color), CircleShape))
        Text(list.name, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        AssistChip(
            onClick = onUnarchive,
            label = { Text(stringResource(R.string.action_unarchive)) },
            leadingIcon = { Icon(Icons.Rounded.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp)) },
        )
    }
}

/** Painel "Nova lista": nome e cor (H14). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewListSheet(onCreate: (String, Int) -> Boolean, onDismiss: () -> Unit) {
    val glass = LocalGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableIntStateOf(ListPalette.first()) }
    val focus = remember { FocusRequester() }
    val submit = { if (onCreate(name, color)) onDismiss() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glass.sheet,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 28.dp).imePadding()) {
            Text(stringResource(R.string.new_list_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.new_list_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(MAX_LIST_NAME) },
                placeholder = { Text(stringResource(R.string.new_list_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = glass.card,
                    focusedContainerColor = glass.card,
                    unfocusedBorderColor = glass.border,
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            ListColorPicker(selected = color, onPick = { color = it }, modifier = Modifier.padding(top = 16.dp))
            Button(
                onClick = { submit() },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp).heightIn(min = 52.dp),
            ) { Text(stringResource(R.string.action_create_list)) }
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
}

/** Limite do nome de lista nos campos de texto. */
const val MAX_LIST_NAME = 40
