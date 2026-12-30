package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.CadenceDatabase
import com.example.data.Habit
import com.example.data.HabitRepository
import com.example.data.ThemePreferences
import com.example.reminders.ReminderScheduler
import com.example.ui.HabitEvent
import com.example.ui.HabitViewModel
import com.example.ui.UiState
import com.example.ui.components.HabitEditorSheet
import com.example.ui.screens.HabitDetailScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.StreaksScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.CadenceThemeTokens
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

private const val ROUTE_TODAY = "today"
private const val ROUTE_STREAKS = "streaks"
private const val ROUTE_REMINDERS = "reminders"
private const val ROUTE_DETAIL = "detail/{habitId}"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TopTabs = listOf(
    NavTab(ROUTE_TODAY, R.string.nav_today, Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    NavTab(ROUTE_STREAKS, R.string.nav_streaks, Icons.Filled.ShowChart, Icons.Outlined.ShowChart),
    NavTab(ROUTE_REMINDERS, R.string.nav_reminders, Icons.Filled.Notifications, Icons.Outlined.Notifications),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureChannel(applicationContext)
        setContent {
            val context = LocalContext.current
            val themePrefs = remember(context) { ThemePreferences(context) }
            val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val scope = rememberCoroutineScope()

            CadenceTheme(themeMode = themeMode) {
                CadenceMainShell(
                    themeMode = themeMode,
                    onChangeThemeMode = { mode ->
                        scope.launch { themePrefs.setThemeMode(mode) }
                    },
                )
            }
        }
    }
}

@Composable
private fun CadenceMainShell(
    themeMode: ThemeMode,
    onChangeThemeMode: (ThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: HabitViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dao = CadenceDatabase.getInstance(app).habitDao()
                HabitViewModel(HabitRepository(dao))
            }
        },
    )

    val habitsState by viewModel.habitsState.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }

    // Mirror active reminders into local AlarmManager whenever Room DB updates
    LaunchedEffect(habitsState) {
        val loaded = (habitsState as? UiState.Success)?.data
        if (loaded != null) {
            ReminderScheduler.syncHabits(context, loaded)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is HabitEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is HabitEvent.StreakUpdated -> {
                    val text = if (event.completed) {
                        if (event.streak > 1) "${event.habitTitle} · ${event.streak}-day streak"
                        else "${event.habitTitle} completed"
                    } else {
                        "Unchecked ${event.habitTitle}"
                    }
                    snackbarHostState.showSnackbar(text)
                }
                HabitEvent.HabitDeleted -> snackbarHostState.showSnackbar("Habit removed")
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_TODAY
    val isDetailScreen = currentRoute.startsWith("detail/")

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (!isDetailScreen && currentRoute != ROUTE_REMINDERS) {
                    FloatingActionButton(
                        onClick = {
                            editingHabit = null
                            showEditorSheet = true
                        },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                        modifier = Modifier.testTag("add_habit_fab"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_add_habit),
                        )
                    }
                }
            },
            bottomBar = {
                if (!useNavRail && !isDetailScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        TopTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_TODAY) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = CadenceThemeTokens.extra.subtleText,
                                    unselectedTextColor = CadenceThemeTokens.extra.subtleText,
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail && !isDetailScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        TopTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_TODAY) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_TODAY,
                    ) {
                        composable(ROUTE_TODAY) {
                            TodayScreen(
                                state = habitsState,
                                selectedCategory = selectedCategory,
                                onSelectCategory = viewModel::selectCategory,
                                onToggleHabitToday = viewModel::toggleHabitToday,
                                onHabitClick = { habit ->
                                    navController.navigate("detail/${habit.id}")
                                },
                                onCreateHabitClick = {
                                    editingHabit = null
                                    showEditorSheet = true
                                },
                            )
                        }
                        composable(ROUTE_STREAKS) {
                            StreaksScreen(
                                state = habitsState,
                                onHabitClick = { habit ->
                                    navController.navigate("detail/${habit.id}")
                                },
                            )
                        }
                        composable(ROUTE_REMINDERS) {
                            RemindersScreen(
                                state = habitsState,
                                themeMode = themeMode,
                                onChangeThemeMode = onChangeThemeMode,
                                onUpdateReminder = viewModel::updateReminder,
                                onGenerateBackupJson = viewModel::generateBackupJson,
                                onRestoreBackupJson = viewModel::restoreFromBackupJson,
                                onClearAllLocalData = {
                                    ReminderScheduler.clearAllReminders(context)
                                    viewModel.clearAllLocalData()
                                },
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                            )
                        }
                        composable(
                            route = ROUTE_DETAIL,
                            arguments = listOf(navArgument("habitId") { type = NavType.StringType }),
                        ) { entry ->
                            val habitId = entry.arguments?.getString("habitId").orEmpty()
                            val habit = (habitsState as? UiState.Success)
                                ?.data
                                ?.firstOrNull { it.id == habitId }
                            if (habit != null) {
                                HabitDetailScreen(
                                    habit = habit,
                                    onBack = { navController.popBackStack() },
                                    onEdit = {
                                        editingHabit = habit
                                        showEditorSheet = true
                                    },
                                    onDelete = {
                                        viewModel.deleteHabit(habit.id) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onToggleDate = { dateKey ->
                                        viewModel.toggleHabitOnDate(habit, dateKey)
                                    },
                                    onUpdateReminder = { enabled, hour, minute ->
                                        viewModel.updateReminder(habit.id, enabled, hour, minute)
                                    },
                                )
                            } else {
                                LaunchedEffect(habitsState) {
                                    if (habitsState is UiState.Success) {
                                        navController.popBackStack()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        HabitEditorSheet(
            initialHabit = editingHabit,
            isSaving = isSaving,
            onDismiss = {
                showEditorSheet = false
                editingHabit = null
            },
            onSave = { draft ->
                val target = editingHabit
                if (target == null) {
                    viewModel.createHabit(draft) {
                        showEditorSheet = false
                    }
                } else {
                    viewModel.updateHabit(target.id, draft) {
                        showEditorSheet = false
                        editingHabit = null
                    }
                }
            },
        )
    }
}
