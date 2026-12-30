package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Habit
import com.example.data.HabitDateUtils
import com.example.data.HabitStreakCalculator
import com.example.ui.UiState
import com.example.ui.components.KineticWordReveal
import com.example.ui.components.RhythmHeatmapCanvas
import com.example.ui.components.RollingNumber
import com.example.ui.components.habitAccentColor
import com.example.ui.theme.CadenceThemeTokens

@Composable
fun StreaksScreen(
    state: UiState<List<Habit>>,
    onHabitClick: (Habit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val last14Days = remember { HabitDateUtils.lastNDaysKeys(14) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (state) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            is UiState.Success -> {
                val activeHabits = remember(state.data) {
                    state.data.filter { !it.archived }
                        .sortedByDescending { it.currentStreak }
                }
                val bestStreak = remember(activeHabits) {
                    HabitStreakCalculator.calculateBestStreakEver(activeHabits)
                }
                val totalCompletions = remember(activeHabits) {
                    activeHabits.sumOf { it.totalCompletions.toInt() }
                }
                val thirtyDayRate = remember(activeHabits) {
                    HabitStreakCalculator.calculateThirtyDayRate(activeHabits)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 16.dp,
                        bottom = 104.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "streaks_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "CONSISTENCY",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            KineticWordReveal(
                                text = "Momentum",
                                style = MaterialTheme.typography.displaySmall,
                            )
                        }
                    }

                    // Key KPI Trio
                    item(key = "kpi_row") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatTileCard(
                                label = "BEST",
                                value = bestStreak,
                                suffix = "d",
                                modifier = Modifier.weight(1f),
                            )
                            StatTileCard(
                                label = "TOTAL",
                                value = totalCompletions,
                                suffix = "",
                                modifier = Modifier.weight(1f),
                            )
                            StatTileCard(
                                label = "30D RATE",
                                value = thirtyDayRate,
                                suffix = "%",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // 12-week heatmap card
                    item(key = "heatmap") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, CadenceThemeTokens.extra.hairline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "12-WEEK RHYTHM",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "LESS  ·  MORE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CadenceThemeTokens.extra.subtleText,
                                    )
                                }
                                RhythmHeatmapCanvas(habits = activeHabits, weeks = 12)
                            }
                        }
                    }

                    item(key = "breakdown_title") {
                        Text(
                            text = "HABIT STREAKS",
                            style = MaterialTheme.typography.labelSmall,
                            color = CadenceThemeTokens.extra.subtleText,
                            modifier = Modifier.padding(top = 6.dp, start = 2.dp),
                        )
                    }

                    if (activeHabits.isEmpty()) {
                        item(key = "streaks_empty") {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Create your first habit to start tracking streaks and consistency.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp),
                                )
                            }
                        }
                    } else {
                        items(activeHabits, key = { it.id }) { habit ->
                            val accent = habitAccentColor(habit.accentEnum)
                            val doneSet = remember(habit.completedDates) { habit.completedDateSet }

                            Surface(
                                onClick = { onHabitClick(habit) },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, CadenceThemeTokens.extra.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("streak_row_${habit.id}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = habit.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "Best ${maxOf(habit.bestStreak.toInt(), habit.currentStreak)}d · ${habit.totalCompletions} check-ins",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        RollingNumber(
                                            value = habit.currentStreak,
                                            suffix = "d",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = accent,
                                        )
                                    }

                                    // 14-day dot bar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        last14Days.forEach { dayKey ->
                                            val done = dayKey in doneSet
                                            val scheduled = habit.isScheduledOn(dayKey)
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            done -> accent
                                                            scheduled -> CadenceThemeTokens.extra.hairline
                                                            else -> CadenceThemeTokens.extra.hairline.copy(alpha = 0.35f)
                                                        }
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTileCard(
    label: String,
    value: Int,
    suffix: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CadenceThemeTokens.extra.hairline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            RollingNumber(
                value = value,
                suffix = suffix,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}
