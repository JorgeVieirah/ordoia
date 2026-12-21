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
package io.github.jorgevieirah.ordoia.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Badge
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.jorgevieirah.ordoia.R
import io.github.jorgevieirah.ordoia.ui.capture.CaptureSheet
import io.github.jorgevieirah.ordoia.ui.capture.CaptureTarget
import io.github.jorgevieirah.ordoia.ui.capture.CaptureViewModel
import io.github.jorgevieirah.ordoia.ui.components.OrdoBackground
import io.github.jorgevieirah.ordoia.ui.inbox.InboxRoute
import io.github.jorgevieirah.ordoia.ui.screens.PlaceholderScreen
import io.github.jorgevieirah.ordoia.ui.task.TaskDetailRoute
import io.github.jorgevieirah.ordoia.ui.task.TaskDetailViewModel
import io.github.jorgevieirah.ordoia.ui.upcoming.UpcomingRoute
import io.github.jorgevieirah.ordoia.ui.theme.LocalGlass
import io.github.jorgevieirah.ordoia.ui.today.TodayRoute
import kotlinx.coroutines.launch

/** Os 4 destinos da barra inferior (A2). Lista e Tarefa abrem por cima, nos próximos PRs. */
enum class TopDestination(val route: String, val labelRes: Int, val titleRes: Int, val icon: ImageVector) {
    HOJE("hoje", R.string.nav_today, R.string.title_today, Icons.Rounded.Today),
    ENTRADA("entrada", R.string.nav_inbox, R.string.title_inbox, Icons.Rounded.Inbox),
    PROXIMOS("proximos", R.string.nav_upcoming, R.string.title_upcoming, Icons.Rounded.DateRange),
    LISTAS("listas", R.string.nav_lists, R.string.title_lists, Icons.AutoMirrored.Rounded.FormatListBulleted),
}

/** Tarefa aberta por cima das telas principais. */
private const val TASK_ROUTE = "tarefa/{${TaskDetailViewModel.ARG_TASK_ID}}"

@Composable
fun OrdoApp(
    inboxCount: Int,
    nickname: String?,
    captureViewModel: CaptureViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination
    val currentTop = TopDestination.entries.firstOrNull { dest -> current?.hierarchy?.any { it.route == dest.route } == true }
    val snackbar = remember { SnackbarHostState() }
    var captureOpen by rememberSaveable { mutableStateOf(false) }
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val onTask = current?.route == TASK_ROUTE

    val openTask: (String) -> Unit = { id -> navController.navigate("tarefa/$id") }

    // Volta só se a tela da Tarefa ainda estiver aberta (evita voltar duas vezes).
    val closeTask: () -> Unit = {
        if (navController.currentDestination?.route == TASK_ROUTE) navController.popBackStack()
    }

    val onTaskDeleted: (String) -> Unit = { id ->
        closeTask()
        scope.launch {
            val result = snackbar.showSnackbar(
                resources.getString(R.string.msg_deleted),
                resources.getString(R.string.action_undo),
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) captureViewModel.undoDelete(id)
        }
    }

    val goTo: (TopDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(captureViewModel) {
        captureViewModel.events.collect { target ->
            val text = when (target) {
                CaptureTarget.Today -> R.string.msg_captured
                CaptureTarget.Inbox -> R.string.msg_captured_inbox
            }
            snackbar.showSnackbar(resources.getString(text))
        }
    }

    // H05: no Hoje a tarefa já ganha prazo de hoje; nas outras telas vai para a Caixa de entrada.
    val target = if (currentTop == TopDestination.HOJE) CaptureTarget.Today else CaptureTarget.Inbox

    OrdoBackground(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbar) },
            floatingActionButton = {
                // Em Listas o + vai criar lista, o que chega no PR 4. Na Tarefa não há +.
                if (currentTop != null && currentTop != TopDestination.LISTAS) {
                    FloatingActionButton(
                        onClick = { captureOpen = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.capture_title))
                    }
                }
            },
            bottomBar = {
                // A Tarefa abre por cima, sem a barra inferior (A2).
                if (!onTask) {
                    OrdoNavigationBar(
                        isSelected = { dest -> dest == currentTop },
                        inboxCount = inboxCount,
                        onSelect = goTo,
                    )
                }
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = TopDestination.HOJE.route,
                modifier = Modifier.padding(padding),
            ) {
                composable(TopDestination.HOJE.route) {
                    TodayRoute(
                        nickname = nickname,
                        snackbar = snackbar,
                        onOpenInbox = { goTo(TopDestination.ENTRADA) },
                        onOpenTask = openTask,
                    )
                }
                composable(TopDestination.ENTRADA.route) {
                    InboxRoute(snackbar = snackbar, onOpenTask = openTask)
                }
                composable(TopDestination.PROXIMOS.route) {
                    UpcomingRoute(snackbar = snackbar, onOpenTask = openTask)
                }
                composable(TopDestination.LISTAS.route) {
                    PlaceholderScreen(title = stringResource(TopDestination.LISTAS.titleRes))
                }
                composable(
                    route = TASK_ROUTE,
                    arguments = listOf(navArgument(TaskDetailViewModel.ARG_TASK_ID) { type = NavType.StringType }),
                ) {
                    TaskDetailRoute(snackbar = snackbar, onBack = closeTask, onDeleted = onTaskDeleted)
                }
            }
        }
        if (captureOpen) {
            CaptureSheet(
                target = target,
                onSubmit = { title -> captureViewModel.capture(title, target) },
                onDismiss = { captureOpen = false },
            )
        }
    }
}

@Composable
private fun OrdoNavigationBar(
    isSelected: (TopDestination) -> Boolean,
    inboxCount: Int,
    onSelect: (TopDestination) -> Unit,
) {
    val glass = LocalGlass.current
    Box(Modifier.border(width = 1.dp, color = glass.border)) {
        NavigationBar(containerColor = glass.card.compositeOver(glass.background)) {
            TopDestination.entries.forEach { dest ->
                val label = stringResource(dest.labelRes)
                NavigationBarItem(
                    selected = isSelected(dest),
                    onClick = { onSelect(dest) },
                    label = { Text(label) },
                    icon = {
                        if (dest == TopDestination.ENTRADA && inboxCount > 0) {
                            BadgedBox(badge = { Badge { Text(inboxCount.toString()) } }) {
                                Icon(dest.icon, contentDescription = null)
                            }
                        } else {
                            Icon(dest.icon, contentDescription = null)
                        }
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                )
            }
        }
    }
}

private fun Color.compositeOver(background: Color): Color {
    val a = alpha
    return Color(
        red = red * a + background.red * (1 - a),
        green = green * a + background.green * (1 - a),
        blue = blue * a + background.blue * (1 - a),
        alpha = 1f,
    )
}
