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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jorgevieirah.ordoia.domain.model.NextOccurrence
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.domain.repository.TaskRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Tela Hoje (H04, H08, H09, H10, H11). */
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val tasks: TaskRepository,
    clock: Clock,
) : ViewModel() {

    val today: LocalDate = LocalDate.now(clock)

    data class UiState(
        val loading: Boolean = true,
        val overdue: List<TaskItem> = emptyList(),
        val dueToday: List<TaskItem> = emptyList(),
        val doneCount: Int = 0,
        val inboxCount: Int = 0,
    ) {
        val openCount: Int get() = overdue.size + dueToday.size
        val totalCount: Int get() = openCount + doneCount
        val progress: Float get() = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount
        val isEmpty: Boolean get() = !loading && openCount == 0
    }

    /** Avisos de uma vez só, mostrados num snackbar ou numa caixa de diálogo. */
    sealed interface Message {
        data class Completed(val taskId: String, val withSubtasks: Boolean, val next: NextOccurrence?) : Message
        data class Postponed(val taskId: String, val previousDue: LocalDate?) : Message
        data object Captured : Message
    }

    private val _quick = MutableStateFlow("")
    val quick: StateFlow<String> = _quick.asStateFlow()

    private val messages = Channel<Message>(Channel.BUFFERED)
    val events: Flow<Message> = messages.receiveAsFlow()

    val state: StateFlow<UiState> = combine(tasks.observeToday(today), tasks.observeInbox()) { t, inbox ->
        UiState(
            loading = false,
            overdue = t.overdue,
            dueToday = t.today,
            doneCount = t.doneCount,
            inboxCount = inbox.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun onQuickChange(text: String) {
        _quick.value = text
    }

    /** Captura rápida de Hoje: a tarefa já entra com prazo de hoje (H05). */
    fun submitQuick() {
        val title = _quick.value.trim()
        if (title.isEmpty()) return
        _quick.value = ""
        viewModelScope.launch {
            tasks.capture(title, dueDate = today)
            messages.send(Message.Captured)
        }
    }

    /** Conclui (H09). Se houver subtarefas abertas, conclui junto, como no protótipo. */
    fun complete(task: TaskItem) {
        viewModelScope.launch {
            val withSubtasks = task.subtasksDone < task.subtasksTotal
            val result = tasks.complete(task.id, completeSubtasks = withSubtasks)
            messages.send(Message.Completed(task.id, withSubtasks, result.nextOccurrence))
        }
    }

    /** Desfazer da conclusão: reabre e apaga a próxima ocorrência criada. */
    fun undoComplete(taskId: String) {
        viewModelScope.launch { tasks.reopen(taskId) }
    }

    /** Repetida concluída com atraso (H10): aceita a data sugerida para a próxima. */
    fun acceptSuggestedDate(next: NextOccurrence) {
        viewModelScope.launch { tasks.reschedule(next.taskId, next.suggestedDate) }
    }

    /** Adiar para amanhã com um toque (H11). */
    fun postpone(task: TaskItem) {
        viewModelScope.launch {
            tasks.postponeToTomorrow(task.id)
            messages.send(Message.Postponed(task.id, task.dueDate))
        }
    }

    fun undoPostpone(taskId: String, previousDue: LocalDate?) {
        viewModelScope.launch { tasks.reschedule(taskId, previousDue) }
    }
}
