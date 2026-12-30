package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.Habit
import com.example.data.HabitAccent
import com.example.data.HabitCategory
import com.example.data.HabitDateUtils
import com.example.data.HabitDraft
import com.example.data.WeekdayCode
import com.example.ui.theme.CadenceThemeTokens

@Composable
fun HabitRowCard(
    habit: Habit,
    todayKey: String,
    onToggleToday: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val completed = habit.isCompletedOn(todayKey)
    val accent = habitAccentColor(habit.accentEnum)
    val ringScale by animateFloatAsState(
        targetValue = if (completed) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "ring_scale",
    )
    val fillColor by animateColorAsState(
        targetValue = if (completed) accent else Color.Transparent,
        label = "ring_fill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (completed) accent.copy(alpha = 0.35f) else CadenceThemeTokens.extra.hairline,
        label = "card_border",
    )

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("habit_card_${habit.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Dedicated 48.dp touch target around the crisp geometric completion ring
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Checkbox,
                        onClickLabel = stringResource(R.string.cd_toggle_complete),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleToday()
                        },
                    )
                    .semantics {
                        contentDescription = if (completed) {
                            "${habit.title}, completed today. Double tap to undo."
                        } else {
                            "${habit.title}, not completed today. Double tap to complete."
                        }
                    }
                    .testTag("habit_toggle_${habit.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                        }
                        .clip(CircleShape)
                        .background(fillColor)
                        .border(
                            width = 2.dp,
                            color = if (completed) accent else accent.copy(alpha = 0.65f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (completed) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                KineticStrikethroughTitle(
                    text = habit.title,
                    completed = completed,
                    style = MaterialTheme.typography.titleMedium,
                    lineColor = accent,
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = habit.categoryEnum.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                    if (habit.reminderEnabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = habit.formattedReminderTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (habit.cue.isNotBlank() && !completed) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = habit.cue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            // Trailing rolling streak counter
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (habit.currentStreak > 0) {
                    PulseSparkDot(
                        color = accent,
                        size = 6.dp,
                        active = completed,
                    )
                }
                RollingNumber(
                    value = habit.currentStreak,
                    suffix = "d",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (habit.currentStreak > 0) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        CadenceThemeTokens.extra.subtleText
                    },
                )
            }
        }
    }
}

@Composable
fun SevenDayTickStrip(
    habits: List<Habit>,
    modifier: Modifier = Modifier,
) {
    val active = habits.filter { !it.archived }
    val keys = remember { HabitDateUtils.lastNDaysKeys(7) }
    val todayKey = remember { HabitDateUtils.todayKey() }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        keys.forEach { key ->
            val weekday = WeekdayCode.fromDateKey(key)
            val isToday = key == todayKey
            val scheduledCount = active.count { it.isScheduledOn(key) }
            val completedCount = active.count { it.isCompletedOn(key) }
            val ratio = if (scheduledCount == 0) 0f else (completedCount.toFloat() / scheduledCount).coerceIn(0f, 1f)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = weekday.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (isToday) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Box(
                    modifier = Modifier
                        .size(width = 28.dp, height = 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(CadenceThemeTokens.extra.hairline),
                ) {
                    if (ratio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (ratio >= 1f || isToday) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                    }
                                ),
                        )
                    }
                }
                Text(
                    text = HabitDateUtils.formatDayOfMonth(key),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isToday) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        CadenceThemeTokens.extra.subtleText
                    },
                )
            }
        }
    }
}

/**
 * 12-week minimal geometric rhythm heatmap rendered cleanly on Canvas.
 */
@Composable
fun RhythmHeatmapCanvas(
    habits: List<Habit>,
    weeks: Int = 12,
    modifier: Modifier = Modifier,
) {
    val active = habits.filter { !it.archived }
    val totalDays = weeks * 7
    val keys = remember(totalDays) { HabitDateUtils.lastNDaysKeys(totalDays) }
    val ratios = remember(active, keys) {
        keys.map { key ->
            val scheduled = active.count { it.isScheduledOn(key) }
            val completed = active.count { it.isCompletedOn(key) }
            if (scheduled == 0) 0f else (completed.toFloat() / scheduled).coerceIn(0f, 1f)
        }
    }

    val emptyColor = CadenceThemeTokens.extra.hairline
    val activeColor = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .semantics {
                contentDescription = "Twelve week habit consistency heatmap"
            },
    ) {
        val gap = 5.dp.toPx()
        val cellWidth = (size.width - gap * (weeks - 1)) / weeks
        val cellHeight = (size.height - gap * 6) / 7f
        val cellSize = minOf(cellWidth, cellHeight)
        val totalGridWidth = cellSize * weeks + gap * (weeks - 1)
        val offsetX = (size.width - totalGridWidth) / 2f
        val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())

        for (index in ratios.indices) {
            val col = index / 7
            val row = index % 7
            val ratio = ratios[index]
            val color = when {
                ratio <= 0f -> emptyColor.copy(alpha = 0.7f)
                ratio < 0.35f -> activeColor.copy(alpha = 0.28f)
                ratio < 0.7f -> activeColor.copy(alpha = 0.56f)
                ratio < 1f -> activeColor.copy(alpha = 0.80f)
                else -> activeColor
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(
                    x = offsetX + col * (cellSize + gap),
                    y = row * (cellSize + gap),
                ),
                size = Size(cellSize, cellSize),
                cornerRadius = corner,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitEditorSheet(
    initialHabit: Habit? = null,
    isSaving: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (HabitDraft) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialHabit) { mutableStateOf(initialHabit?.title ?: "") }
    var cue by remember(initialHabit) { mutableStateOf(initialHabit?.cue ?: "") }
    var category by remember(initialHabit) { mutableStateOf(initialHabit?.categoryEnum ?: HabitCategory.MIND) }
    var accent by remember(initialHabit) { mutableStateOf(initialHabit?.accentEnum ?: HabitAccent.VERMILION) }
    var selectedDays by remember(initialHabit) {
        mutableStateOf(initialHabit?.targetDays?.toSet() ?: WeekdayCode.allCodes.toSet())
    }
    var reminderEnabled by remember(initialHabit) { mutableStateOf(initialHabit?.reminderEnabled ?: true) }
    var reminderHour by remember(initialHabit) { mutableIntStateOf(initialHabit?.reminderHourInt ?: 8) }
    var reminderMinute by remember(initialHabit) { mutableIntStateOf(initialHabit?.reminderMinuteInt ?: 0) }
    var showTimePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val titleError = stringResource(R.string.error_title_length)
    val cueError = stringResource(R.string.error_cue_length)
    val daysError = stringResource(R.string.error_days_empty)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CadenceThemeTokens.extra.hairline),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = stringResource(if (initialHabit == null) R.string.create_habit else R.string.edit_habit),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 60) {
                        title = it
                        validationError = null
                    }
                },
                label = { Text("Habit name") },
                placeholder = { Text("Read 20 pages, Morning walk…") },
                singleLine = true,
                supportingText = {
                    Text(
                        "${title.length}/60",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_title_input"),
            )

            OutlinedTextField(
                value = cue,
                onValueChange = {
                    if (it.length <= 100) {
                        cue = it
                        validationError = null
                    }
                },
                label = { Text("Anchor cue (optional)") },
                placeholder = { Text("After morning coffee…") },
                singleLine = true,
                supportingText = {
                    Text(
                        "${cue.length}/100",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_cue_input"),
            )

            // Category chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "CATEGORY",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HabitCategory.entries.forEach { item ->
                        val selected = item == category
                        FilterChip(
                            selected = selected,
                            onClick = { category = item },
                            label = {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.onSurface,
                                selectedLabelColor = MaterialTheme.colorScheme.surface,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Accent color dots (each with >= 48.dp touch target)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ACCENT INK",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HabitAccent.entries.forEach { swatch ->
                        val swatchColor = habitAccentColor(swatch)
                        val selected = swatch == accent
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.RadioButton,
                                    onClick = { accent = swatch },
                                )
                                .semantics { contentDescription = swatch.label },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 32.dp else 24.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                }
            }

            // Repeat days selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "REPEAT DAYS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    WeekdayCode.entries.forEach { day ->
                        val selected = day.name in selectedDays
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Checkbox,
                                    onClick = {
                                        selectedDays = if (selected) {
                                            selectedDays - day.name
                                        } else {
                                            selectedDays + day.name
                                        }
                                        validationError = null
                                    },
                                )
                                .semantics { contentDescription = day.fullLabel },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = day.shortLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.surface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Daily reminder toggle + time picker trigger
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (reminderEnabled) {
                            Icons.Outlined.NotificationsActive
                        } else {
                            Icons.Outlined.NotificationsOff
                        },
                        contentDescription = null,
                        tint = if (reminderEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily reminder",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (reminderEnabled) {
                            TextButton(
                                onClick = { showTimePicker = true },
                                modifier = Modifier.testTag("editor_time_button"),
                            ) {
                                Text(
                                    text = HabitDateUtils.formatTime24h(reminderHour, reminderMinute),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag("editor_reminder_switch"),
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        val trimmedCue = cue.trim()
                        when {
                            trimmedTitle.isEmpty() || trimmedTitle.length > 60 -> validationError = titleError
                            trimmedCue.length > 100 -> validationError = cueError
                            selectedDays.isEmpty() -> validationError = daysError
                            else -> onSave(
                                HabitDraft(
                                    title = trimmedTitle,
                                    cue = trimmedCue,
                                    category = category,
                                    accent = accent,
                                    targetDays = WeekdayCode.entries
                                        .map { it.name }
                                        .filter { it in selectedDays },
                                    reminderEnabled = reminderEnabled,
                                    reminderHour = reminderHour,
                                    reminderMinute = reminderMinute,
                                )
                            )
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onSurface,
                        contentColor = MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("save_habit_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.surface,
                        )
                    } else {
                        Text(stringResource(R.string.save_habit))
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        TimePickerModalDialog(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            onDismiss = { showTimePicker = false },
            onConfirm = { h, m ->
                reminderHour = h
                reminderMinute = m
                showTimePicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerModalDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = true,
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "REMINDER TIME",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TimePicker(state = state)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(state.hour, state.minute) },
                        modifier = Modifier.testTag("confirm_time_button"),
                    ) {
                        Text("Set time")
                    }
                }
            }
        }
    }
}
