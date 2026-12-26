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
package io.github.jorgevieirah.ordoia.ui.task

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.domain.model.Priority
import io.github.jorgevieirah.ordoia.domain.model.RecurrenceType
import io.github.jorgevieirah.ordoia.domain.model.Subtask
import io.github.jorgevieirah.ordoia.domain.model.Tag
import io.github.jorgevieirah.ordoia.domain.model.TaskDetail
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.domain.model.TextLimits
import io.github.jorgevieirah.ordoia.ui.components.priorityRing
import io.github.jorgevieirah.ordoia.ui.format.Labels
import io.github.jorgevieirah.ordoia.ui.theme.listColor
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.launch

@Composable
fun TaskDetailRoute(
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onDeleted: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    viewModel: TaskDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val title by viewModel.title.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val leave = {
        viewModel.saveText()
        onBack()
    }
    BackHandler(onBack = leave)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            scope.launch {
                when (message) {
                    TaskDetailViewModel.Message.RepeatNeedsDue ->
                        snackbar.showSnackbar(resources.getString(R.string.msg_repeat_needs_due))
                    TaskDetailViewModel.Message.Postponed ->
                        snackbar.showSnackbar(resources.getString(R.string.msg_postponed))
                    is TaskDetailViewModel.Message.Completed -> {
                        val result = snackbar.showSnackbar(
                            resources.getString(R.string.msg_completed),
                            resources.getString(R.string.action_undo),
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) viewModel.undoComplete()
                    }
                }
            }
        }
    }

    // Excluída (por aqui ou por outro caminho): volta para a tela anterior.
    LaunchedEffect(state.loading, state.task) {
        if (!state.loading && state.task == null) onBack()
    }

    val task = state.task ?: return
    TaskDetailScreen(
        task = task,
        title = title ?: task.title,
        notes = notes ?: task.notes.orEmpty(),
        lists = state.lists,
        allTags = state.allTags,
        today = viewModel.today,
        onBack = leave,
        onDelete = { viewModel.delete { onDeleted(viewModel.taskId) } },
        onToggleComplete = viewModel::toggleComplete,
        onTitleChange = viewModel::onTitleChange,
        onNotesChange = viewModel::onNotesChange,
        onList = viewModel::setList,
        onDue = viewModel::setDue,
        onPriority = viewModel::setPriority,
        onRecurrence = viewModel::setRecurrence,
        onWeekDay = viewModel::toggleWeekDay,
        onAddTag = viewModel::addTag,
        onRemoveTag = viewModel::removeTag,
        onOpenTag = { tagId ->
            viewModel.saveText()
            onOpenTag(tagId)
        },
        onAddSubtask = viewModel::addSubtask,
        onSubtaskDone = viewModel::setSubtaskDone,
        onDeleteSubtask = viewModel::deleteSubtask,
        onPostpone = viewModel::postpone,
    )
}

@Composable
fun TaskDetailScreen(
    task: TaskDetail,
    title: String,
    notes: String,
    lists: List<TaskList>,
    allTags: List<Tag>,
    today: LocalDate,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onToggleComplete: () -> Unit,
    onTitleChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onList: (String?) -> Unit,
    onDue: (LocalDate?) -> Unit,
    onPriority: (Priority) -> Unit,
    onRecurrence: (RecurrenceType) -> Unit,
    onWeekDay: (DayOfWeek) -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    onAddSubtask: (String) -> Unit,
    onSubtaskDone: (String, Boolean) -> Unit,
    onDeleteSubtask: (String) -> Unit,
    onPostpone: () -> Unit,
) {
    val done = task.completedAt != null
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(
                task.listName ?: stringResource(R.string.title_inbox),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.action_delete_task))
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                BigCheck(done = done, ring = priorityRing(task.priority), onClick = onToggleComplete)
                TextField(
                    value = title,
                    onValueChange = onTitleChange,
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f),
                )
            }

            Label(R.string.task_list)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = task.listId == null,
                    onClick = { onList(null) },
                    label = { Text(stringResource(R.string.title_inbox)) },
                )
                lists.forEach { list ->
                    FilterChip(
                        selected = task.listId == list.id,
                        onClick = { onList(list.id) },
                        label = { Text(list.name) },
                        leadingIcon = { Box(Modifier.size(10.dp).background(listColor(list.color), CircleShape)) },
                    )
                }
            }

            Label(R.string.task_due)
            DueChips(task.dueDate, today, onDue)

            Label(R.string.task_priority)
            val priorities = listOf(
                Priority.HIGH to R.string.priority_high,
                Priority.MEDIUM to R.string.priority_medium,
                Priority.LOW to R.string.priority_low,
                Priority.NONE to R.string.priority_none,
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                priorities.forEachIndexed { index, (priority, label) ->
                    SegmentedButton(
                        selected = task.priority == priority,
                        onClick = { onPriority(priority) },
                        shape = SegmentedButtonDefaults.itemShape(index, priorities.size),
                        icon = {},
                        label = { Text(stringResource(label)) },
                    )
                }
            }

            Label(R.string.task_tags)
            TagEditor(task.tags, allTags, onAddTag, onRemoveTag, onOpenTag)

            Label(R.string.task_repeat)
            RepeatChips(task, onRecurrence, onWeekDay)

            Label(R.string.task_subtasks, if (task.subtasks.isEmpty()) null else "${task.subtasks.count { it.isDone }}/${task.subtasks.size}")
            task.subtasks.forEach { sub -> SubtaskRow(sub, onSubtaskDone, onDeleteSubtask) }
            AddLine(R.string.task_add_subtask, onAddSubtask)

            Label(R.string.task_notes)
            OutlinedTextField(
                value = notes,
                onValueChange = onNotesChange,
                placeholder = { Text(stringResource(R.string.task_notes_placeholder)) },
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )

            if (!done) {
                FilledTonalButton(onClick = onPostpone, modifier = Modifier.fillMaxWidth().padding(top = 16.dp).heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text(stringResource(R.string.action_snooze))
                }
            }
        }
    }
}

@Composable
private fun BigCheck(done: Boolean, ring: Color, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(if (done) R.string.action_reopen else R.string.action_complete)
    Box(
        Modifier
            .padding(top = 4.dp)
            .size(48.dp)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(28.dp)
                .border(2.dp, if (done) colors.outline else ring, CircleShape)
                .background(if (done) colors.outline else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.surface, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun Label(text: Int, extra: String? = null) {
    Text(
        if (extra == null) stringResource(text) else stringResource(R.string.section_title_text, stringResource(text), extra),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueChips(due: LocalDate?, today: LocalDate, onDue: (LocalDate?) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val options = listOf(
        R.string.due_today to today,
        R.string.due_tomorrow to today.plusDays(1),
        R.string.due_in_7_days to today.plusDays(7),
    )
    val custom = due != null && options.none { it.second == due }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (label, date) ->
            FilterChip(selected = due == date, onClick = { onDue(date) }, label = { Text(stringResource(label)) })
        }
        FilterChip(selected = due == null, onClick = { onDue(null) }, label = { Text(stringResource(R.string.due_none)) })
        FilterChip(
            selected = custom,
            onClick = { picking = true },
            label = { Text(if (custom && due != null) Labels.day(due, today) else stringResource(R.string.due_pick)) },
            leadingIcon = { Icon(Icons.Rounded.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp)) },
        )
    }
    if (picking) {
        // O DatePicker trabalha em milissegundos UTC.
        val initial = (due ?: today).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onDue(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    picking = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.action_cancel)) } },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun RepeatChips(task: TaskDetail, onRecurrence: (RecurrenceType) -> Unit, onWeekDay: (DayOfWeek) -> Unit) {
    val options = listOf(
        RecurrenceType.NONE to R.string.repeat_none,
        RecurrenceType.DAILY to R.string.repeat_daily,
        RecurrenceType.WEEKLY to R.string.repeat_weekly,
        RecurrenceType.MONTHLY to R.string.repeat_monthly,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (type, label) ->
            FilterChip(selected = task.recurrence.type == type, onClick = { onRecurrence(type) }, label = { Text(stringResource(label)) })
        }
    }
    if (task.recurrence.type == RecurrenceType.WEEKLY) {
        // Dias da semana, de segunda a domingo.
        val days = listOf(
            DayOfWeek.MONDAY to R.string.weekday_mon,
            DayOfWeek.TUESDAY to R.string.weekday_tue,
            DayOfWeek.WEDNESDAY to R.string.weekday_wed,
            DayOfWeek.THURSDAY to R.string.weekday_thu,
            DayOfWeek.FRIDAY to R.string.weekday_fri,
            DayOfWeek.SATURDAY to R.string.weekday_sat,
            DayOfWeek.SUNDAY to R.string.weekday_sun,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
            days.forEach { (day, label) ->
                FilterChip(
                    selected = day in task.recurrence.weekDays,
                    onClick = { onWeekDay(day) },
                    label = { Text(stringResource(label)) },
                    modifier = Modifier.widthIn(min = 40.dp),
                )
            }
        }
    }
    if (task.recurrence.type == RecurrenceType.MONTHLY) {
        task.recurrence.monthDay?.let { day ->
            Text(
                stringResource(R.string.repeat_monthly_day, day),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun TagEditor(
    tags: List<Tag>,
    allTags: List<Tag>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onOpen: (String) -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf("") }
    val suggestions = if (draft.isBlank()) {
        emptyList()
    } else {
        allTags.filter { tag -> tags.none { it.id == tag.id } && tag.name.contains(draft.trim().removePrefix("#"), ignoreCase = true) }.take(5)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        tags.forEach { tag ->
            InputChip(
                selected = false,
                // Tocar na etiqueta abre as tarefas dela; o X remove da tarefa.
                onClick = { onOpen(tag.id) },
                label = { Text("#${tag.name}", color = MaterialTheme.colorScheme.primary) },
                trailingIcon = {
                    Box(
                        Modifier.size(32.dp).clickable(role = Role.Button, onClick = { onRemove(tag.id) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_remove_tag, tag.name),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
            )
        }
    }
    val submit = {
        onAdd(draft)
        draft = ""
    }
    OutlinedTextField(
        value = draft,
        onValueChange = { draft = TextLimits.limit(draft, it, TextLimits.TAG) },
        placeholder = { Text(stringResource(R.string.task_add_tag)) },
        singleLine = true,
        shape = RoundedCornerShape(8.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )
    if (suggestions.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
            suggestions.forEach { tag ->
                FilterChip(
                    selected = false,
                    onClick = {
                        onAdd(tag.name)
                        draft = ""
                    },
                    label = { Text("#${tag.name}") },
                )
            }
        }
    }
}

@Composable
private fun SubtaskRow(sub: Subtask, onDone: (String, Boolean) -> Unit, onDelete: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
        Checkbox(checked = sub.isDone, onCheckedChange = { onDone(sub.id, it) })
        Text(
            sub.title,
            style = MaterialTheme.typography.bodyLarge,
            textDecoration = if (sub.isDone) TextDecoration.LineThrough else TextDecoration.None,
            color = if (sub.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onDelete(sub.id) }) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_delete_subtask, sub.title))
        }
    }
}

@Composable
private fun AddLine(placeholder: Int, onAdd: (String) -> Unit) {
    var draft by rememberSaveable { mutableStateOf("") }
    TextField(
        value = draft,
        onValueChange = { draft = TextLimits.limit(draft, it, TextLimits.TITLE) },
        placeholder = { Text(stringResource(placeholder)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = {
            onAdd(draft)
            draft = ""
        }),
        colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth(),
    )
}
