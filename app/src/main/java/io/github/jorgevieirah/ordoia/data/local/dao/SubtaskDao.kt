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
import androidx.room.Update
import io.github.jorgevieirah.ordoia.data.local.entity.SubtaskEntity

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks WHERE id = :id")
    suspend fun getById(id: String): SubtaskEntity?

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY position ASC")
    suspend fun getByTask(taskId: String): List<SubtaskEntity>

    @Query("SELECT MAX(position) FROM subtasks WHERE taskId = :taskId")
    suspend fun maxPosition(taskId: String): Int?

    @Insert
    suspend fun insert(subtask: SubtaskEntity)

    @Insert
    suspend fun insertAll(subtasks: List<SubtaskEntity>)

    @Update
    suspend fun update(subtask: SubtaskEntity)

    @Query("UPDATE subtasks SET isDone = :done, updatedAt = :now WHERE taskId = :taskId")
    suspend fun setAllDone(taskId: String, done: Boolean, now: Long)

    @Query("UPDATE subtasks SET position = :position, updatedAt = :now WHERE id = :id")
    suspend fun updatePosition(id: String, position: Int, now: Long)

    @Query("DELETE FROM subtasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM subtasks")
    suspend fun deleteAll()
}
