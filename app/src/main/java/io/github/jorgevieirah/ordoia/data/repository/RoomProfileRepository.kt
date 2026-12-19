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
import io.github.jorgevieirah.ordoia.data.local.entity.ProfileEntity
import io.github.jorgevieirah.ordoia.domain.model.Profile
import io.github.jorgevieirah.ordoia.domain.repository.ProfileRepository
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomProfileRepository @Inject constructor(
    private val db: OrdoDatabase,
    private val clock: Clock,
) : ProfileRepository {

    private val profileDao = db.profileDao()

    override fun observe(): Flow<Profile> = profileDao.observe().map { it.toDomain() }

    override suspend fun setNickname(nickname: String?) = edit { it.copy(nickname = nickname?.trim()?.ifEmpty { null }) }

    override suspend fun setAccentColor(color: Int?) = edit { it.copy(accentColor = color) }

    override suspend fun completeOnboarding() = edit { it.copy(onboardingDone = true) }

    override suspend fun ensureInitialData() {
        db.withTransaction {
            val profile = profileDao.get() ?: ProfileEntity()
            if (profile.seededAt != null) return@withTransaction
            val now = clock.millis()
            db.listDao().insertAll(
                DefaultLists.all.mapIndexed { index, seed ->
                    ListEntity(
                        id = UUID.randomUUID().toString(),
                        name = seed.name,
                        color = seed.color,
                        position = index,
                        createdAt = now,
                        updatedAt = now,
                    )
                },
            )
            profileDao.upsert(profile.copy(seededAt = now))
        }
    }

    override suspend fun eraseAllData() {
        db.withTransaction {
            db.tagDao().deleteAllCrossRefs()
            db.subtaskDao().deleteAll()
            db.taskDao().deleteAll()
            db.tagDao().deleteAll()
            db.listDao().deleteAll()
            profileDao.deleteAll()
        }
        ensureInitialData()
    }

    private suspend fun edit(change: (ProfileEntity) -> ProfileEntity) {
        db.withTransaction {
            profileDao.upsert(change(profileDao.get() ?: ProfileEntity()))
        }
    }
}
