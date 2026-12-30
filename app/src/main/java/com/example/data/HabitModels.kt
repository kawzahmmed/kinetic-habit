package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class HabitCategory(val label: String) {
    MIND("Mind"),
    BODY("Body"),
    FOCUS("Focus"),
    REST("Rest"),
    CRAFT("Craft");

    companion object {
        fun fromRaw(raw: String): HabitCategory =
            entries.firstOrNull { it.name == raw } ?: MIND
    }
}

enum class HabitAccent(val label: String) {
    VERMILION("Vermilion"),
    FOREST("Forest"),
    COBALT("Cobalt"),
    AMBER("Amber"),
    SLATE("Slate");

    companion object {
        fun fromRaw(raw: String): HabitAccent =
            entries.firstOrNull { it.name == raw } ?: VERMILION
    }
}

enum class WeekdayCode(val shortLabel: String, val fullLabel: String, val calendarDay: Int) {
    MON("M", "Monday", Calendar.MONDAY),
    TUE("T", "Tuesday", Calendar.TUESDAY),
    WED("W", "Wednesday", Calendar.WEDNESDAY),
    THU("T", "Thursday", Calendar.THURSDAY),
    FRI("F", "Friday", Calendar.FRIDAY),
    SAT("S", "Saturday", Calendar.SATURDAY),
    SUN("S", "Sunday", Calendar.SUNDAY);

    companion object {
        val allCodes: List<String> = entries.map { it.name }

        fun fromCalendarDay(day: Int): WeekdayCode =
            entries.firstOrNull { it.calendarDay == day } ?: MON

        fun fromDateKey(dateKey: String): WeekdayCode {
            val cal = HabitDateUtils.parseDateKey(dateKey) ?: Calendar.getInstance()
            return fromCalendarDay(cal.get(Calendar.DAY_OF_WEEK))
        }
    }
}

data class Habit(
    val id: String = "",
    val title: String = "",
    val cue: String = "",
    val category: String = HabitCategory.MIND.name,
    val accentKey: String = HabitAccent.VERMILION.name,
    val targetDays: List<String> = WeekdayCode.allCodes,
    val reminderEnabled: Boolean = false,
    val reminderHour: Long = 8L,
    val reminderMinute: Long = 0L,
    val completedDates: List<String> = emptyList(),
    val bestStreak: Long = 0L,
    val totalCompletions: Long = 0L,
    val archived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val categoryEnum: HabitCategory
        get() = HabitCategory.fromRaw(category)

    val accentEnum: HabitAccent
        get() = HabitAccent.fromRaw(accentKey)

    val reminderHourInt: Int
        get() = reminderHour.toInt().coerceIn(0, 23)

    val reminderMinuteInt: Int
        get() = reminderMinute.toInt().coerceIn(0, 59)

    val completedDateSet: Set<String>
        get() = completedDates.toSet()

    fun isCompletedOn(dateKey: String): Boolean = completedDates.contains(dateKey)

    fun isScheduledFor(weekday: WeekdayCode): Boolean = targetDays.contains(weekday.name)

    fun isScheduledOn(dateKey: String): Boolean =
        targetDays.contains(WeekdayCode.fromDateKey(dateKey).name)

    val currentStreak: Int
        get() = HabitStreakCalculator.calculateCurrentStreak(completedDates, targetDays)

    val formattedReminderTime: String
        get() = HabitDateUtils.formatTime24h(reminderHourInt, reminderMinuteInt)
}

object HabitDateUtils {
    private const val DATE_PATTERN = "yyyy-MM-dd"

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return formatCalendar(cal)
    }

    fun formatCalendar(cal: Calendar): String {
        val sdf = SimpleDateFormat(DATE_PATTERN, Locale.US)
        return sdf.format(cal.time)
    }

    fun parseDateKey(dateKey: String): Calendar? {
        return try {
            val sdf = SimpleDateFormat(DATE_PATTERN, Locale.US).apply { isLenient = false }
            val date = sdf.parse(dateKey) ?: return null
            Calendar.getInstance().apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun daysAgoKey(daysAgo: Int, baseMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = baseMillis
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return formatCalendar(cal)
    }

    fun lastNDaysKeys(count: Int, baseMillis: Long = System.currentTimeMillis()): List<String> {
        return (count - 1 downTo 0).map { daysAgoKey(it, baseMillis) }
    }

    fun formatTime24h(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun formatHeaderDate(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("EEEE · MMM d", Locale.US)
        return sdf.format(Date(nowMillis)).uppercase(Locale.US)
    }

    fun formatDayOfMonth(dateKey: String): String {
        val cal = parseDateKey(dateKey) ?: return ""
        return cal.get(Calendar.DAY_OF_MONTH).toString()
    }

    fun greetingForHour(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String {
        return when (hourOfDay) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Quiet night"
        }
    }
}

object HabitStreakCalculator {
    const val MAX_STORED_DATES = 4000

    fun calculateCurrentStreak(
        completedDates: List<String>,
        targetDays: List<String>,
        baseMillis: Long = System.currentTimeMillis(),
    ): Int {
        if (completedDates.isEmpty()) return 0
        val completedSet = completedDates.toSet()
        val scheduledSet = if (targetDays.isEmpty()) WeekdayCode.allCodes.toSet() else targetDays.toSet()

        val cursor = Calendar.getInstance().apply {
            timeInMillis = baseMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val todayKey = HabitDateUtils.formatCalendar(cursor)
        val todayCode = WeekdayCode.fromCalendarDay(cursor.get(Calendar.DAY_OF_WEEK)).name
        val todayDone = completedSet.contains(todayKey)

        var streak = 0
        if (todayDone) {
            streak = 1
        }
        cursor.add(Calendar.DAY_OF_YEAR, -1)

        var safety = 0
        while (safety < MAX_STORED_DATES) {
            val key = HabitDateUtils.formatCalendar(cursor)
            val code = WeekdayCode.fromCalendarDay(cursor.get(Calendar.DAY_OF_WEEK)).name
            val done = completedSet.contains(key)
            val scheduled = scheduledSet.contains(code)

            if (done) {
                streak++
            } else if (scheduled) {
                break
            }
            cursor.add(Calendar.DAY_OF_YEAR, -1)
            safety++
        }

        return if (!todayDone && !scheduledSet.contains(todayCode) && streak == 0) 0 else streak
    }

    fun calculateOverallStreak(
        habits: List<Habit>,
        baseMillis: Long = System.currentTimeMillis(),
    ): Int {
        val activeHabits = habits.filter { !it.archived }
        if (activeHabits.isEmpty()) return 0
        val anyCompletedDates = activeHabits.flatMap { it.completedDates }.toSet()
        if (anyCompletedDates.isEmpty()) return 0

        val cursor = Calendar.getInstance().apply {
            timeInMillis = baseMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        var streak = 0
        val todayKey = HabitDateUtils.formatCalendar(cursor)
        if (anyCompletedDates.contains(todayKey)) {
            streak++
        }
        cursor.add(Calendar.DAY_OF_YEAR, -1)

        var safety = 0
        while (safety < MAX_STORED_DATES) {
            val key = HabitDateUtils.formatCalendar(cursor)
            if (anyCompletedDates.contains(key)) {
                streak++
                cursor.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
            safety++
        }
        return streak
    }

    fun calculateBestStreakEver(habits: List<Habit>): Int =
        habits.filter { !it.archived }
            .maxOfOrNull { maxOf(it.bestStreak.toInt(), it.currentStreak) } ?: 0

    fun calculateThirtyDayRate(
        habits: List<Habit>,
        baseMillis: Long = System.currentTimeMillis(),
    ): Int {
        val active = habits.filter { !it.archived }
        if (active.isEmpty()) return 0
        val days = HabitDateUtils.lastNDaysKeys(30, baseMillis)
        var scheduledCount = 0
        var completedCount = 0
        for (habit in active) {
            val set = habit.completedDateSet
            for (day in days) {
                if (habit.isScheduledOn(day)) {
                    scheduledCount++
                    if (set.contains(day)) completedCount++
                }
            }
        }
        return if (scheduledCount == 0) 0 else ((completedCount * 100f) / scheduledCount).toInt().coerceIn(0, 100)
    }

    fun pruneAndSortDates(dates: Collection<String>): List<String> =
        dates.distinct().sorted().takeLast(MAX_STORED_DATES)

    fun milestoneCaption(streak: Int): String = when {
        streak == 0 -> "Ready for day one."
        streak == 1 -> "First spark lit."
        streak in 2..6 -> "Quiet momentum."
        streak in 7..13 -> "One full week."
        streak in 14..29 -> "Rhythm taking root."
        streak in 30..59 -> "Unbroken cadence."
        streak in 60..99 -> "Built into identity."
        else -> "Mastery in motion."
    }
}
