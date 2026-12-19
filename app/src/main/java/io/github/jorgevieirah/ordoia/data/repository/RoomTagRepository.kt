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
import io.github.jorgevieirah.ordoia.data.local.entity.TagEntity
import io.github.jorgevieirah.ordoia.domain.model.Tag
import io.github.jorgevieirah.ordoia.domain.repository.TagRepository
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomTagRepository @Inject constructor(
    private val db: OrdoDatabase,
    private val clock: Clock,
) : TagRepository {

    private val tagDao = db.tagDao()

    override fun observeAll(): Flow<List<Tag>> = tagDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getOrCreate(name: String): Tag {
        val cleanName = normalizeTagName(name)
        return db.withTransaction {
            tagDao.findByName(cleanName)?.toDomain() ?: run {
                val now = clock.millis()
                val tag = TagEntity(UUID.randomUUID().toString(), cleanName, now, now)
                tagDao.insert(tag)
                tag.toDomain()
            }
        }
    }

    override suspend fun rename(id: String, name: String) {
        val cleanName = normalizeTagName(name)
        db.withTransaction {
            val existing = tagDao.findByName(cleanName)
            require(existing == null || existing.id == id) { "Já existe uma etiqueta com esse nome" }
            val tag = tagDao.getById(id) ?: return@withTransaction
            tagDao.update(tag.copy(name = cleanName, updatedAt = clock.millis()))
        }
    }

    override suspend fun delete(id: String) = tagDao.deleteById(id)

    companion object {
        /** "#Leitura " vira "Leitura". */
        fun normalizeTagName(name: String): String =
            name.trim().trimStart('#').trim().also { require(it.isNotEmpty()) { "Etiqueta precisa de nome" } }
    }
}
