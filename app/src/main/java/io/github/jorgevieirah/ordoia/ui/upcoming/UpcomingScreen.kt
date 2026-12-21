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
package io.github.jorgevieirah.ordoia.ui.upcoming

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.domain.model.TaskItem
import io.github.jorgevieirah.ordoia.ui.components.GlassCard
import io.github.jorgevieirah.ordoia.ui.components.ScreenHeader
import io.github.jorgevieirah.ordoia.ui.components.TaskRow
import io.github.jorgevieirah.ordoia.ui.format.Labels
import io.github.jorgevieirah.ordoia.ui.theme.LocalGlass
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun UpcomingRoute(
    snackbar: SnackbarHostState,
    onOpenTask: (String) -> Unit,
    viewModel: UpcomingViewModel = hiltViewModel(),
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
    UpcomingScreen(state, viewModel.today, onOpenTask, viewModel::complete)
}

@Composable
fun UpcomingScreen(
    state: UpcomingViewModel.UiState,
    today: LocalDate,
    onOpenTask: (String) -> Unit,
    onComplete: (TaskItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item(key = "header") {
            ScreenHeader(stringResource(R.string.title_upcoming), stringResource(R.string.upcoming_subtitle))
        }
        state.days.forEach { day ->
            item(key = "day-${day.date}") {
                Text(
                    stringResource(R.string.section_title_count, Labels.day(day.date, today), day.tasks.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (day.date == today.plusDays(1)) colors.primary else colors.onSurface,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                )
                if (day.tasks.isEmpty()) {
                    Text(
                        stringResource(R.string.upcoming_free),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                } else {
                    val glass = LocalGlass.current
                    GlassCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                        day.tasks.forEachIndexed { index, task ->
                            if (index > 0) HorizontalDivider(color = glass.separator)
                            TaskRow(
                                task = task,
                                today = today,
                                showDue = false,
                                onComplete = { onComplete(task) },
                                onOpen = { onOpenTask(task.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}
