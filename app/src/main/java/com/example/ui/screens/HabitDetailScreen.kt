package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Habit
import com.example.data.HabitDateUtils
import com.example.data.HabitStreakCalculator
import com.example.data.WeekdayCode
import com.example.ui.components.EditorialPhraseTransition
import com.example.ui.components.KineticWordReveal
import com.example.ui.components.PulseSparkDot
import com.example.ui.components.RollingNumber
import com.example.ui.components.TimePickerModalDialog
import com.example.ui.components.habitAccentColor
import com.example.ui.theme.CadenceThemeTokens

@Composable
fun HabitDetailScreen(
    habit: Habit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleDate: (String) -> Unit,
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val accent = habitAccentColor(habit.accentEnum)
    val todayKey = remember { HabitDateUtils.todayKey() }
    val doneToday = habit.isCompletedOn(todayKey)
    val last28Days = remember { HabitDateUtils.lastNDaysKeys(28) }
    val doneSet = remember(habit.completedDates) { habit.completedDateSet }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar with Back, Edit, Delete (>= 48.dp touch targets)
            item(key = "detail_topbar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                    Row {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("detail_edit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.edit_habit),
                            )
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("detail_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.delete_habit),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            // Title & category hero
            item(key = "detail_hero") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PulseSparkDot(color = accent, size = 7.dp, active = doneToday)
                        Text(
                            text = habit.categoryEnum.label.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                        )
                    }
                    KineticWordReveal(
                        text = habit.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (habit.cue.isNotBlank()) {
                        Text(
                            text = habit.cue,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Giant Rolling Streak Card
            item(key = "detail_streak_card") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, CadenceThemeTokens.extra.hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = "CURRENT STREAK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        RollingNumber(
                            value = habit.currentStreak,
                            suffix = if (habit.currentStreak == 1) " day" else " days",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 64.sp,
                                lineHeight = 66.sp,
                            ),
                            color = accent,
                        )
                        EditorialPhraseTransition(
                            text = HabitStreakCalculator.milestoneCaption(habit.currentStreak),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        HorizontalDivider(color = CadenceThemeTokens.extra.hairline)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            DetailMiniStat("BEST STREAK", "${maxOf(habit.bestStreak.toInt(), habit.currentStreak)}d")
                            DetailMiniStat("CHECK-INS", habit.totalCompletions.toString())
                            DetailMiniStat(
                                "FREQUENCY",
                                "${habit.targetDays.size}/wk",
                            )
                        }
                    }
                }
            }

            // Primary Today Check-In Button
            item(key = "detail_complete_cta") {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleDate(todayKey)
                    },
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (doneToday) accent else MaterialTheme.colorScheme.onBackground,
                        contentColor = if (doneToday) Color.White else MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("detail_complete_button"),
                ) {
                    if (doneToday) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(if (doneToday) R.string.completed_today else R.string.complete_today),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }

            // Interactive 28-Day Backfill Calendar Grid
            item(key = "detail_calendar") {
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
                                text = "LAST 28 DAYS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Tap to toggle",
                                style = MaterialTheme.typography.labelSmall,
                                color = CadenceThemeTokens.extra.subtleText,
                            )
                        }

                        val rows = last28Days.chunked(7)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rows.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    week.forEach { dayKey ->
                                        val completed = dayKey in doneSet
                                        val isToday = dayKey == todayKey
                                        val dayNum = HabitDateUtils.formatDayOfMonth(dayKey)
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    when {
                                                        completed -> accent
                                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                                    }
                                                )
                                                .border(
                                                    width = if (isToday) 1.5.dp else 0.dp,
                                                    color = if (isToday) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                                    shape = RoundedCornerShape(10.dp),
                                                )
                                                .clickable {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onToggleDate(dayKey)
                                                }
                                                .semantics {
                                                    contentDescription = "$dayKey, ${if (completed) "completed" else "not completed"}"
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = dayNum,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (completed) Color.White
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Reminder & Repeat Schedule card
            item(key = "detail_reminder") {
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
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = if (habit.reminderEnabled) accent else CadenceThemeTokens.extra.subtleText,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Daily reminder",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = if (habit.reminderEnabled) habit.formattedReminderTime else "Paused",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (habit.reminderEnabled) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = habit.reminderEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateReminder(enabled, habit.reminderHourInt, habit.reminderMinuteInt)
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = accent),
                            )
                        }

                        if (habit.reminderEnabled) {
                            OutlinedButton(
                                onClick = { showTimePicker = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Change reminder time (${habit.formattedReminderTime})")
                            }
                        }

                        HorizontalDivider(color = CadenceThemeTokens.extra.hairline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            WeekdayCode.entries.forEach { day ->
                                val scheduled = day.name in habit.targetDays
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (scheduled) MaterialTheme.colorScheme.onBackground
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = day.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (scheduled) MaterialTheme.colorScheme.background
                                        else CadenceThemeTokens.extra.subtleText,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(36.dp))
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text(stringResource(R.string.delete_habit))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showTimePicker) {
        TimePickerModalDialog(
            initialHour = habit.reminderHourInt,
            initialMinute = habit.reminderMinuteInt,
            onDismiss = { showTimePicker = false },
            onConfirm = { h, m ->
                showTimePicker = false
                onUpdateReminder(true, h, m)
            },
        )
    }
}

@Composable
private fun DetailMiniStat(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CadenceThemeTokens.extra.subtleText,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
