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
package io.github.jorgevieirah.ordoia.ui.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EventUpcoming
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.domain.model.Priority
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.ui.components.EmptyState
import io.github.jorgevieirah.ordoia.ui.components.GlassCard
import io.github.jorgevieirah.ordoia.ui.components.ScreenHeader
import io.github.jorgevieirah.ordoia.ui.format.Labels
import io.github.jorgevieirah.ordoia.ui.theme.listColor
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun InboxRoute(
    snackbar: SnackbarHostState,
    onOpenTask: (String) -> Unit,
    viewModel: InboxViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            val undo = resources.getString(R.string.action_undo)
            scope.launch {
                when (message) {
                    is InboxViewModel.Message.Moved -> {
                        val text = resources.getString(R.string.msg_moved_to_list, message.listName)
                        if (snackbar.showSnackbar(text, undo, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                            viewModel.undoMove(message.taskId)
                        }
                    }
                    is InboxViewModel.Message.Deleted -> {
                        val text = resources.getString(R.string.msg_deleted)
                        if (snackbar.showSnackbar(text, undo, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                            viewModel.undoDelete(message.taskId)
                        }
                    }
                }
            }
        }
    }

    InboxScreen(
        state = state,
        today = viewModel.today,
        onOpenTask = onOpenTask,
        onMove = viewModel::moveToList,
        onDue = viewModel::setDue,
        onCyclePriority = viewModel::cyclePriority,
        onDelete = viewModel::delete,
    )
}

@Composable
fun InboxScreen(
    state: InboxViewModel.UiState,
    today: LocalDate,
    onOpenTask: (String) -> Unit,
    onMove: (TaskItem, TaskList) -> Unit,
    onDue: (TaskItem, LocalDate?) -> Unit,
    onCyclePriority: (TaskItem) -> Unit,
    onDelete: (TaskItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = state.tasks.size
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item(key = "header") {
            ScreenHeader(
                title = stringResource(R.string.title_inbox),
                subtitle = if (count > 0) pluralStringResource(R.plurals.inbox_to_organize, count, count) else null,
            )
        }
        if (count > 0) {
            item(key = "hint") {
                Text(
                    stringResource(R.string.inbox_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                )
            }
        }
        items(state.tasks, key = { it.id }) { task ->
            InboxCard(
                task = task,
                lists = state.lists,
                today = today,
                onOpen = { onOpenTask(task.id) },
                onMove = { onMove(task, it) },
                onDue = { onDue(task, it) },
                onCyclePriority = { onCyclePriority(task) },
                onDelete = { onDelete(task) },
            )
        }
        if (!state.loading && count == 0) {
            item(key = "empty") {
                EmptyState(Icons.Rounded.Inbox, stringResource(R.string.inbox_empty_title), stringResource(R.string.inbox_empty_text))
            }
        }
    }
}

@Composable
private fun InboxCard(
    task: TaskItem,
    lists: List<TaskList>,
    today: LocalDate,
    onOpen: () -> Unit,
    onMove: (TaskList) -> Unit,
    onDue: (LocalDate?) -> Unit,
    onCyclePriority: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    GlassCard(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        ) {
            Text(task.title, style = MaterialTheme.typography.bodyLarge)
            task.dueDate?.let { due ->
                val late = due.isBefore(today)
                Text(
                    Labels.day(due, today),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (late) colors.error else colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        FlowRow(
            Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            lists.forEach { list ->
                AssistChip(
                    onClick = { onMove(list) },
                    label = { Text(list.name) },
                    leadingIcon = { Box(Modifier.size(10.dp).background(listColor(list.color), CircleShape)) },
                )
            }
            AssistChip(
                onClick = { onDue(today) },
                label = { Text(stringResource(R.string.due_today)) },
                leadingIcon = { Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
            AssistChip(
                onClick = { onDue(today.plusDays(1)) },
                label = { Text(stringResource(R.string.due_tomorrow)) },
                leadingIcon = { Icon(Icons.Rounded.EventUpcoming, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
            val prioColor = when (task.priority) {
                Priority.HIGH -> colors.error
                Priority.MEDIUM -> colors.primary
                else -> colors.onSurfaceVariant
            }
            AssistChip(
                onClick = onCyclePriority,
                label = { Text(priorityLabel(task.priority)) },
                leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(18.dp)) },
                colors = AssistChipDefaults.assistChipColors(labelColor = prioColor, leadingIconContentColor = prioColor),
                border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = if (task.priority == Priority.NONE) colors.outline else prioColor),
            )
            AssistChip(
                onClick = onDelete,
                label = { Text(stringResource(R.string.action_delete)) },
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }
    }
}

@Composable
fun priorityLabel(priority: Priority): String = stringResource(
    when (priority) {
        Priority.NONE -> R.string.priority_chip_none
        Priority.HIGH -> R.string.priority_high
        Priority.MEDIUM -> R.string.priority_medium
        Priority.LOW -> R.string.priority_low
    },
)

