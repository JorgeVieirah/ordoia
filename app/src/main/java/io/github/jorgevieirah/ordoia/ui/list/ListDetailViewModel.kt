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

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jorgevieirah.ordoia.domain.model.DeleteListMode
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.domain.repository.ListRepository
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

/** Uma lista aberta (H14, H15): abertas, concluídas, captura na lista e menu da lista. */
@HiltViewModel
class ListDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tasks: TaskRepository,
    private val lists: ListRepository,
    clock: Clock,
) : ViewModel() {

    val listId: String = checkNotNull(savedStateHandle[ARG_LIST_ID]) { "Falta o id da lista" }
    val today: LocalDate = LocalDate.now(clock)

    data class UiState(
        val loading: Boolean = true,
        val list: TaskList? = null,
        val open: List<TaskItem> = emptyList(),
        val done: List<TaskItem> = emptyList(),
    ) {
        val taskCount: Int get() = open.size + done.size
    }

    sealed interface Message {
        data object Captured : Message
        data class Completed(val taskId: String) : Message

        /** A lista saiu de cena: a tela fecha e o aviso aparece em Listas. */
        data class Archived(val listId: String) : Message
        data object Deleted : Message
    }

    private val messages = Channel<Message>(Channel.BUFFERED)
    val events: Flow<Message> = messages.receiveAsFlow()

    private val _quick = MutableStateFlow("")
    val quick: StateFlow<String> = _quick.asStateFlow()

    val state: StateFlow<UiState> = combine(lists.observeList(listId), tasks.observeByList(listId)) { list, items ->
        val (done, open) = items.partition { it.isCompleted }
        UiState(loading = false, list = list, open = open, done = done)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun onQuickChange(text: String) {
        _quick.value = text
    }

    /** Captura dentro da lista (H05): a tarefa já nasce nesta lista. */
    fun submitQuick() {
        if (capture(_quick.value)) _quick.value = ""
    }

    fun capture(title: String): Boolean {
        val clean = title.trim()
        if (clean.isEmpty()) return false
        viewModelScope.launch {
            tasks.capture(clean, listId = listId)
            messages.send(Message.Captured)
        }
        return true
    }

    /**
     * Conclui uma aberta ou reabre uma concluída. Uma repetida já concluída não reabre
     * por aqui: reabrir apaga a próxima ocorrência, que pode já ter sido mexida.
     */
    fun toggle(task: TaskItem) {
        if (task.isCompleted && task.recurrence.isRepeating) return
        viewModelScope.launch {
            if (task.isCompleted) {
                tasks.reopen(task.id)
            } else {
                tasks.complete(task.id, completeSubtasks = task.subtasksDone < task.subtasksTotal)
                messages.send(Message.Completed(task.id))
            }
        }
    }

    fun undoComplete(taskId: String) {
        viewModelScope.launch { tasks.reopen(taskId) }
    }

    /** Nome vazio mantém o anterior. */
    fun rename(name: String) {
        val clean = name.trim()
        if (clean.isEmpty() || clean == state.value.list?.name) return
        viewModelScope.launch { lists.rename(listId, clean) }
    }

    fun setColor(color: Int) {
        viewModelScope.launch { lists.setColor(listId, color) }
    }

    fun archive() {
        viewModelScope.launch {
            lists.archive(listId)
            messages.send(Message.Archived(listId))
        }
    }

    fun delete(mode: DeleteListMode) {
        viewModelScope.launch {
            lists.delete(listId, mode)
            messages.send(Message.Deleted)
        }
    }

    companion object {
        const val ARG_LIST_ID = "listId"
    }
}
