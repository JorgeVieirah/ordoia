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
package io.github.jorgevieirah.ordoia.ui.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jorgevieirah.ordoia.domain.repository.ListRepository
import io.github.jorgevieirah.ordoia.domain.repository.TaskRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Onde a tarefa capturada vai parar, conforme a tela aberta (H05). */
sealed interface CaptureTarget {
    /** Na tela Hoje: prazo de hoje. */
    data object Today : CaptureTarget

    /** Nas outras telas: Caixa de entrada, sem lista e sem prazo. */
    data object Inbox : CaptureTarget

    /** Dentro de uma lista: a tarefa já nasce nela. */
    data class InList(val listId: String) : CaptureTarget
}

/**
 * Captura pelo botão + (H04, H05): só o título basta. Também guarda os Desfazer
 * de ações que fecham a tela onde foram feitas.
 */
@HiltViewModel
class CaptureViewModel @Inject constructor(
    private val tasks: TaskRepository,
    private val lists: ListRepository,
    private val clock: Clock,
) : ViewModel() {

    private val captured = Channel<CaptureTarget>(Channel.BUFFERED)

    /** Cada captura salva, para o aviso "Tarefa anotada". */
    val events: Flow<CaptureTarget> = captured.receiveAsFlow()

    /** Devolve falso se o título estiver vazio (nada é salvo). */
    fun capture(title: String, target: CaptureTarget): Boolean {
        val clean = title.trim()
        if (clean.isEmpty()) return false
        viewModelScope.launch {
            when (target) {
                CaptureTarget.Today -> tasks.capture(clean, dueDate = LocalDate.now(clock))
                CaptureTarget.Inbox -> tasks.capture(clean)
                is CaptureTarget.InList -> tasks.capture(clean, listId = target.listId)
            }
            captured.send(target)
        }
        return true
    }

    /** Desfazer da exclusão feita na tela da Tarefa, que já fechou quando o aviso aparece. */
    fun undoDelete(taskId: String) {
        viewModelScope.launch { tasks.undoDelete(taskId) }
    }

    /** Desfazer do arquivamento feito na tela da Lista, que também já fechou. */
    fun unarchiveList(listId: String) {
        viewModelScope.launch { lists.unarchive(listId) }
    }
}
