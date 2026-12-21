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
package io.github.jorgevieirah.ordoia.ui.tag

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.ui.components.EmptyState
import io.github.jorgevieirah.ordoia.ui.components.GlassCard
import io.github.jorgevieirah.ordoia.ui.components.TaskRow
import io.github.jorgevieirah.ordoia.ui.format.countLabel
import io.github.jorgevieirah.ordoia.ui.theme.LocalGlass
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun TagRoute(
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onOpenTask: (String) -> Unit,
    viewModel: TagViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { taskId ->
            scope.launch {
                val result = snackbar.showSnackbar(
                    resources.getString(R.string.msg_completed),
                    resources.getString(R.string.action_undo),
                    duration = SnackbarDuration.Short,
                )
                if (result == SnackbarResult.ActionPerformed) viewModel.undoComplete(taskId)
            }
        }
    }
    TagScreen(state, viewModel.today, onBack, onOpenTask, viewModel::complete)
}

@Composable
fun TagScreen(
    state: TagViewModel.UiState,
    today: LocalDate,
    onBack: () -> Unit,
    onOpenTask: (String) -> Unit,
    onComplete: (TaskItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val count = state.tasks.size
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item(key = "top") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text("#" + (state.tag?.name ?: ""), style = MaterialTheme.typography.headlineSmall, color = colors.primary)
                    if (!state.loading) {
                        Text(
                            countLabel(count, R.string.tag_open_none, R.plurals.tag_open_count),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (count > 0) {
            item(key = "tasks") {
                val glass = LocalGlass.current
                GlassCard(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp)) {
                    state.tasks.forEachIndexed { index, task ->
                        if (index > 0) HorizontalDivider(color = glass.separator)
                        TaskRow(task = task, today = today, onComplete = { onComplete(task) }, onOpen = { onOpenTask(task.id) })
                    }
                }
            }
        } else if (!state.loading) {
            item(key = "empty") {
                EmptyState(Icons.Rounded.Sell, stringResource(R.string.tag_empty_title), stringResource(R.string.tag_empty_text))
            }
        }
    }
}
