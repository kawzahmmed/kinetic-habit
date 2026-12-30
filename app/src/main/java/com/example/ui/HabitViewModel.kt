package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Habit
import com.example.data.HabitCategory
import com.example.data.HabitDateUtils
import com.example.data.HabitDraft
import com.example.data.HabitRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface HabitEvent {
    data class Message(val text: String) : HabitEvent
    data class StreakUpdated(val habitTitle: String, val streak: Int, val completed: Boolean) : HabitEvent
    data object HabitDeleted : HabitEvent
}

class HabitViewModel(
    private val repository: HabitRepository,
) : ViewModel() {

    val habitsState: StateFlow<UiState<List<Habit>>> = repository.observeHabits()
        .map<List<Habit>, UiState<List<Habit>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local habits", error)
            emit(UiState.Error(error.message ?: "Unable to read local habits."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val _selectedCategory = MutableStateFlow<HabitCategory?>(null)
    val selectedCategory: StateFlow<HabitCategory?> = _selectedCategory.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _events = MutableSharedFlow<HabitEvent>()
    val events: SharedFlow<HabitEvent> = _events.asSharedFlow()

    fun selectCategory(category: HabitCategory?) {
        _selectedCategory.value = category
    }

    fun toggleHabitToday(habit: Habit) {
        val today = HabitDateUtils.todayKey()
        toggleHabitOnDate(habit, today, emitStreakFeedback = true)
    }

    fun toggleHabitOnDate(habit: Habit, dateKey: String, emitStreakFeedback: Boolean = false) {
        val wasDone = habit.isCompletedOn(dateKey)
        viewModelScope.launch {
            repository.toggleCompletionOnDate(habit, dateKey)
                .onSuccess { newStreak ->
                    if (emitStreakFeedback) {
                        _events.emit(
                            HabitEvent.StreakUpdated(
                                habitTitle = habit.title,
                                streak = newStreak,
                                completed = !wasDone,
                            )
                        )
                    }
                }
                .onFailure { error ->
                    _events.emit(HabitEvent.Message(error.localizedMessage ?: "Couldn't update check-in."))
                }
        }
    }

    fun createHabit(draft: HabitDraft, onComplete: () -> Unit) {
        if (_isSaving.value) return
        _isSaving.value = true
        viewModelScope.launch {
            repository.createHabit(draft)
                .onSuccess {
                    _events.emit(HabitEvent.Message("Created \"${it.title}\""))
                    onComplete()
                }
                .onFailure { error ->
                    _events.emit(HabitEvent.Message(error.localizedMessage ?: "Couldn't save habit."))
                }
            _isSaving.value = false
        }
    }

    fun updateHabit(habitId: String, draft: HabitDraft, onComplete: () -> Unit) {
        if (_isSaving.value) return
        _isSaving.value = true
        viewModelScope.launch {
            repository.updateHabitDetails(habitId, draft)
                .onSuccess {
                    _events.emit(HabitEvent.Message("Habit updated"))
                    onComplete()
                }
                .onFailure { error ->
                    _events.emit(HabitEvent.Message(error.localizedMessage ?: "Couldn't update habit."))
                }
            _isSaving.value = false
        }
    }

    fun updateReminder(habitId: String, enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.updateReminder(habitId, enabled, hour, minute)
                .onFailure { error ->
                    _events.emit(HabitEvent.Message(error.localizedMessage ?: "Couldn't update reminder."))
                }
        }
    }

    fun deleteHabit(habitId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
                .onSuccess {
                    _events.emit(HabitEvent.HabitDeleted)
                    onDeleted()
                }
                .onFailure { error ->
                    _events.emit(HabitEvent.Message(error.localizedMessage ?: "Couldn't delete habit."))
                }
        }
    }

    fun clearAllLocalData(onCleared: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteAllHabits()
                .onSuccess {
                    _events.emit(HabitEvent.Message("All local data cleared"))
                    onCleared()
                }
                .onFailure { error ->
                    _events.emit(HabitEvent.Message(error.localizedMessage ?: "Couldn't clear data."))
                }
        }
    }

    suspend fun generateBackupJson(): Result<String> = repository.exportBackupJson()

    fun restoreFromBackupJson(rawJson: String) {
        viewModelScope.launch {
            repository.importBackupJson(rawJson)
                .onSuccess { count ->
                    _events.emit(
                        HabitEvent.Message(
                            if (count == 1) "Restored 1 habit from backup"
                            else "Restored $count habits from backup"
                        )
                    )
                }
                .onFailure { error ->
                    _events.emit(
                        HabitEvent.Message(
                            "Invalid backup file: ${error.localizedMessage ?: "unable to parse"}"
                        )
                    )
                }
        }
    }

    private companion object {
        const val TAG = "HabitVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
