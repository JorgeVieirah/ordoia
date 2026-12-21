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
package io.github.jorgevieirah.ordoia.domain.repository

import kotlinx.coroutines.flow.Flow

/** Aparência escolhida nas Configurações (H17). O padrão é escuro com vidro (A2). */
data class Appearance(val darkTheme: Boolean = true, val glass: Boolean = true)

interface AppearanceRepository {
    fun observe(): Flow<Appearance>
    suspend fun setDarkTheme(enabled: Boolean)
    suspend fun setGlass(enabled: Boolean)

    /** Volta ao padrão. Usado ao apagar todos os dados. */
    suspend fun reset()
}
