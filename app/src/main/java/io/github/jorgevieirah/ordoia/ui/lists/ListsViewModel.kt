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
package io.github.jorgevieirah.ordoia.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jorgevieirah.ordoia.domain.model.Tag
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.domain.repository.ListRepository
import io.github.jorgevieirah.ordoia.domain.repository.TagRepository
import io.github.jorgevieirah.ordoia.domain.repository.TaskRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Tela Listas (H14, H15): listas ativas, etiquetas em uso e listas arquivadas. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ListsViewModel @Inject constructor(
    private val lists: ListRepository,
    tasks: TaskRepository,
    tags: TagRepository,
    clock: Clock,
) : ViewModel() {

    val today: LocalDate = LocalDate.now(clock)

    data class ListCard(val list: TaskList, val todayCount: Int)

    data class TagCount(val tag: Tag, val openCount: Int)

    data class UiState(
        val loading: Boolean = true,
        val lists: List<ListCard> = emptyList(),
        val tags: List<TagCount> = emptyList(),
        val archived: List<TaskList> = emptyList(),
    )

    sealed interface Message {
        data class Created(val name: String) : Message
        data class Unarchived(val name: String) : Message
    }

    private val messages = Channel<Message>(Channel.BUFFERED)
    val events: Flow<Message> = messages.receiveAsFlow()

    /** Só as etiquetas com tarefas abertas, como no protótipo. */
    private val tagCounts: Flow<List<TagCount>> = tags.observeAll().flatMapLatest { all ->
        if (all.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(all.map { tag -> tasks.observeByTag(tag.id).map { TagCount(tag, it.size) } }) { counts ->
                counts.filter { it.openCount > 0 }
            }
        }
    }

    val state: StateFlow<UiState> = combine(
        lists.observeActive(),
        lists.observeArchived(),
        tasks.observeToday(today),
        tagCounts,
    ) { active, archived, todayTasks, tagList ->
        val dueByList = (todayTasks.overdue + todayTasks.today).groupingBy { it.listId }.eachCount()
        UiState(
            loading = false,
            lists = active.map { ListCard(it, dueByList[it.id] ?: 0) },
            tags = tagList,
            archived = archived,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    /** Cria a lista (H14). Devolve falso se o nome estiver vazio. */
    fun create(name: String, color: Int): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        viewModelScope.launch {
            lists.create(clean, color)
            messages.send(Message.Created(clean))
        }
        return true
    }

    fun unarchive(list: TaskList) {
        viewModelScope.launch {
            lists.unarchive(list.id)
            messages.send(Message.Unarchived(list.name))
        }
    }
}
