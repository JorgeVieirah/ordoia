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
package io.github.jorgevieirah.ordoia.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

/** Prioridade da tarefa. O valor numérico define a ordem nas telas (maior primeiro). */
enum class Priority(val level: Int) {
    NONE(0),
    LOW(1),
    MEDIUM(2),
    HIGH(3);

    companion object {
        fun fromLevel(level: Int): Priority = entries.firstOrNull { it.level == level } ?: NONE
    }
}

enum class RecurrenceType { NONE, DAILY, WEEKLY, MONTHLY }

/**
 * Regra de repetição (H10).
 *
 * @property weekDays dias escolhidos, só para [RecurrenceType.WEEKLY].
 * @property monthDay dia do mês de referência, só para [RecurrenceType.MONTHLY]; evita que
 * uma tarefa do dia 31 "escorregue" para o dia 28 depois de fevereiro.
 */
data class Recurrence(
    val type: RecurrenceType,
    val weekDays: Set<DayOfWeek> = emptySet(),
    val monthDay: Int? = null,
) {
    val isRepeating: Boolean get() = type != RecurrenceType.NONE

    companion object {
        val NONE = Recurrence(RecurrenceType.NONE)
        val DAILY = Recurrence(RecurrenceType.DAILY)
        fun weekly(vararg days: DayOfWeek) = Recurrence(RecurrenceType.WEEKLY, days.toSet())
        fun monthly(day: Int? = null) = Recurrence(RecurrenceType.MONTHLY, monthDay = day)
    }
}

/** Lista de contexto (Trabalho, Faculdade...). A Caixa de entrada não é uma lista. */
data class TaskList(
    val id: String,
    val name: String,
    val color: Int,
    val position: Int,
    val isArchived: Boolean,
    val openTaskCount: Int = 0,
)

data class Tag(val id: String, val name: String)

data class Subtask(
    val id: String,
    val taskId: String,
    val title: String,
    val isDone: Boolean,
    val position: Int,
)

/** Linha de tarefa, com tudo o que as telas de lista mostram. */
data class TaskItem(
    val id: String,
    val title: String,
    val listId: String?,
    val listName: String?,
    val listColor: Int?,
    val dueDate: LocalDate?,
    val priority: Priority,
    val recurrence: Recurrence,
    val completedAt: Instant?,
    val tags: List<Tag>,
    val subtasksDone: Int,
    val subtasksTotal: Int,
) {
    val isCompleted: Boolean get() = completedAt != null
    val isInInbox: Boolean get() = listId == null
}

/** Tarefa completa, para a tela Tarefa (H12, H13). */
data class TaskDetail(
    val id: String,
    val title: String,
    val notes: String?,
    val listId: String?,
    val listName: String?,
    val listColor: Int?,
    val dueDate: LocalDate?,
    val priority: Priority,
    val recurrence: Recurrence,
    val completedAt: Instant?,
    val tags: List<Tag>,
    val subtasks: List<Subtask>,
) {
    val hasOpenSubtasks: Boolean get() = subtasks.any { !it.isDone }
}

/** Campos editáveis na tela Tarefa; salvos juntos ao sair da tela (H12). */
data class TaskDraft(
    val title: String,
    val notes: String? = null,
    val listId: String? = null,
    val dueDate: LocalDate? = null,
    val priority: Priority = Priority.NONE,
    val recurrence: Recurrence = Recurrence.NONE,
)

/** Conteúdo da tela Hoje (H08). */
data class TodayTasks(
    val overdue: List<TaskItem>,
    val today: List<TaskItem>,
    val doneCount: Int,
    val remainingCount: Int,
)

/** Um dia da tela Próximos dias (H16); [tasks] vazio indica folga. */
data class DayTasks(val date: LocalDate, val tasks: List<TaskItem>)

/** Próxima ocorrência criada ao concluir uma tarefa que se repete (H10). */
data class NextOccurrence(
    val taskId: String,
    val dueDate: LocalDate,
    /**
     * Verdadeiro quando a tarefa foi concluída com atraso e a próxima data já passou.
     * A tela deve avisar e oferecer [suggestedDate] como novo prazo.
     */
    val needsReschedule: Boolean,
    val suggestedDate: LocalDate,
)

data class CompletionResult(val nextOccurrence: NextOccurrence?)

enum class DeleteListMode { MOVE_TASKS_TO_INBOX, DELETE_TASKS }

data class Profile(
    val nickname: String?,
    val accentColor: Int?,
    val onboardingDone: Boolean,
) {
    companion object {
        val EMPTY = Profile(nickname = null, accentColor = null, onboardingDone = false)
    }
}
