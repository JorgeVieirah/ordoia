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
package io.github.jorgevieirah.ordoia.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jorgevieirah.ordoia.domain.repository.Appearance
import io.github.jorgevieirah.ordoia.domain.repository.AppearanceRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Guarda a aparência em SharedPreferences: são só duas chaves e não precisam
 * de tabela no Room nem de migração do banco.
 */
@Singleton
class PrefsAppearanceRepository @Inject constructor(
    @ApplicationContext context: Context,
) : AppearanceRepository {

    private val prefs: SharedPreferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())

    override fun observe(): Flow<Appearance> = state.asStateFlow()

    override suspend fun setDarkTheme(enabled: Boolean) = write(state.value.copy(darkTheme = enabled))

    override suspend fun setGlass(enabled: Boolean) = write(state.value.copy(glass = enabled))

    override suspend fun reset() = write(Appearance())

    private fun read() = Appearance(
        darkTheme = prefs.getBoolean(KEY_DARK, true),
        glass = prefs.getBoolean(KEY_GLASS, true),
    )

    private suspend fun write(value: Appearance) {
        state.value = value
        withContext(Dispatchers.IO) {
            prefs.edit(commit = true) {
                putBoolean(KEY_DARK, value.darkTheme)
                putBoolean(KEY_GLASS, value.glass)
            }
        }
    }

    private companion object {
        const val FILE = "aparencia"
        const val KEY_DARK = "tema_escuro"
        const val KEY_GLASS = "vidro"
    }
}
