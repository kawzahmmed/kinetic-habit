package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class HabitDraft(
    val title: String,
    val cue: String,
    val category: HabitCategory,
    val accent: HabitAccent,
    val targetDays: List<String>,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
)

class HabitRepository(private val dao: HabitDao) {

    fun observeHabits(): Flow<List<Habit>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun createHabit(draft: HabitDraft): Result<Habit> {
        return try {
            val cleanTitle = draft.title.trim()
            val cleanCue = draft.cue.trim()
            val cleanDays = draft.targetDays.filter { it in WeekdayCode.allCodes }.distinct()
            require(cleanTitle.length in 1..60) { "Title must be 1 to 60 characters" }
            require(cleanCue.length <= 100) { "Cue must be 100 characters or fewer" }
            require(cleanDays.isNotEmpty()) { "Select at least one day" }

            val now = System.currentTimeMillis()
            val habit = Habit(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                cue = cleanCue,
                category = draft.category.name,
                accentKey = draft.accent.name,
                targetDays = cleanDays,
                reminderEnabled = draft.reminderEnabled,
                reminderHour = draft.reminderHour.coerceIn(0, 23).toLong(),
                reminderMinute = draft.reminderMinute.coerceIn(0, 59).toLong(),
                completedDates = emptyList(),
                bestStreak = 0L,
                totalCompletions = 0L,
                archived = false,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
            dao.upsert(habit.toEntity())
            Result.success(habit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateHabitDetails(habitId: String, draft: HabitDraft): Result<Unit> {
        return try {
            require(habitId.isNotBlank()) { "Habit ID must not be blank" }
            val existing = dao.getById(habitId)
                ?: return Result.failure(IllegalStateException("Habit not found"))
            val cleanTitle = draft.title.trim()
            val cleanCue = draft.cue.trim()
            val cleanDays = draft.targetDays.filter { it in WeekdayCode.allCodes }.distinct()
            require(cleanTitle.length in 1..60) { "Title must be 1 to 60 characters" }
            require(cleanCue.length <= 100) { "Cue must be 100 characters or fewer" }
            require(cleanDays.isNotEmpty()) { "Select at least one day" }

            val updated = existing.copy(
                title = cleanTitle,
                cue = cleanCue,
                category = draft.category.name,
                accentKey = draft.accent.name,
                targetDaysCsv = cleanDays.joinToString(","),
                reminderEnabled = draft.reminderEnabled,
                reminderHour = draft.reminderHour.coerceIn(0, 23),
                reminderMinute = draft.reminderMinute.coerceIn(0, 59),
                updatedAtMillis = System.currentTimeMillis(),
            )
            dao.update(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleCompletionOnDate(habit: Habit, dateKey: String): Result<Int> {
        return try {
            val existing = dao.getById(habit.id)?.toDomain() ?: habit
            val wasDone = existing.isCompletedOn(dateKey)
            val updatedSet = existing.completedDates.toMutableSet()
            val updatedTotal: Int
            if (wasDone) {
                updatedSet.remove(dateKey)
                updatedTotal = (existing.totalCompletions.toInt() - 1).coerceAtLeast(0)
            } else {
                updatedSet.add(dateKey)
                updatedTotal = (existing.totalCompletions.toInt() + 1).coerceAtMost(1_000_000)
            }
            val prunedDates = HabitStreakCalculator.pruneAndSortDates(updatedSet)
            val newStreak = HabitStreakCalculator.calculateCurrentStreak(prunedDates, existing.targetDays)
            val newBest = maxOf(existing.bestStreak.toInt(), newStreak).coerceIn(0, 100_000)

            val updated = existing.copy(
                completedDates = prunedDates,
                bestStreak = newBest.toLong(),
                totalCompletions = updatedTotal.toLong(),
                updatedAtMillis = System.currentTimeMillis(),
            )
            dao.update(updated.toEntity())
            Result.success(newStreak)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateReminder(
        habitId: String,
        enabled: Boolean,
        hour: Int,
        minute: Int,
    ): Result<Unit> {
        return try {
            val existing = dao.getById(habitId)
                ?: return Result.failure(IllegalStateException("Habit not found"))
            dao.update(
                existing.copy(
                    reminderEnabled = enabled,
                    reminderHour = hour.coerceIn(0, 23),
                    reminderMinute = minute.coerceIn(0, 59),
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(habitId: String): Result<Unit> {
        return try {
            dao.deleteById(habitId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAllHabits(): Result<Unit> {
        return try {
            dao.deleteAll()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportBackupJson(): Result<String> {
        return try {
            val habits = dao.getAllOnce().map { it.toDomain() }
            val habitsArray = JSONArray()
            habits.forEach { habit ->
                habitsArray.put(
                    JSONObject().apply {
                        put("id", habit.id)
                        put("title", habit.title)
                        put("cue", habit.cue)
                        put("category", habit.category)
                        put("accentKey", habit.accentKey)
                        put("targetDays", JSONArray(habit.targetDays))
                        put("reminderEnabled", habit.reminderEnabled)
                        put("reminderHour", habit.reminderHourInt)
                        put("reminderMinute", habit.reminderMinuteInt)
                        put("completedDates", JSONArray(habit.completedDates))
                        put("bestStreak", habit.bestStreak.toInt())
                        put("totalCompletions", habit.totalCompletions.toInt())
                        put("archived", habit.archived)
                        put("createdAtMillis", habit.createdAtMillis)
                        put("updatedAtMillis", habit.updatedAtMillis)
                    }
                )
            }
            val root = JSONObject().apply {
                put("app", "Cadence")
                put("version", 1)
                put("exportedAtMillis", System.currentTimeMillis())
                put("habits", habitsArray)
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> {
        return try {
            val root = JSONObject(rawJson)
            val habitsArray = root.getJSONArray("habits")
            val entities = buildList {
                for (i in 0 until habitsArray.length()) {
                    val obj = habitsArray.getJSONObject(i)
                    val title = obj.optString("title", "").trim().take(60)
                    if (title.isEmpty()) continue
                    val targetDays = mutableListOf<String>()
                    val daysArr = obj.optJSONArray("targetDays")
                    if (daysArr != null) {
                        for (j in 0 until daysArr.length()) {
                            val code = daysArr.optString(j)
                            if (code in WeekdayCode.allCodes && code !in targetDays) {
                                targetDays.add(code)
                            }
                        }
                    }
                    if (targetDays.isEmpty()) targetDays.addAll(WeekdayCode.allCodes)

                    val completedDates = mutableListOf<String>()
                    val datesArr = obj.optJSONArray("completedDates")
                    if (datesArr != null) {
                        for (j in 0 until datesArr.length()) {
                            val d = datesArr.optString(j).trim()
                            if (d.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                                completedDates.add(d)
                            }
                        }
                    }
                    val now = System.currentTimeMillis()
                    add(
                        HabitEntity(
                            id = obj.optString("id").takeIf { it.isNotBlank() }
                                ?: UUID.randomUUID().toString(),
                            title = title,
                            cue = obj.optString("cue", "").trim().take(100),
                            category = HabitCategory.fromRaw(obj.optString("category")).name,
                            accentKey = HabitAccent.fromRaw(obj.optString("accentKey")).name,
                            targetDaysCsv = targetDays.joinToString(","),
                            reminderEnabled = obj.optBoolean("reminderEnabled", false),
                            reminderHour = obj.optInt("reminderHour", 8).coerceIn(0, 23),
                            reminderMinute = obj.optInt("reminderMinute", 0).coerceIn(0, 59),
                            completedDatesCsv = HabitStreakCalculator.pruneAndSortDates(completedDates)
                                .joinToString(","),
                            bestStreak = obj.optInt("bestStreak", 0).coerceAtLeast(0),
                            totalCompletions = obj.optInt("totalCompletions", completedDates.size)
                                .coerceAtLeast(0),
                            archived = obj.optBoolean("archived", false),
                            createdAtMillis = obj.optLong("createdAtMillis", now),
                            updatedAtMillis = obj.optLong("updatedAtMillis", now),
                        )
                    )
                }
            }
            dao.upsertAll(entities)
            Result.success(entities.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
