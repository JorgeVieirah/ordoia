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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jorgevieirah.ordoia.domain.model.Priority
import io.github.jorgevieirah.ordoia.domain.model.TaskDraft
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.domain.model.toDraft
import io.github.jorgevieirah.ordoia.domain.repository.ListRepository
import io.github.jorgevieirah.ordoia.domain.repository.TaskRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Caixa de entrada (H06): tudo que está sem lista. Dar uma lista tira a tarefa daqui. */
@HiltViewModel
class InboxViewModel @Inject constructor(
    private val tasks: TaskRepository,
    lists: ListRepository,
    clock: Clock,
) : ViewModel() {

    val today: LocalDate = LocalDate.now(clock)

    data class UiState(val loading: Boolean = true, val tasks: List<TaskItem> = emptyList(), val lists: List<TaskList> = emptyList())

    sealed interface Message {
        data class Moved(val taskId: String, val listName: String) : Message
        data class Deleted(val taskId: String) : Message
    }

    private val messages = Channel<Message>(Channel.BUFFERED)
    val events: Flow<Message> = messages.receiveAsFlow()

    val state: StateFlow<UiState> = combine(tasks.observeInbox(), lists.observeActive()) { inbox, active ->
        UiState(loading = false, tasks = inbox, lists = active)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun moveToList(task: TaskItem, list: TaskList) {
        viewModelScope.launch {
            val detail = tasks.observeTask(task.id).first() ?: return@launch
            tasks.update(task.id, detail.toDraft().copy(listId = list.id))
            messages.send(Message.Moved(task.id, list.name))
        }
    }

    fun setDue(task: TaskItem, date: LocalDate?) {
        viewModelScope.launch { tasks.reschedule(task.id, date) }
    }

    /** Alterna a prioridade: nenhuma → alta → média → baixa → nenhuma, como no protótipo. */
    fun cyclePriority(task: TaskItem) = edit(task) { it.copy(priority = nextPriority(task.priority)) }

    fun delete(task: TaskItem) {
        viewModelScope.launch {
            tasks.delete(task.id)
            messages.send(Message.Deleted(task.id))
        }
    }

    fun undoDelete(taskId: String) {
        viewModelScope.launch { tasks.undoDelete(taskId) }
    }

    fun undoMove(taskId: String) {
        viewModelScope.launch {
            val detail = tasks.observeTask(taskId).first() ?: return@launch
            tasks.update(taskId, detail.toDraft().copy(listId = null))
        }
    }

    private fun edit(task: TaskItem, change: (TaskDraft) -> TaskDraft) {
        viewModelScope.launch {
            val detail = tasks.observeTask(task.id).first() ?: return@launch
            tasks.update(task.id, change(detail.toDraft()))
        }
    }

    companion object {
        fun nextPriority(p: Priority): Priority = when (p) {
            Priority.NONE -> Priority.HIGH
            Priority.HIGH -> Priority.MEDIUM
            Priority.MEDIUM -> Priority.LOW
            Priority.LOW -> Priority.NONE
        }
    }
}
