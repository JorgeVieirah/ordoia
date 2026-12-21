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
package io.github.jorgevieirah.ordoia.ui.tag

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jorgevieirah.ordoia.domain.model.Tag
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.domain.repository.TagRepository
import io.github.jorgevieirah.ordoia.domain.repository.TaskRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Filtro por etiqueta (H07): as tarefas abertas com a etiqueta, de qualquer lista. */
@HiltViewModel
class TagViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tasks: TaskRepository,
    tags: TagRepository,
    clock: Clock,
) : ViewModel() {

    val tagId: String = checkNotNull(savedStateHandle[ARG_TAG_ID]) { "Falta o id da etiqueta" }
    val today: LocalDate = LocalDate.now(clock)

    data class UiState(val loading: Boolean = true, val tag: Tag? = null, val tasks: List<TaskItem> = emptyList())

    private val completed = Channel<String>(Channel.BUFFERED)

    /** Tarefas concluídas aqui, para o aviso com Desfazer. */
    val events: Flow<String> = completed.receiveAsFlow()

    val state: StateFlow<UiState> = combine(tags.observeAll(), tasks.observeByTag(tagId)) { all, items ->
        UiState(loading = false, tag = all.firstOrNull { it.id == tagId }, tasks = items)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun complete(task: TaskItem) {
        viewModelScope.launch {
            tasks.complete(task.id, completeSubtasks = task.subtasksDone < task.subtasksTotal)
            completed.send(task.id)
        }
    }

    fun undoComplete(taskId: String) {
        viewModelScope.launch { tasks.reopen(taskId) }
    }

    companion object {
        const val ARG_TAG_ID = "tagId"
    }
}
