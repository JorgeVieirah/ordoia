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
package io.github.jorgevieirah.ordoia

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.github.jorgevieirah.ordoia.domain.repository.ProfileRepository
import io.github.jorgevieirah.ordoia.domain.repository.TaskRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class OrdoApplication : Application() {

    @Inject lateinit var profileRepository: ProfileRepository

    @Inject lateinit var taskRepository: TaskRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            // H02: listas iniciais só na primeira abertura.
            profileRepository.ensureInitialData()
            // H12: excluídas há mais de 30 dias são apagadas de vez.
            taskRepository.purgeDeleted()
        }
    }
}
