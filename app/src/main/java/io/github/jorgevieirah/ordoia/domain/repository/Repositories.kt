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
package io.github.jorgevieirah.ordoia.domain.repository

import io.github.jorgevieirah.ordoia.domain.model.CompletionResult
import io.github.jorgevieirah.ordoia.domain.model.DayTasks
import io.github.jorgevieirah.ordoia.domain.model.DeleteListMode
import io.github.jorgevieirah.ordoia.domain.model.Profile
import io.github.jorgevieirah.ordoia.domain.model.Tag
import io.github.jorgevieirah.ordoia.domain.model.TaskDetail
import io.github.jorgevieirah.ordoia.domain.model.TaskDraft
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.domain.model.TodayTasks
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/**
 * Tarefas. As telas usam só esta interface, nunca o banco direto.
 * Entradas inválidas (título vazio, repetição sem prazo) lançam [IllegalArgumentException].
 */
interface TaskRepository {
    fun observeToday(today: LocalDate): Flow<TodayTasks>
    fun observeInbox(): Flow<List<TaskItem>>
    fun observeUpcoming(from: LocalDate, days: Int = 7): Flow<List<DayTasks>>
    fun observeByList(listId: String): Flow<List<TaskItem>>
    fun observeByTag(tagId: String): Flow<List<TaskItem>>
    fun observeTask(id: String): Flow<TaskDetail?>

    /** Captura rápida (H04, H05). Sem lista e sem prazo, vai para a Caixa de entrada. */
    suspend fun capture(title: String, listId: String? = null, dueDate: LocalDate? = null): String
    suspend fun update(id: String, draft: TaskDraft)

    /** Conclui (H09); se a tarefa se repete, cria a próxima (H10). */
    suspend fun complete(id: String, completeSubtasks: Boolean = false): CompletionResult

    /** Reabre (Desfazer da conclusão) e apaga a próxima ocorrência criada, se houver. */
    suspend fun reopen(id: String)
    suspend fun postponeToTomorrow(id: String)
    suspend fun reschedule(id: String, dueDate: LocalDate?)

    /** Exclui com possibilidade de Desfazer (H12). */
    suspend fun delete(id: String)
    suspend fun undoDelete(id: String)

    /** Apaga de vez as tarefas excluídas há mais de [olderThan]. Devolve quantas foram apagadas. */
    suspend fun purgeDeleted(olderThan: Duration = Duration.ofDays(30)): Int

    suspend fun addSubtask(taskId: String, title: String): String
    suspend fun renameSubtask(subtaskId: String, title: String)
    suspend fun setSubtaskDone(subtaskId: String, done: Boolean)
    suspend fun reorderSubtasks(taskId: String, orderedIds: List<String>)
    suspend fun deleteSubtask(subtaskId: String)

    /** Adiciona uma etiqueta existente ou cria uma nova pelo nome (H07). */
    suspend fun addTag(taskId: String, tagName: String): Tag
    suspend fun removeTag(taskId: String, tagId: String)
}

interface ListRepository {
    fun observeActive(): Flow<List<TaskList>>
    fun observeArchived(): Flow<List<TaskList>>
    fun observeList(id: String): Flow<TaskList?>
    suspend fun create(name: String, color: Int): String
    suspend fun rename(id: String, name: String)
    suspend fun setColor(id: String, color: Int)
    suspend fun reorder(orderedIds: List<String>)
    suspend fun archive(id: String)
    suspend fun unarchive(id: String)
    suspend fun delete(id: String, mode: DeleteListMode)
}

interface TagRepository {
    fun observeAll(): Flow<List<Tag>>
    suspend fun getOrCreate(name: String): Tag
    suspend fun rename(id: String, name: String)
    suspend fun delete(id: String)
}

interface ProfileRepository {
    fun observe(): Flow<Profile>
    suspend fun setNickname(nickname: String?)
    suspend fun setAccentColor(color: Int?)
    suspend fun completeOnboarding()

    /** Cria as listas iniciais uma única vez (H02). */
    suspend fun ensureInitialData()

    /** Apaga tudo e volta ao primeiro uso (H17). */
    suspend fun eraseAllData()
}
