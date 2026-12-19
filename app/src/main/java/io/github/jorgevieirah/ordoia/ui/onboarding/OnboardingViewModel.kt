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
package io.github.jorgevieirah.ordoia.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jorgevieirah.ordoia.domain.model.TaskList
import io.github.jorgevieirah.ordoia.domain.repository.ListRepository
import io.github.jorgevieirah.ordoia.domain.repository.ProfileRepository
import io.github.jorgevieirah.ordoia.ui.theme.Accent
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Primeiro uso (H02, H03): nome ou apelido, cor de destaque e as listas iniciais. */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    listRepository: ListRepository,
) : ViewModel() {

    data class UiState(val name: String = "", val accent: Accent = Accent.DEFAULT, val saving: Boolean = false)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** Listas criadas pelo app na primeira abertura, só para mostrar. */
    val startLists: StateFlow<List<TaskList>> = listRepository.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onNameChange(name: String) = _state.update { it.copy(name = name.take(MAX_NAME)) }

    fun onAccentChange(accent: Accent) = _state.update { it.copy(accent = accent) }

    /** Começar: grava nome e cor e fecha o primeiro uso. */
    fun start() = finish(save = true)

    /** Pular: fecha o primeiro uso sem nome e com a cor padrão. */
    fun skip() = finish(save = false)

    private fun finish(save: Boolean) {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            // Garante as listas iniciais mesmo se a abertura do app ainda não terminou de criá-las.
            profileRepository.ensureInitialData()
            if (save) {
                profileRepository.setNickname(_state.value.name)
                profileRepository.setAccentColor(_state.value.accent.storedValue)
            }
            profileRepository.completeOnboarding()
        }
    }

    companion object {
        const val MAX_NAME = 40
    }
}
