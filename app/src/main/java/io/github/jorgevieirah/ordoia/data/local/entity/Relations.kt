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

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

/** Tarefa com lista, etiquetas e subtarefas, numa leitura só. */
data class TaskWithRelations(
    @Embedded val task: TaskEntity,
    @Relation(parentColumn = "listId", entityColumn = "id")
    val list: ListEntity?,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(TaskTagCrossRef::class, parentColumn = "taskId", entityColumn = "tagId"),
    )
    val tags: List<TagEntity>,
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val subtasks: List<SubtaskEntity>,
)

data class ListWithOpenCount(
    @Embedded val list: ListEntity,
    val openCount: Int,
)
