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
package io.github.jorgevieirah.ordoia.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import io.github.jorgevieirah.ordoia.data.local.entity.TaskEntity
import io.github.jorgevieirah.ordoia.data.local.entity.TaskWithRelations
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/*
 * Regra comum das telas: tarefa excluída (deletedAt) nunca aparece, e tarefa de lista
 * arquivada não aparece em Hoje, Próximos dias nem Etiqueta. O LEFT JOIN com lists deixa
 * passar as tarefas da Caixa de entrada (sem lista).
 */
@Dao
interface TaskDao {

    // ---- Leituras das telas ----

    /** Hoje (H08): abertas com prazo até [today], atrasadas incluídas. */
    @Transaction
    @Query(
        """
        SELECT t.* FROM tasks t LEFT JOIN lists l ON l.id = t.listId
        WHERE t.deletedAt IS NULL AND l.archivedAt IS NULL
          AND t.completedAt IS NULL AND t.dueDate IS NOT NULL AND t.dueDate <= :today
        ORDER BY t.priority DESC, t.dueDate ASC, t.createdAt ASC
        """,
    )
    fun observeOpenDueUntil(today: LocalDate): Flow<List<TaskWithRelations>>

    /** Contador de Hoje (H08): concluídas desde [startOfDayMillis] com prazo até [today]. */
    @Query(
        """
        SELECT COUNT(*) FROM tasks t LEFT JOIN lists l ON l.id = t.listId
        WHERE t.deletedAt IS NULL AND l.archivedAt IS NULL
          AND t.completedAt >= :startOfDayMillis AND t.dueDate IS NOT NULL AND t.dueDate <= :today
        """,
    )
    fun observeDoneTodayCount(today: LocalDate, startOfDayMillis: Long): Flow<Int>

    /** Caixa de entrada (H06): abertas sem lista, mais novas primeiro. */
    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE listId IS NULL AND completedAt IS NULL AND deletedAt IS NULL
        ORDER BY createdAt DESC
        """,
    )
    fun observeInbox(): Flow<List<TaskWithRelations>>

    /** Próximos dias (H16): abertas com prazo entre [from] e [to], inclusive. */
    @Transaction
    @Query(
        """
        SELECT t.* FROM tasks t LEFT JOIN lists l ON l.id = t.listId
        WHERE t.deletedAt IS NULL AND l.archivedAt IS NULL
          AND t.completedAt IS NULL AND t.dueDate BETWEEN :from AND :to
        ORDER BY t.dueDate ASC, t.priority DESC, t.createdAt ASC
        """,
    )
    fun observeOpenDueBetween(from: LocalDate, to: LocalDate): Flow<List<TaskWithRelations>>

    /** Lista (H14): abertas primeiro, concluídas no fim. */
    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE listId = :listId AND deletedAt IS NULL
        ORDER BY (completedAt IS NOT NULL) ASC, priority DESC, (dueDate IS NULL) ASC, dueDate ASC,
                 completedAt DESC, createdAt ASC
        """,
    )
    fun observeByList(listId: String): Flow<List<TaskWithRelations>>

    /** Etiqueta (H07): abertas com a etiqueta. */
    @Transaction
    @Query(
        """
        SELECT t.* FROM tasks t
        INNER JOIN task_tags tt ON tt.taskId = t.id
        LEFT JOIN lists l ON l.id = t.listId
        WHERE tt.tagId = :tagId AND t.deletedAt IS NULL AND l.archivedAt IS NULL
          AND t.completedAt IS NULL
        ORDER BY t.priority DESC, (t.dueDate IS NULL) ASC, t.dueDate ASC, t.createdAt ASC
        """,
    )
    fun observeByTag(tagId: String): Flow<List<TaskWithRelations>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id AND deletedAt IS NULL")
    fun observeById(id: String): Flow<TaskWithRelations?>

    // ---- Escrita ----

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: String): TaskEntity?

    @Insert
    suspend fun insert(task: TaskEntity)

    @Update
    suspend fun update(task: TaskEntity)

    /** Apaga de vez; subtarefas e etiquetas da tarefa vão junto (CASCADE). */
    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE tasks SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("UPDATE tasks SET deletedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restore(id: String, now: Long)

    @Query("DELETE FROM tasks WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeDeletedBefore(cutoff: Long): Int

    @Query("UPDATE tasks SET listId = NULL, updatedAt = :now WHERE listId = :listId")
    suspend fun moveListTasksToInbox(listId: String, now: Long)

    @Query("UPDATE tasks SET deletedAt = :now, updatedAt = :now WHERE listId = :listId AND deletedAt IS NULL")
    suspend fun softDeleteListTasks(listId: String, now: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}
