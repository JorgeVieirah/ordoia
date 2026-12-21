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
package io.github.jorgevieirah.ordoia.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jorgevieirah.ordoia.domain.repository.Appearance
import io.github.jorgevieirah.ordoia.domain.repository.AppearanceRepository
import io.github.jorgevieirah.ordoia.domain.repository.ProfileRepository
import io.github.jorgevieirah.ordoia.ui.theme.Accent
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Configurações (H17): nome, cor de destaque, aparência e apagar todos os dados. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val profile: ProfileRepository,
    private val appearance: AppearanceRepository,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = true,
        val nickname: String = "",
        val accent: Accent = Accent.DEFAULT,
        val appearance: Appearance = Appearance(),
    )

    val state: StateFlow<UiState> = combine(profile.observe(), appearance.observe()) { p, a ->
        UiState(loading = false, nickname = p.nickname.orEmpty(), accent = Accent.fromStored(p.accentColor), appearance = a)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    // O nome fica na tela enquanto a pessoa digita e é salvo logo depois, como na Tarefa.
    private val _name = MutableStateFlow<String?>(null)
    val name: StateFlow<String?> = _name.asStateFlow()
    private var nameJob: Job? = null

    fun onNameChange(text: String) {
        _name.value = text.take(MAX_NAME)
        nameJob?.cancel()
        nameJob = viewModelScope.launch {
            delay(SAVE_DELAY_MS)
            saveName()
        }
    }

    /** Salva na hora, ao sair da tela. */
    fun flushName() {
        nameJob?.cancel()
        viewModelScope.launch { withContext(NonCancellable) { saveName() } }
    }

    private suspend fun saveName() {
        val text = _name.value ?: return
        profile.setNickname(text)
    }

    fun setAccent(accent: Accent) {
        viewModelScope.launch { profile.setAccentColor(accent.storedValue) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { appearance.setDarkTheme(enabled) }
    }

    fun setGlass(enabled: Boolean) {
        viewModelScope.launch { appearance.setGlass(enabled) }
    }

    /**
     * Apaga tarefas, listas, etiquetas, nome e cor e volta ao primeiro uso (H17).
     * Só aceita a palavra de confirmação digitada certinho.
     */
    fun eraseAll(confirmation: String): Boolean {
        if (!isConfirmation(confirmation)) return false
        nameJob?.cancel()
        _name.value = null
        viewModelScope.launch {
            withContext(NonCancellable) {
                appearance.reset()
                profile.eraseAllData()
            }
        }
        return true
    }

    companion object {
        const val MAX_NAME = 40
        const val CONFIRM_WORD = "APAGAR"
        private const val SAVE_DELAY_MS = 600L

        fun isConfirmation(text: String): Boolean = text.trim() == CONFIRM_WORD
    }
}
