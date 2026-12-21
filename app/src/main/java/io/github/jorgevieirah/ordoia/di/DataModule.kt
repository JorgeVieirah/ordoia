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
package io.github.jorgevieirah.ordoia.di

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.jorgevieirah.ordoia.data.local.OrdoDatabase
import io.github.jorgevieirah.ordoia.data.repository.RoomListRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomProfileRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTagRepository
import io.github.jorgevieirah.ordoia.data.repository.RoomTaskRepository
import io.github.jorgevieirah.ordoia.data.settings.PrefsAppearanceRepository
import io.github.jorgevieirah.ordoia.domain.repository.AppearanceRepository
import io.github.jorgevieirah.ordoia.domain.repository.ListRepository
import io.github.jorgevieirah.ordoia.domain.repository.ProfileRepository
import io.github.jorgevieirah.ordoia.domain.repository.TagRepository
import io.github.jorgevieirah.ordoia.domain.repository.TaskRepository
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): OrdoDatabase =
        Room.databaseBuilder(context, OrdoDatabase::class.java, OrdoDatabase.NAME).build()

    /** Relógio no fuso do celular; os testes usam um relógio fixo. */
    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: RoomTaskRepository): TaskRepository

    @Binds
    @Singleton
    abstract fun bindListRepository(impl: RoomListRepository): ListRepository

    @Binds
    @Singleton
    abstract fun bindTagRepository(impl: RoomTagRepository): TagRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: RoomProfileRepository): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindAppearanceRepository(impl: PrefsAppearanceRepository): AppearanceRepository
}
