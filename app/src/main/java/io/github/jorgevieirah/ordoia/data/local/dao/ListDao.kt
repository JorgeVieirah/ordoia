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
import io.github.jorgevieirah.ordoia.data.local.entity.ListEntity
import io.github.jorgevieirah.ordoia.data.local.entity.ListWithOpenCount
import kotlinx.coroutines.flow.Flow

private const val OPEN_COUNT =
    "(SELECT COUNT(*) FROM tasks t WHERE t.listId = l.id AND t.completedAt IS NULL AND t.deletedAt IS NULL)"

@Dao
interface ListDao {
    @Query("SELECT l.*, $OPEN_COUNT AS openCount FROM lists l WHERE l.archivedAt IS NULL ORDER BY l.position ASC")
    fun observeActive(): Flow<List<ListWithOpenCount>>

    @Query("SELECT l.*, $OPEN_COUNT AS openCount FROM lists l WHERE l.archivedAt IS NOT NULL ORDER BY l.archivedAt DESC")
    fun observeArchived(): Flow<List<ListWithOpenCount>>

    @Query("SELECT l.*, $OPEN_COUNT AS openCount FROM lists l WHERE l.id = :id")
    fun observeById(id: String): Flow<ListWithOpenCount?>

    @Query("SELECT * FROM lists WHERE id = :id")
    suspend fun getById(id: String): ListEntity?

    @Query("SELECT MAX(position) FROM lists")
    suspend fun maxPosition(): Int?

    @Insert
    suspend fun insert(list: ListEntity)

    @Insert
    suspend fun insertAll(lists: List<ListEntity>)

    @Update
    suspend fun update(list: ListEntity)

    // Atualizações de um campo só: duas mudanças seguidas (nome e cor) não se sobrescrevem.
    @Query("UPDATE lists SET name = :name, updatedAt = :now WHERE id = :id")
    suspend fun updateName(id: String, name: String, now: Long)

    @Query("UPDATE lists SET color = :color, updatedAt = :now WHERE id = :id")
    suspend fun updateColor(id: String, color: Int, now: Long)

    @Query("UPDATE lists SET archivedAt = :archivedAt, updatedAt = :now WHERE id = :id")
    suspend fun updateArchivedAt(id: String, archivedAt: Long?, now: Long)

    @Query("UPDATE lists SET position = :position, updatedAt = :now WHERE id = :id")
    suspend fun updatePosition(id: String, position: Int, now: Long)

    @Query("DELETE FROM lists WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM lists")
    suspend fun deleteAll()
}
