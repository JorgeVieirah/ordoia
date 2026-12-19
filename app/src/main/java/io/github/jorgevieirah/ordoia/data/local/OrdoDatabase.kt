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
package io.github.jorgevieirah.ordoia.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import io.github.jorgevieirah.ordoia.data.local.dao.ListDao
import io.github.jorgevieirah.ordoia.data.local.dao.ProfileDao
import io.github.jorgevieirah.ordoia.data.local.dao.SubtaskDao
import io.github.jorgevieirah.ordoia.data.local.dao.TagDao
import io.github.jorgevieirah.ordoia.data.local.dao.TaskDao
import io.github.jorgevieirah.ordoia.data.local.entity.ListEntity
import io.github.jorgevieirah.ordoia.data.local.entity.ProfileEntity
import io.github.jorgevieirah.ordoia.data.local.entity.SubtaskEntity
import io.github.jorgevieirah.ordoia.data.local.entity.TagEntity
import io.github.jorgevieirah.ordoia.data.local.entity.TaskEntity
import io.github.jorgevieirah.ordoia.data.local.entity.TaskTagCrossRef

@Database(
    entities = [
        ListEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        TagEntity::class,
        TaskTagCrossRef::class,
        ProfileEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class OrdoDatabase : RoomDatabase() {
    abstract fun listDao(): ListDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun tagDao(): TagDao
    abstract fun profileDao(): ProfileDao

    companion object {
        const val NAME = "ordoia.db"
    }
}
