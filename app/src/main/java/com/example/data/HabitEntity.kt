package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val cue: String,
    val category: String,
    val accentKey: String,
    val targetDaysCsv: String,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val completedDatesCsv: String,
    val bestStreak: Int,
    val totalCompletions: Int,
    val archived: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    fun toDomain(): Habit = Habit(
        id = id,
        title = title,
        cue = cue,
        category = category,
        accentKey = accentKey,
        targetDays = targetDaysCsv
            .split(',')
            .map { it.trim() }
            .filter { it in WeekdayCode.allCodes }
            .ifEmpty { WeekdayCode.allCodes },
        reminderEnabled = reminderEnabled,
        reminderHour = reminderHour.toLong(),
        reminderMinute = reminderMinute.toLong(),
        completedDates = completedDatesCsv
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() },
        bestStreak = bestStreak.toLong(),
        totalCompletions = totalCompletions.toLong(),
        archived = archived,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )
}

fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    title = title,
    cue = cue,
    category = category,
    accentKey = accentKey,
    targetDaysCsv = targetDays.joinToString(","),
    reminderEnabled = reminderEnabled,
    reminderHour = reminderHourInt,
    reminderMinute = reminderMinuteInt,
    completedDatesCsv = completedDates.distinct().sorted().joinToString(","),
    bestStreak = bestStreak.toInt().coerceAtLeast(0),
    totalCompletions = totalCompletions.toInt().coerceAtLeast(0),
    archived = archived,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
)
