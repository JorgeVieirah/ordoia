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

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jorgevieirah.ordoia.domain.model.Priority
import io.github.jorgevieirah.ordoia.domain.model.Recurrence
import io.github.jorgevieirah.ordoia.domain.model.RecurrenceType
import io.github.jorgevieirah.ordoia.domain.model.Tag
import io.github.jorgevieirah.ordoia.domain.model.TaskDetail
import io.github.jorgevieirah.ordoia.domain.model.TaskDraft
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.domain.model.TextLimits
import io.github.jorgevieirah.ordoia.domain.model.toDraft
import io.github.jorgevieirah.ordoia.domain.repository.ListRepository
import io.github.jorgevieirah.ordoia.domain.repository.TagRepository
import io.github.jorgevieirah.ordoia.domain.repository.TaskRepository
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Tela da Tarefa (H07, H10, H12, H13): tudo salva sozinho, sem botão de salvar. */
@HiltViewModel
class TaskDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tasks: TaskRepository,
    lists: ListRepository,
    tags: TagRepository,
    clock: Clock,
) : ViewModel() {

    val taskId: String = checkNotNull(savedStateHandle[ARG_TASK_ID]) { "Falta o id da tarefa" }
    val today: LocalDate = LocalDate.now(clock)

    data class UiState(
        val loading: Boolean = true,
        val task: TaskDetail? = null,
        val lists: List<TaskList> = emptyList(),
        val allTags: List<Tag> = emptyList(),
    )

    sealed interface Message {
        /** Repetir pede prazo: a tarefa ficou com prazo de hoje. */
        data object RepeatNeedsDue : Message
        data class Completed(val taskId: String) : Message
        data object Postponed : Message
    }

    private val messages = Channel<Message>(Channel.BUFFERED)
    val events: Flow<Message> = messages.receiveAsFlow()

    val state: StateFlow<UiState> = combine(tasks.observeTask(taskId), lists.observeActive(), tags.observeAll()) { task, active, all ->
        UiState(loading = false, task = task, lists = active, allTags = all)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    // Título e notas ficam na tela enquanto a pessoa digita e são salvos logo depois.
    private val _title = MutableStateFlow<String?>(null)
    val title: StateFlow<String?> = _title.asStateFlow()
    private val _notes = MutableStateFlow<String?>(null)
    val notes: StateFlow<String?> = _notes.asStateFlow()
    private var textJob: Job? = null
    private val editLock = Mutex()

    init {
        viewModelScope.launch {
            val first = tasks.observeTask(taskId).first()
            _title.value = first?.title.orEmpty()
            _notes.value = first?.notes.orEmpty()
        }
    }

    fun onTitleChange(text: String) {
        _title.value = TextLimits.limit(_title.value.orEmpty(), text, TextLimits.TITLE)
        saveTextSoon()
    }

    fun onNotesChange(text: String) {
        _notes.value = TextLimits.limit(_notes.value.orEmpty(), text, TextLimits.NOTES)
        saveTextSoon()
    }

    private fun saveTextSoon() {
        textJob?.cancel()
        textJob = viewModelScope.launch {
            delay(TEXT_SAVE_DELAY_MS)
            saveText()
        }
    }

    /** Salva já (ao sair da tela). Título vazio não é salvo: fica o anterior. */
    fun saveText() {
        textJob?.cancel()
        val title = _title.value ?: return
        val notes = _notes.value
        viewModelScope.launch {
            // Termina de salvar mesmo se a tela fechar no meio.
            withContext(NonCancellable) {
                edit { draft ->
                    draft.copy(
                        title = title.trim().ifEmpty { draft.title },
                        notes = notes?.ifBlank { null },
                    )
                }
            }
        }
    }

    fun setList(listId: String?) = launchEdit { it.copy(listId = listId) }

    fun setPriority(priority: Priority) = launchEdit { it.copy(priority = priority) }

    /** Sem prazo também tira a repetição, que exige prazo. */
    fun setDue(date: LocalDate?) = launchEdit {
        if (date == null) it.copy(dueDate = null, recurrence = Recurrence.NONE) else it.copy(dueDate = date)
    }

    fun setRecurrence(type: RecurrenceType) {
        viewModelScope.launch {
            var needsDue = false
            edit { draft ->
                needsDue = type != RecurrenceType.NONE && draft.dueDate == null
                val due = draft.dueDate ?: if (type != RecurrenceType.NONE) today else null
                val recurrence = when (type) {
                    RecurrenceType.NONE -> Recurrence.NONE
                    RecurrenceType.DAILY -> Recurrence.DAILY
                    RecurrenceType.WEEKLY -> Recurrence(RecurrenceType.WEEKLY, setOfNotNull(due?.dayOfWeek))
                    RecurrenceType.MONTHLY -> Recurrence.monthly(due?.dayOfMonth)
                }
                draft.copy(dueDate = due, recurrence = recurrence)
            }
            if (needsDue) messages.send(Message.RepeatNeedsDue)
        }
    }

    /** Semanal: liga ou desliga um dia. Pelo menos um dia fica marcado. */
    fun toggleWeekDay(day: DayOfWeek) = launchEdit { draft ->
        val current = draft.recurrence.weekDays
        val next = if (day in current) current - day else current + day
        if (next.isEmpty()) draft else draft.copy(recurrence = draft.recurrence.copy(weekDays = next))
    }

    fun addTag(name: String) {
        // Só "#" não é nome de etiqueta: ignora, como o campo vazio.
        val clean = name.trim().trimStart('#').trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { tasks.addTag(taskId, clean) }
    }

    fun removeTag(tagId: String) {
        viewModelScope.launch { tasks.removeTag(taskId, tagId) }
    }

    fun addSubtask(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch { tasks.addSubtask(taskId, title) }
    }

    fun setSubtaskDone(subtaskId: String, done: Boolean) {
        viewModelScope.launch { tasks.setSubtaskDone(subtaskId, done) }
    }

    fun deleteSubtask(subtaskId: String) {
        viewModelScope.launch { tasks.deleteSubtask(subtaskId) }
    }

    fun toggleComplete() {
        val task = state.value.task ?: return
        viewModelScope.launch {
            if (task.completedAt != null) {
                tasks.reopen(taskId)
            } else {
                tasks.complete(taskId, completeSubtasks = task.hasOpenSubtasks)
                messages.send(Message.Completed(taskId))
            }
        }
    }

    fun undoComplete() {
        viewModelScope.launch { tasks.reopen(taskId) }
    }

    fun postpone() {
        viewModelScope.launch {
            tasks.postponeToTomorrow(taskId)
            messages.send(Message.Postponed)
        }
    }

    /** Exclui (H12). O Desfazer fica com quem mostra o aviso, porque esta tela fecha. */
    fun delete(onDeleted: () -> Unit) {
        textJob?.cancel()
        viewModelScope.launch {
            tasks.delete(taskId)
            onDeleted()
        }
    }

    private fun launchEdit(change: (TaskDraft) -> TaskDraft) {
        viewModelScope.launch { edit(change) }
    }

    /** Uma edição por vez, na ordem dos toques, para uma não apagar a outra. */
    private suspend fun edit(change: (TaskDraft) -> TaskDraft) = editLock.withLock {
        val current = tasks.observeTask(taskId).first() ?: return@withLock
        val before = current.toDraft()
        val after = change(before)
        if (after != before) tasks.update(taskId, after)
    }

    companion object {
        const val ARG_TASK_ID = "taskId"
        private const val TEXT_SAVE_DELAY_MS = 600L
    }
}
