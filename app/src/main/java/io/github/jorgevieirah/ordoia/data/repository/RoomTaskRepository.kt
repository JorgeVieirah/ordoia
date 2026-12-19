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

import androidx.room.withTransaction
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.local.WeekDaysMask
import io.github.jorgevieirah.ordoia.data.local.entity.SubtaskEntity
import io.github.jorgevieirah.ordoia.data.local.entity.TaskEntity
import io.github.jorgevieirah.ordoia.data.local.entity.TaskTagCrossRef
import io.github.jorgevieirah.ordoia.domain.model.CompletionResult
import io.github.jorgevieirah.ordoia.domain.model.DayTasks
import io.github.jorgevieirah.ordoia.domain.model.NextOccurrence
import io.github.jorgevieirah.ordoia.domain.model.Recurrence
import io.github.jorgevieirah.ordoia.domain.model.RecurrenceType
import io.github.jorgevieirah.ordoia.domain.model.Tag
import io.github.jorgevieirah.ordoia.domain.model.TaskDetail
import io.github.jorgevieirah.ordoia.domain.model.TaskDraft
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.domain.model.TodayTasks
import io.github.jorgevieirah.ordoia.domain.recurrence.RecurrenceCalculator
import io.github.jorgevieirah.ordoia.domain.repository.TagRepository
import io.github.jorgevieirah.ordoia.domain.repository.TaskRepository
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class RoomTaskRepository @Inject constructor(
    private val db: OrdoDatabase,
    private val tagRepository: TagRepository,
    private val clock: Clock,
) : TaskRepository {

    private val taskDao = db.taskDao()
    private val subtaskDao = db.subtaskDao()
    private val tagDao = db.tagDao()

    private fun now(): Long = clock.millis()
    private fun today(): LocalDate = LocalDate.now(clock)
    private fun newId(): String = UUID.randomUUID().toString()

    // ---- Leituras ----

    override fun observeToday(today: LocalDate): Flow<TodayTasks> {
        val startOfDay = today.atStartOfDay(clock.zone).toInstant().toEpochMilli()
        return combine(
            taskDao.observeOpenDueUntil(today),
            taskDao.observeDoneTodayCount(today, startOfDay),
        ) { open, doneCount ->
            val items = open.map { it.toItem() }
            val (overdue, dueToday) = items.partition { it.dueDate!!.isBefore(today) }
            TodayTasks(
                overdue = overdue,
                today = dueToday,
                doneCount = doneCount,
                remainingCount = items.size,
            )
        }
    }

    override fun observeInbox(): Flow<List<TaskItem>> =
        taskDao.observeInbox().map { rows -> rows.map { it.toItem() } }

    override fun observeUpcoming(from: LocalDate, days: Int): Flow<List<DayTasks>> {
        require(days > 0) { "days precisa ser positivo" }
        val to = from.plusDays(days - 1L)
        return taskDao.observeOpenDueBetween(from, to).map { rows ->
            val byDate = rows.map { it.toItem() }.groupBy { it.dueDate!! }
            (0 until days).map { offset ->
                val date = from.plusDays(offset.toLong())
                DayTasks(date, byDate[date].orEmpty())
            }
        }
    }

    override fun observeByList(listId: String): Flow<List<TaskItem>> =
        taskDao.observeByList(listId).map { rows -> rows.map { it.toItem() } }

    override fun observeByTag(tagId: String): Flow<List<TaskItem>> =
        taskDao.observeByTag(tagId).map { rows -> rows.map { it.toItem() } }

    override fun observeTask(id: String): Flow<TaskDetail?> =
        taskDao.observeById(id).map { it?.toDetail() }

    // ---- Escrita ----

    override suspend fun capture(title: String, listId: String?, dueDate: LocalDate?): String {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Título vazio não é salvo" }
        val id = newId()
        val now = now()
        taskDao.insert(
            TaskEntity(
                id = id,
                title = cleanTitle,
                listId = listId,
                dueDate = dueDate,
                createdAt = now,
                updatedAt = now,
            ),
        )
        return id
    }

    override suspend fun update(id: String, draft: TaskDraft) {
        val cleanTitle = draft.title.trim()
        require(cleanTitle.isNotEmpty()) { "Título vazio não é salvo" }
        require(!draft.recurrence.isRepeating || draft.dueDate != null) { "Repetição exige prazo" }
        val current = taskDao.getById(id) ?: return
        val recurrence = normalize(draft.recurrence, draft.dueDate)
        taskDao.update(
            current.copy(
                title = cleanTitle,
                notes = draft.notes?.takeIf { it.isNotBlank() },
                listId = draft.listId,
                dueDate = draft.dueDate,
                priority = draft.priority,
                recurrence = recurrence.type,
                recurrenceDays = WeekDaysMask.toMask(recurrence.weekDays),
                recurrenceMonthDay = recurrence.monthDay,
                updatedAt = now(),
            ),
        )
    }

    /** Semanal sem dias usa o dia do prazo; mensal sem dia de referência usa o dia do prazo. */
    private fun normalize(recurrence: Recurrence, dueDate: LocalDate?): Recurrence = when (recurrence.type) {
        RecurrenceType.NONE -> Recurrence.NONE
        RecurrenceType.DAILY -> Recurrence.DAILY
        RecurrenceType.WEEKLY -> recurrence.copy(
            weekDays = recurrence.weekDays.ifEmpty { setOfNotNull(dueDate?.dayOfWeek) },
            monthDay = null,
        )
        RecurrenceType.MONTHLY -> recurrence.copy(
            weekDays = emptySet(),
            monthDay = recurrence.monthDay ?: dueDate?.dayOfMonth,
        )
    }

    override suspend fun complete(id: String, completeSubtasks: Boolean): CompletionResult =
        db.withTransaction {
            val task = taskDao.getById(id)
            if (task == null || task.completedAt != null || task.deletedAt != null) {
                return@withTransaction CompletionResult(nextOccurrence = null)
            }
            val now = now()
            if (completeSubtasks) subtaskDao.setAllDone(id, done = true, now = now)

            val next = if (task.recurrence != RecurrenceType.NONE && task.dueDate != null) {
                createNextOccurrence(task, now)
            } else {
                null
            }
            taskDao.update(task.copy(completedAt = now, nextOccurrenceId = next?.taskId, updatedAt = now))
            CompletionResult(nextOccurrence = next)
        }

    /** Cria a próxima ocorrência com lista, prioridade, etiquetas, notas e subtarefas desmarcadas. */
    private suspend fun createNextOccurrence(task: TaskEntity, now: Long): NextOccurrence {
        val recurrence = task.toRecurrence()
        val dueDate = task.dueDate!!
        val nextDate = RecurrenceCalculator.next(dueDate, recurrence)
        val today = today()
        val nextId = newId()
        taskDao.insert(
            task.copy(
                id = nextId,
                dueDate = nextDate,
                completedAt = null,
                nextOccurrenceId = null,
                deletedAt = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
        tagDao.insertCrossRefs(tagDao.tagIdsOfTask(task.id).map { TaskTagCrossRef(nextId, it) })
        subtaskDao.insertAll(
            subtaskDao.getByTask(task.id).map {
                it.copy(id = newId(), taskId = nextId, isDone = false, createdAt = now, updatedAt = now)
            },
        )
        return NextOccurrence(
            taskId = nextId,
            dueDate = nextDate,
            needsReschedule = nextDate.isBefore(today),
            suggestedDate = RecurrenceCalculator.nextOnOrAfter(dueDate, recurrence, today),
        )
    }

    override suspend fun reopen(id: String) {
        db.withTransaction {
            val task = taskDao.getById(id) ?: return@withTransaction
            if (task.completedAt == null) return@withTransaction
            task.nextOccurrenceId?.let { taskDao.deleteById(it) }
            taskDao.update(task.copy(completedAt = null, nextOccurrenceId = null, updatedAt = now()))
        }
    }

    override suspend fun postponeToTomorrow(id: String) = reschedule(id, today().plusDays(1))

    override suspend fun reschedule(id: String, dueDate: LocalDate?) {
        val task = taskDao.getById(id) ?: return
        require(dueDate != null || task.recurrence == RecurrenceType.NONE) { "Repetição exige prazo" }
        taskDao.update(task.copy(dueDate = dueDate, updatedAt = now()))
    }

    override suspend fun delete(id: String) = taskDao.softDelete(id, now())

    override suspend fun undoDelete(id: String) = taskDao.restore(id, now())

    override suspend fun purgeDeleted(olderThan: Duration): Int =
        taskDao.purgeDeletedBefore(now() - olderThan.toMillis())

    // ---- Subtarefas (H13) ----

    override suspend fun addSubtask(taskId: String, title: String): String {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Subtarefa sem título não é salva" }
        return db.withTransaction {
            val id = newId()
            val now = now()
            val position = (subtaskDao.maxPosition(taskId) ?: -1) + 1
            subtaskDao.insert(
                SubtaskEntity(
                    id = id,
                    taskId = taskId,
                    title = cleanTitle,
                    position = position,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            id
        }
    }

    override suspend fun renameSubtask(subtaskId: String, title: String) {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Subtarefa sem título não é salva" }
        val subtask = subtaskDao.getById(subtaskId) ?: return
        subtaskDao.update(subtask.copy(title = cleanTitle, updatedAt = now()))
    }

    override suspend fun setSubtaskDone(subtaskId: String, done: Boolean) {
        val subtask = subtaskDao.getById(subtaskId) ?: return
        subtaskDao.update(subtask.copy(isDone = done, updatedAt = now()))
    }

    override suspend fun reorderSubtasks(taskId: String, orderedIds: List<String>) {
        db.withTransaction {
            val now = now()
            orderedIds.forEachIndexed { index, id -> subtaskDao.updatePosition(id, index, now) }
        }
    }

    override suspend fun deleteSubtask(subtaskId: String) = subtaskDao.deleteById(subtaskId)

    // ---- Etiquetas (H07) ----

    override suspend fun addTag(taskId: String, tagName: String): Tag = db.withTransaction {
        val tag = tagRepository.getOrCreate(tagName)
        tagDao.insertCrossRef(TaskTagCrossRef(taskId = taskId, tagId = tag.id))
        tag
    }

    override suspend fun removeTag(taskId: String, tagId: String) = tagDao.deleteCrossRef(taskId, tagId)
}
