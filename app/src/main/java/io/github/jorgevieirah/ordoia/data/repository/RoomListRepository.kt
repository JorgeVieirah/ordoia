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
package io.github.jorgevieirah.ordoia.data.repository

import androidx.room.withTransaction
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.local.entity.ListEntity
import io.github.jorgevieirah.ordoia.domain.model.DeleteListMode
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.domain.repository.ListRepository
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomListRepository @Inject constructor(
    private val db: OrdoDatabase,
    private val clock: Clock,
) : ListRepository {

    private val listDao = db.listDao()
    private val taskDao = db.taskDao()

    override fun observeActive(): Flow<List<TaskList>> =
        listDao.observeActive().map { rows -> rows.map { it.toDomain() } }

    override fun observeArchived(): Flow<List<TaskList>> =
        listDao.observeArchived().map { rows -> rows.map { it.toDomain() } }

    override fun observeList(id: String): Flow<TaskList?> = listDao.observeById(id).map { it?.toDomain() }

    override suspend fun create(name: String, color: Int): String {
        val cleanName = cleanName(name)
        return db.withTransaction {
            val id = UUID.randomUUID().toString()
            val now = clock.millis()
            listDao.insert(
                ListEntity(
                    id = id,
                    name = cleanName,
                    color = color,
                    position = (listDao.maxPosition() ?: -1) + 1,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            id
        }
    }

    override suspend fun rename(id: String, name: String) {
        val cleanName = cleanName(name)
        val list = listDao.getById(id) ?: return
        listDao.update(list.copy(name = cleanName, updatedAt = clock.millis()))
    }

    override suspend fun setColor(id: String, color: Int) {
        val list = listDao.getById(id) ?: return
        listDao.update(list.copy(color = color, updatedAt = clock.millis()))
    }

    override suspend fun reorder(orderedIds: List<String>) {
        db.withTransaction {
            val now = clock.millis()
            orderedIds.forEachIndexed { index, id -> listDao.updatePosition(id, index, now) }
        }
    }

    override suspend fun archive(id: String) {
        val list = listDao.getById(id) ?: return
        val now = clock.millis()
        listDao.update(list.copy(archivedAt = now, updatedAt = now))
    }

    override suspend fun unarchive(id: String) {
        val list = listDao.getById(id) ?: return
        listDao.update(list.copy(archivedAt = null, updatedAt = clock.millis()))
    }

    override suspend fun delete(id: String, mode: DeleteListMode) {
        db.withTransaction {
            val now = clock.millis()
            when (mode) {
                DeleteListMode.MOVE_TASKS_TO_INBOX -> taskDao.moveListTasksToInbox(id, now)
                DeleteListMode.DELETE_TASKS -> taskDao.softDeleteListTasks(id, now)
            }
            listDao.deleteById(id)
        }
    }

    private fun cleanName(name: String): String =
        name.trim().also { require(it.isNotEmpty()) { "Lista precisa de nome" } }
}
