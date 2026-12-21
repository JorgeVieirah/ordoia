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
package io.github.jorgevieirah.ordoia.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.domain.model.DeleteListMode
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.ui.components.EmptyState
import io.github.jorgevieirah.ordoia.ui.components.GlassCard
import io.github.jorgevieirah.ordoia.ui.components.QuickField
import io.github.jorgevieirah.ordoia.ui.components.TaskRow
import io.github.jorgevieirah.ordoia.ui.components.glass
import io.github.jorgevieirah.ordoia.ui.format.countLabel
import io.github.jorgevieirah.ordoia.ui.lists.ListColorPicker
import io.github.jorgevieirah.ordoia.ui.lists.MAX_LIST_NAME
import io.github.jorgevieirah.ordoia.ui.theme.LocalGlass
import io.github.jorgevieirah.ordoia.ui.theme.listColor
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun ListDetailRoute(
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onOpenTask: (String) -> Unit,
    onArchived: (String) -> Unit,
    onDeleted: () -> Unit,
    viewModel: ListDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val quick by viewModel.quick.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var menuOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            when (message) {
                ListDetailViewModel.Message.Captured ->
                    scope.launch { snackbar.showSnackbar(resources.getString(R.string.msg_captured)) }
                is ListDetailViewModel.Message.Completed -> scope.launch {
                    val result = snackbar.showSnackbar(
                        resources.getString(R.string.msg_completed),
                        resources.getString(R.string.action_undo),
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoComplete(message.taskId)
                }
                is ListDetailViewModel.Message.Archived -> onArchived(message.listId)
                ListDetailViewModel.Message.Deleted -> onDeleted()
            }
        }
    }

    // Lista apagada por outro caminho: volta para Listas.
    LaunchedEffect(state.loading, state.list) {
        if (!state.loading && state.list == null) onBack()
    }

    val list = state.list ?: return
    ListDetailScreen(
        list = list,
        state = state,
        today = viewModel.today,
        quick = quick,
        onBack = onBack,
        onMenu = { menuOpen = true },
        onQuickChange = viewModel::onQuickChange,
        onQuickSubmit = viewModel::submitQuick,
        onToggle = viewModel::toggle,
        onOpenTask = onOpenTask,
    )
    if (menuOpen) {
        ListMenuSheet(
            list = list,
            taskCount = state.taskCount,
            onRename = viewModel::rename,
            onColor = viewModel::setColor,
            onArchive = {
                menuOpen = false
                viewModel.archive()
            },
            onDelete = { mode ->
                menuOpen = false
                viewModel.delete(mode)
            },
            onDismiss = { menuOpen = false },
        )
    }
}

@Composable
fun ListDetailScreen(
    list: TaskList,
    state: ListDetailViewModel.UiState,
    today: LocalDate,
    quick: String,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    onQuickChange: (String) -> Unit,
    onQuickSubmit: () -> Unit,
    onToggle: (TaskItem) -> Unit,
    onOpenTask: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var showDone by rememberSaveable { mutableStateOf(false) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item(key = "top") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(list.name, style = MaterialTheme.typography.headlineSmall, color = listColor(list.color))
                    Text(
                        countLabel(state.open.size, R.string.lists_open_none, R.plurals.lists_open),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onMenu) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.list_menu))
                }
            }
        }
        item(key = "quick") {
            QuickField(quick, stringResource(R.string.list_quick_placeholder), onQuickChange, onQuickSubmit)
        }
        if (state.open.isNotEmpty()) {
            item(key = "open") {
                SectionTitle(stringResource(R.string.section_title_count, stringResource(R.string.list_section_open), state.open.size))
                TaskCard(state.open, today, onToggle, onOpenTask)
            }
        }
        if (state.done.isNotEmpty()) {
            item(key = "done") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { showDone = !showDone }
                        .heightIn(min = 48.dp)
                        .padding(start = 16.dp, end = 12.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.section_title_count, stringResource(R.string.list_section_done), state.done.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        if (showDone) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = stringResource(if (showDone) R.string.list_hide_done else R.string.list_show_done),
                        tint = colors.onSurfaceVariant,
                    )
                }
                if (showDone) TaskCard(state.done, today, onToggle, onOpenTask)
            }
        }
        if (state.open.isEmpty() && state.done.isEmpty()) {
            item(key = "empty") {
                EmptyState(Icons.Rounded.Checklist, stringResource(R.string.list_empty_title), stringResource(R.string.list_empty_text))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun TaskCard(tasks: List<TaskItem>, today: LocalDate, onToggle: (TaskItem) -> Unit, onOpenTask: (String) -> Unit) {
    val glass = LocalGlass.current
    GlassCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        tasks.forEachIndexed { index, task ->
            if (index > 0) HorizontalDivider(color = glass.separator)
            // Dentro da lista o nome da lista não se repete em cada linha.
            TaskRow(
                task = task.copy(listName = null),
                today = today,
                onComplete = { onToggle(task) },
                onOpen = { onOpenTask(task.id) },
            )
        }
    }
}

/** Menu da lista (H15): renomear, mudar a cor, arquivar ou excluir. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListMenuSheet(
    list: TaskList,
    taskCount: Int,
    onRename: (String) -> Unit,
    onColor: (Int) -> Unit,
    onArchive: () -> Unit,
    onDelete: (DeleteListMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val glass = LocalGlass.current
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by rememberSaveable { mutableStateOf(list.name) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    // O nome salva ao fechar o painel ou ao confirmar no teclado; vazio mantém o anterior.
    val close = {
        onRename(name)
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = sheetState,
        containerColor = glass.sheet,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 28.dp).imePadding()) {
            if (!confirming) {
                Text(stringResource(R.string.list_menu_title), style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_LIST_NAME) },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onRename(name) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = glass.card,
                        focusedContainerColor = glass.card,
                        unfocusedBorderColor = glass.border,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
                Text(
                    stringResource(R.string.list_menu_color),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                )
                ListColorPicker(selected = list.color, onPick = onColor)
                Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuAction(Icons.Rounded.Archive, stringResource(R.string.list_archive), colors.onSurface) {
                        onRename(name)
                        onArchive()
                    }
                    MenuAction(Icons.Rounded.Delete, stringResource(R.string.list_delete), colors.error) {
                        // Lista vazia sai direto; com tarefas, pergunta o que fazer com elas.
                        if (taskCount == 0) onDelete(DeleteListMode.MOVE_TASKS_TO_INBOX) else confirming = true
                    }
                }
            } else {
                Text(stringResource(R.string.list_delete_title, list.name), style = MaterialTheme.typography.titleLarge)
                Text(
                    pluralStringResource(R.plurals.list_delete_text, taskCount, taskCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
                )
                Button(
                    onClick = { onDelete(DeleteListMode.MOVE_TASKS_TO_INBOX) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.list_delete_move)) }
                OutlinedButton(
                    onClick = { onDelete(DeleteListMode.DELETE_TASKS) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.error),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.list_delete_all)) }
                TextButton(
                    onClick = { confirming = false },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.action_cancel)) }
            }
        }
    }
}

@Composable
private fun MenuAction(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Text(label, style = MaterialTheme.typography.titleSmall, color = color)
    }
}
