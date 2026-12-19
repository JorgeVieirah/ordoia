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
package io.github.jorgevieirah.ordoia.data.repository

import io.github.jorgevieirah.ordoia.data.local.WeekDaysMask
import io.github.jorgevieirah.ordoia.data.local.entity.ListWithOpenCount
import io.github.jorgevieirah.ordoia.data.local.entity.ProfileEntity
import io.github.jorgevieirah.ordoia.data.local.entity.SubtaskEntity
import io.github.jorgevieirah.ordoia.data.local.entity.TagEntity
import io.github.jorgevieirah.ordoia.data.local.entity.TaskEntity
import io.github.jorgevieirah.ordoia.data.local.entity.TaskWithRelations
import io.github.jorgevieirah.ordoia.domain.model.Profile
import io.github.jorgevieirah.ordoia.domain.model.Recurrence
import io.github.jorgevieirah.ordoia.domain.model.Subtask
import io.github.jorgevieirah.ordoia.domain.model.Tag
import io.github.jorgevieirah.ordoia.domain.model.TaskDetail
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import java.time.Instant

internal fun TaskEntity.toRecurrence(): Recurrence =
    Recurrence(recurrence, WeekDaysMask.fromMask(recurrenceDays), recurrenceMonthDay)

internal fun TagEntity.toDomain() = Tag(id = id, name = name)

internal fun SubtaskEntity.toDomain() =
    Subtask(id = id, taskId = taskId, title = title, isDone = isDone, position = position)

internal fun TaskWithRelations.toItem() = TaskItem(
    id = task.id,
    title = task.title,
    listId = task.listId,
    listName = list?.name,
    listColor = list?.color,
    dueDate = task.dueDate,
    priority = task.priority,
    recurrence = task.toRecurrence(),
    completedAt = task.completedAt?.let(Instant::ofEpochMilli),
    tags = tags.sortedBy { it.name.lowercase() }.map { it.toDomain() },
    subtasksDone = subtasks.count { it.isDone },
    subtasksTotal = subtasks.size,
)

internal fun TaskWithRelations.toDetail() = TaskDetail(
    id = task.id,
    title = task.title,
    notes = task.notes,
    listId = task.listId,
    listName = list?.name,
    listColor = list?.color,
    dueDate = task.dueDate,
    priority = task.priority,
    recurrence = task.toRecurrence(),
    completedAt = task.completedAt?.let(Instant::ofEpochMilli),
    tags = tags.sortedBy { it.name.lowercase() }.map { it.toDomain() },
    subtasks = subtasks.sortedBy { it.position }.map { it.toDomain() },
)

internal fun ListWithOpenCount.toDomain() = TaskList(
    id = list.id,
    name = list.name,
    color = list.color,
    position = list.position,
    isArchived = list.archivedAt != null,
    openTaskCount = openCount,
)

internal fun ProfileEntity?.toDomain(): Profile =
    this?.let { Profile(nickname = it.nickname, accentColor = it.accentColor, onboardingDone = it.onboardingDone) }
        ?: Profile.EMPTY
