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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.domain.model.Priority
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.ui.format.Labels
import io.github.jorgevieirah.ordoia.ui.theme.listColor
import java.time.LocalDate

/** Cor do anel do círculo de concluir: alta = erro, média = primária, baixa e nenhuma = contorno (A2). */
@Composable
fun priorityRing(priority: Priority): Color = when (priority) {
    Priority.HIGH -> MaterialTheme.colorScheme.error
    Priority.MEDIUM -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.outline
}

/** Círculo de concluir, com área de toque de 48 dp. */
@Composable
fun CompleteCircle(task: TaskItem, onComplete: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(
        if (task.isCompleted) R.string.action_reopen_task else R.string.action_complete_task,
        task.title,
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(role = Role.Checkbox, onClick = onComplete)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (task.isCompleted) {
            // Concluída: círculo cheio com visto, como nas listas do protótipo.
            Box(
                Modifier.size(24.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            Box(Modifier.size(24.dp).border(2.dp, priorityRing(task.priority), CircleShape))
        }
    }
}

/** Linha de tarefa das listas (Hoje, Caixa de entrada, Lista...). */
@Composable
fun TaskRow(
    task: TaskItem,
    today: LocalDate,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    showDueToday: Boolean = true,
    showDue: Boolean = true,
    onSnooze: (() -> Unit)? = null,
    onOpen: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .heightIn(min = 56.dp)
            .padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompleteCircle(task, onComplete)
        Column(
            modifier = Modifier
                .weight(1f)
                .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier)
                .padding(vertical = 10.dp),
        ) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
            )
            TaskMeta(task, today, showDueToday, Modifier.padding(top = 4.dp), showDue = showDue)
        }
        if (onSnooze != null) {
            IconButton(onClick = onSnooze) {
                Icon(Icons.Rounded.Snooze, contentDescription = stringResource(R.string.action_snooze))
            }
        }
    }
}

/** Lista, prazo, subtarefas, repetição e etiquetas, numa linha que quebra se precisar. */
@Composable
fun TaskMeta(
    task: TaskItem,
    today: LocalDate,
    showDueToday: Boolean,
    modifier: Modifier = Modifier,
    showDue: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val due = task.dueDate
    val dueVisible = showDue && due != null && (showDueToday || due != today)
    val recurrence = Labels.recurrence(task.recurrence)
    if (task.listName == null && !dueVisible && task.subtasksTotal == 0 && recurrence == null && task.tags.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (task.listName != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(8.dp).background(listColor(task.listColor), CircleShape))
                MetaText(task.listName)
            }
        }
        if (dueVisible && due != null) {
            val late = due.isBefore(today)
            MetaIconText(Icons.Rounded.Event, Labels.day(due, today), if (late) colors.error else colors.onSurfaceVariant)
        }
        if (task.subtasksTotal > 0) {
            MetaIconText(Icons.Rounded.Checklist, "${task.subtasksDone}/${task.subtasksTotal}")
        }
        if (recurrence != null) {
            MetaIconText(Icons.Rounded.Repeat, recurrence)
        }
        task.tags.forEach { tag -> MetaText("#${tag.name}", colors.primary) }
    }
}

@Composable
private fun MetaText(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun MetaIconText(icon: ImageVector, text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        MetaText(text, color)
    }
}
