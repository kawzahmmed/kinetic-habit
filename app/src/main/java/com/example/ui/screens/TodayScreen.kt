package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Habit
import com.example.data.HabitCategory
import com.example.data.HabitDateUtils
import com.example.data.HabitStreakCalculator
import com.example.ui.UiState
import com.example.ui.components.CadenceArcMark
import com.example.ui.components.EditorialPhraseTransition
import com.example.ui.components.EditorialProgressRule
import com.example.ui.components.HabitRowCard
import com.example.ui.components.KineticWordReveal
import com.example.ui.components.PulseSparkDot
import com.example.ui.components.RollingNumber
import com.example.ui.components.SevenDayTickStrip
import com.example.ui.theme.CadenceThemeTokens

@Composable
fun TodayScreen(
    state: UiState<List<Habit>>,
    selectedCategory: HabitCategory?,
    onSelectCategory: (HabitCategory?) -> Unit,
    onToggleHabitToday: (Habit) -> Unit,
    onHabitClick: (Habit) -> Unit,
    onCreateHabitClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayKey = remember { HabitDateUtils.todayKey() }
    val headerDate = remember { HabitDateUtils.formatHeaderDate() }
    val greeting = remember { HabitDateUtils.greetingForHour() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (state) {
            UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Couldn't load habits",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is UiState.Success -> {
                val activeHabits = remember(state.data) { state.data.filter { !it.archived } }
                val filteredHabits = remember(activeHabits, selectedCategory) {
                    if (selectedCategory == null) activeHabits
                    else activeHabits.filter { it.categoryEnum == selectedCategory }
                }
                val scheduledToday = remember(activeHabits, todayKey) {
                    activeHabits.filter { it.isScheduledOn(todayKey) }
                }
                val completedToday = remember(activeHabits, todayKey) {
                    scheduledToday.count { it.isCompletedOn(todayKey) }
                }
                val totalToday = scheduledToday.size
                val completionProgress = if (totalToday == 0) 0f else completedToday.toFloat() / totalToday
                val overallStreak = remember(activeHabits) {
                    HabitStreakCalculator.calculateOverallStreak(activeHabits)
                }
                val milestoneLine = remember(overallStreak, completedToday, totalToday) {
                    when {
                        totalToday > 0 && completedToday == totalToday -> "Every ritual complete today."
                        else -> HabitStreakCalculator.milestoneCaption(overallStreak)
                    }
                }

                if (activeHabits.isEmpty()) {
                    EmptyTodayCanvas(
                        headerDate = headerDate,
                        greeting = greeting,
                        onCreateHabitClick = onCreateHabitClick,
                    )
                } else {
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Top editorial header
                        item(key = "header") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = headerDate,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        PulseSparkDot(
                                            size = 6.dp,
                                            active = completedToday > 0,
                                        )
                                        Text(
                                            text = "$completedToday / $totalToday",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                }
                                KineticWordReveal(
                                    text = greeting,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Spacer(Modifier.height(4.dp))
                                EditorialProgressRule(
                                    progress = completionProgress,
                                    thickness = 2.5.dp,
                                )
                            }
                        }

                        // Hero Streak Monument Card
                        item(key = "streak_hero") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, CadenceThemeTokens.extra.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(22.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "ACTIVE STREAK",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            RollingNumber(
                                                value = overallStreak,
                                                suffix = if (overallStreak == 1) " day" else " days",
                                                style = MaterialTheme.typography.displayLarge.copy(
                                                    fontSize = 60.sp,
                                                    lineHeight = 62.sp,
                                                ),
                                                color = MaterialTheme.colorScheme.onBackground,
                                            )
                                        }
                                        CadenceArcMark(size = 44.dp)
                                    }

                                    EditorialPhraseTransition(
                                        text = milestoneLine,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (totalToday > 0 && completedToday == totalToday) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )

                                    HorizontalDivider(color = CadenceThemeTokens.extra.hairline)

                                    SevenDayTickStrip(habits = activeHabits)
                                }
                            }
                        }

                        // Category Filter Strip
                        item(key = "filters") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { onSelectCategory(null) },
                                    label = {
                                        Text(
                                            text = "All",
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                                        selectedLabelColor = MaterialTheme.colorScheme.background,
                                    ),
                                    modifier = Modifier.testTag("filter_all"),
                                )
                                HabitCategory.entries.forEach { category ->
                                    FilterChip(
                                        selected = selectedCategory == category,
                                        onClick = {
                                            onSelectCategory(if (selectedCategory == category) null else category)
                                        },
                                        label = {
                                            Text(
                                                text = category.label,
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                                            selectedLabelColor = MaterialTheme.colorScheme.background,
                                        ),
                                        modifier = Modifier.testTag("filter_${category.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        // Section heading
                        item(key = "section_label") {
                            Text(
                                text = if (selectedCategory == null) "RITUALS" else selectedCategory.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = CadenceThemeTokens.extra.subtleText,
                                modifier = Modifier.padding(top = 4.dp, start = 2.dp),
                            )
                        }

                        if (filteredHabits.isEmpty()) {
                            item(key = "filtered_empty") {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "No habits in this category yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(20.dp),
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = filteredHabits,
                                key = { _, habit -> habit.id },
                            ) { index, habit ->
                                AnimatedVisibility(
                                    visible = true,
                                    enter = fadeIn() + slideInVertically { (it / 4) + index * 12 },
                                ) {
                                    HabitRowCard(
                                        habit = habit,
                                        todayKey = todayKey,
                                        onToggleToday = { onToggleHabitToday(habit) },
                                        onClick = { onHabitClick(habit) },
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

@Composable
private fun EmptyTodayCanvas(
    headerDate: String,
    greeting: String,
    onCreateHabitClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 520.dp)
            .padding(horizontal = 28.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = headerDate,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            CadenceArcMark(size = 72.dp)
            KineticWordReveal(
                text = stringResource(R.string.empty_title),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.empty_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onCreateHabitClick,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onBackground,
                    contentColor = MaterialTheme.colorScheme.background,
                ),
                modifier = Modifier
                    .height(54.dp)
                    .testTag("empty_create_habit_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.create_habit))
            }
        }

        Spacer(Modifier.height(64.dp))
    }
}
