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
package io.github.jorgevieirah.ordoia.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.domain.model.NextOccurrence
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.ui.components.CompleteCircle
import io.github.jorgevieirah.ordoia.ui.components.GlassCard
import io.github.jorgevieirah.ordoia.ui.components.TaskRow
import io.github.jorgevieirah.ordoia.ui.components.glass
import io.github.jorgevieirah.ordoia.ui.format.Labels
import io.github.jorgevieirah.ordoia.ui.theme.LocalGlass
import io.github.jorgevieirah.ordoia.ui.theme.listColor
import java.time.LocalDate
import kotlinx.coroutines.launch

enum class TodayView { LISTA, WIDGETS }

@Composable
fun TodayRoute(
    nickname: String?,
    snackbar: SnackbarHostState,
    onOpenInbox: () -> Unit,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val quick by viewModel.quick.collectAsStateWithLifecycle()
    var view by rememberSaveable { mutableStateOf(TodayView.WIDGETS) }
    var reschedule by remember { mutableStateOf<NextOccurrence?>(null) }
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val today = viewModel.today

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            val undo = resources.getString(R.string.action_undo)
            when (message) {
                is TodayViewModel.Message.Completed -> {
                    val next = message.next
                    if (next?.needsReschedule == true) reschedule = next
                    val text = when {
                        next != null -> resources.getString(R.string.msg_completed_next, Labels.relative(next.dueDate, today))
                        message.withSubtasks -> resources.getString(R.string.msg_completed_with_subtasks)
                        else -> resources.getString(R.string.msg_completed)
                    }
                    scope.launch {
                        val result = snackbar.showSnackbar(text, undo, duration = SnackbarDuration.Short)
                        if (result == SnackbarResult.ActionPerformed) {
                            reschedule = null
                            viewModel.undoComplete(message.taskId)
                        }
                    }
                }
                is TodayViewModel.Message.Postponed -> scope.launch {
                    val result = snackbar.showSnackbar(resources.getString(R.string.msg_postponed), undo, duration = SnackbarDuration.Short)
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoPostpone(message.taskId, message.previousDue)
                }
                TodayViewModel.Message.Captured -> scope.launch {
                    snackbar.showSnackbar(resources.getString(R.string.msg_captured), duration = SnackbarDuration.Short)
                }
            }
        }
    }

    TodayScreen(
        state = state,
        today = today,
        nickname = nickname,
        quick = quick,
        view = view,
        onViewChange = { view = it },
        onQuickChange = viewModel::onQuickChange,
        onQuickSubmit = viewModel::submitQuick,
        onComplete = viewModel::complete,
        onPostpone = viewModel::postpone,
        onOpenInbox = onOpenInbox,
    )

    reschedule?.let { next ->
        RescheduleDialog(
            next = next,
            today = today,
            onAccept = {
                viewModel.acceptSuggestedDate(next)
                reschedule = null
            },
            onDismiss = { reschedule = null },
        )
    }
}

@Composable
fun TodayScreen(
    state: TodayViewModel.UiState,
    today: LocalDate,
    nickname: String?,
    quick: String,
    view: TodayView,
    onViewChange: (TodayView) -> Unit,
    onQuickChange: (String) -> Unit,
    onQuickSubmit: () -> Unit,
    onComplete: (TaskItem) -> Unit,
    onPostpone: (TaskItem) -> Unit,
    onOpenInbox: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
    ) {
        item(key = "header") { Header(today, nickname) }
        item(key = "progress") { Progress(state) }
        item(key = "quick") { QuickField(quick, onQuickChange, onQuickSubmit) }
        item(key = "mode") { ViewSwitch(view, onViewChange) }
        when (view) {
            TodayView.WIDGETS -> widgets(state, today, onComplete, onOpenInbox)
            TodayView.LISTA -> {
                section("overdue", R.string.section_overdue, state.overdue, today, onComplete, onPostpone, isOverdue = true)
                section("today", R.string.section_today, state.dueToday, today, onComplete, onPostpone, isOverdue = false)
            }
        }
        if (state.isEmpty) item(key = "empty") { EmptyToday() }
    }
}

@Composable
private fun Header(today: LocalDate, nickname: String?) {
    val date = Labels.longDay(today)
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
        Text(stringResource(R.string.title_today), style = MaterialTheme.typography.headlineMedium)
        Text(
            if (nickname.isNullOrBlank()) date else stringResource(R.string.today_subtitle, nickname, date),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Progress(state: TodayViewModel.UiState) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                stringResource(R.string.today_done_of_total, state.doneCount, state.totalCount),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (state.overdue.isNotEmpty()) {
                Text(
                    pluralLate(state.overdue.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.error,
                )
            }
        }
        LinearProgressIndicator(
            progress = { state.progress },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp),
            color = colors.primary,
            trackColor = colors.primaryContainer,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun pluralLate(count: Int): String = pluralStringResource(R.plurals.today_late, count, count)

@Composable
private fun QuickField(text: String, onChange: (String) -> Unit, onSubmit: () -> Unit) {
    val glass = LocalGlass.current
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        placeholder = { Text(stringResource(R.string.today_quick_placeholder)) },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = glass.card,
            focusedContainerColor = glass.card,
            unfocusedBorderColor = glass.border,
        ),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
    )
}

@Composable
private fun ViewSwitch(view: TodayView, onChange: (TodayView) -> Unit) {
    val options = listOf(
        Triple(TodayView.LISTA, R.string.today_view_list, Icons.Rounded.ViewAgenda),
        Triple(TodayView.WIDGETS, R.string.today_view_widgets, Icons.Rounded.GridView),
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
        options.forEachIndexed { index, (option, label, icon) ->
            SegmentedButton(
                selected = view == option,
                onClick = { onChange(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text(stringResource(label)) },
            )
        }
    }
}

private fun LazyListScope.section(
    key: String,
    title: Int,
    tasks: List<TaskItem>,
    today: LocalDate,
    onComplete: (TaskItem) -> Unit,
    onPostpone: (TaskItem) -> Unit,
    isOverdue: Boolean,
) {
    if (tasks.isEmpty()) return
    item(key = "$key-title") {
        Text(
            stringResource(R.string.section_title_count, stringResource(title), tasks.size),
            style = MaterialTheme.typography.titleSmall,
            color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp),
        )
    }
    item(key = "$key-card") {
        val glass = LocalGlass.current
        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            tasks.forEachIndexed { index, task ->
                if (index > 0) HorizontalDivider(color = glass.separator)
                TaskRow(
                    task = task,
                    today = today,
                    showDueToday = false,
                    onComplete = { onComplete(task) },
                    onSnooze = { onPostpone(task) },
                )
            }
        }
    }
}

private fun LazyListScope.widgets(
    state: TodayViewModel.UiState,
    today: LocalDate,
    onComplete: (TaskItem) -> Unit,
    onOpenInbox: () -> Unit,
) {
    item(key = "stats") {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProgressTile(state, Modifier.weight(1f))
            CountTile(
                icon = Icons.Rounded.Schedule,
                count = state.overdue.size,
                label = stringResource(R.string.today_tile_late),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            CountTile(
                icon = Icons.Rounded.Inbox,
                count = state.inboxCount,
                label = stringResource(R.string.today_tile_inbox),
                color = MaterialTheme.colorScheme.primary,
                countColor = MaterialTheme.colorScheme.onSurface,
                onClick = onOpenInbox,
                modifier = Modifier.weight(1f),
            )
        }
    }
    val tiles = state.overdue + state.dueToday
    items(tiles.chunked(2), key = { row -> "tiles-" + row.first().id }) { row ->
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            row.forEach { task -> TaskTile(task, today, { onComplete(task) }, Modifier.weight(1f)) }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProgressTile(state: TodayViewModel.UiState, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalGlass.current
    val percent = (state.progress * 100).toInt()
    Column(
        modifier = modifier.aspectRatio(1f).glass(RoundedCornerShape(22.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.size(60.dp),
                color = colors.primary,
                trackColor = glass.border,
                strokeWidth = 7.dp,
                gapSize = 0.dp,
            )
            Text("$percent%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
        Text(
            stringResource(R.string.today_tile_done, state.doneCount, state.totalCount),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun CountTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    countColor: Color = color,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .aspectRatio(1f)
            .glass(RoundedCornerShape(22.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Text(count.toString(), fontSize = 32.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = countColor)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TaskTile(task: TaskItem, today: LocalDate, onComplete: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val due = task.dueDate
    val meta = when {
        due != null && due.isBefore(today) -> Labels.day(due, today)
        task.subtasksTotal > 0 -> "${task.subtasksDone}/${task.subtasksTotal}"
        else -> Labels.recurrence(task.recurrence)
    }
    Box(modifier.aspectRatio(1f).glass(RoundedCornerShape(24.dp))) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(end = 36.dp),
            ) {
                Box(Modifier.size(8.dp).background(listColor(task.listColor), CircleShape))
                Text(
                    task.listName ?: stringResource(R.string.title_inbox),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                task.title,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(top = 8.dp),
            )
            if (meta != null) {
                Text(
                    meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (due != null && due.isBefore(today)) colors.error else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        CompleteCircle(task, onComplete, Modifier.align(Alignment.TopEnd).padding(2.dp))
    }
}

@Composable
private fun EmptyToday() {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
        Text(
            stringResource(R.string.today_empty_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
        Text(
            stringResource(R.string.today_empty_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** H10: a repetida foi concluída com atraso e a próxima data já passou. */
@Composable
private fun RescheduleDialog(next: NextOccurrence, today: LocalDate, onAccept: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reschedule_title)) },
        text = {
            Text(
                stringResource(
                    R.string.reschedule_text,
                    Labels.relative(next.dueDate, today),
                    Labels.relative(next.suggestedDate, today),
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = onAccept) {
                Text(stringResource(R.string.reschedule_accept, Labels.shortDay(next.suggestedDate)))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.reschedule_keep)) } },
    )
}
