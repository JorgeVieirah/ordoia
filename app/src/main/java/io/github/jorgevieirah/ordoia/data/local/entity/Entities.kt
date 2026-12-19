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
package io.github.jorgevieirah.ordoia.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.jorgevieirah.ordoia.domain.model.Priority
import io.github.jorgevieirah.ordoia.domain.model.RecurrenceType
import java.time.LocalDate

// Datas e horas em milissegundos UTC; prazos (dueDate) como dia do calendário.
// Ids em UUID para a sincronização da Fase 2.

@Entity(tableName = "lists")
data class ListEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: Int,
    val position: Int,
    val archivedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = ListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("listId"), Index("dueDate"), Index("completedAt"), Index("deletedAt")],
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String? = null,
    /** Vazio = Caixa de entrada. */
    val listId: String? = null,
    val dueDate: LocalDate? = null,
    val priority: Priority = Priority.NONE,
    val recurrence: RecurrenceType = RecurrenceType.NONE,
    /** Dias da semana em bits (segunda = bit 0), só para WEEKLY. */
    val recurrenceDays: Int = 0,
    /** Dia do mês de referência, só para MONTHLY. */
    val recurrenceMonthDay: Int? = null,
    val completedAt: Long? = null,
    /** Repetição criada ao concluir; o Desfazer apaga essa tarefa. */
    val nextOccurrenceId: String? = null,
    /** Preenchido = excluída; apagada de vez depois de 30 dias. */
    val deletedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("taskId")],
)
data class SubtaskEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val title: String,
    val isDone: Boolean = false,
    val position: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
data class TagEntity(
    @PrimaryKey val id: String,
    /** Guardado sem o #; único sem diferença entre maiúsculas e minúsculas. */
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "task_tags",
    primaryKeys = ["taskId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("tagId")],
)
data class TaskTagCrossRef(
    val taskId: String,
    val tagId: String,
)

/** Perfil local, sempre uma linha só (id = 1). */
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    val nickname: String? = null,
    val accentColor: Int? = null,
    val onboardingDone: Boolean = false,
    val seededAt: Long? = null,
) {
    companion object {
        const val SINGLE_ROW_ID = 1
    }
}
