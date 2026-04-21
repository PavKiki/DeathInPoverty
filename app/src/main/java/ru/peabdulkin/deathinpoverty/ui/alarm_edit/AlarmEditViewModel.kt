package ru.peabdulkin.deathinpoverty.ui.alarm_edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.peabdulkin.deathinpoverty.alarm.AlarmCoordinator
import ru.peabdulkin.deathinpoverty.data.AppContainer
import ru.peabdulkin.deathinpoverty.data.repository.AlarmRepository
import ru.peabdulkin.deathinpoverty.domain.model.Alarm
import ru.peabdulkin.deathinpoverty.domain.model.WeekDay
import ru.peabdulkin.deathinpoverty.domain.model.toBitMask

data class AlarmEditUiState(
    val alarmId: Long? = null,
    val hour: Int = 7,
    val minute: Int = 0,
    val enabled: Boolean = true,
    val selectedDays: Set<WeekDay> = emptySet(),
    val isLoading: Boolean = true,
    val isExistingAlarm: Boolean = false,
)

sealed interface AlarmEditEvent {
    data object Saved : AlarmEditEvent
    data object Deleted : AlarmEditEvent
}

class AlarmEditViewModel(
    private val alarmId: Long?,
    private val alarmRepository: AlarmRepository,
    private val alarmCoordinator: AlarmCoordinator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AlarmEditUiState())
    val uiState: StateFlow<AlarmEditUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AlarmEditEvent>()
    val events: SharedFlow<AlarmEditEvent> = _events.asSharedFlow()

    init {
        if (alarmId == null) {
            _uiState.update { it.copy(isLoading = false) }
        } else {
            viewModelScope.launch {
                val alarm = alarmRepository.getAlarmById(alarmId)
                _uiState.update {
                    if (alarm == null) {
                        it.copy(isLoading = false)
                    } else {
                        it.copy(
                            alarmId = alarm.id,
                            hour = alarm.hour,
                            minute = alarm.minute,
                            enabled = alarm.enabled,
                            selectedDays = alarm.repeatDays,
                            isLoading = false,
                            isExistingAlarm = true,
                        )
                    }
                }
            }
        }
    }

    fun onTimeChanged(hour: Int, minute: Int) {
        _uiState.update { it.copy(hour = hour, minute = minute) }
    }

    fun onDayClicked(day: WeekDay) {
        _uiState.update { currentState ->
            val updatedDays = currentState.selectedDays.toMutableSet().apply {
                if (contains(day)) remove(day) else add(day)
            }
            currentState.copy(selectedDays = updatedDays)
        }
    }

    fun onEnabledChanged(enabled: Boolean) {
        _uiState.update { it.copy(enabled = enabled) }
    }

    fun saveAlarm() {
        viewModelScope.launch {
            val currentState = _uiState.value
            val alarm = Alarm(
                id = currentState.alarmId ?: 0L,
                hour = currentState.hour,
                minute = currentState.minute,
                enabled = currentState.enabled,
                repeatDaysMask = currentState.selectedDays.toBitMask(),
            )
            alarmCoordinator.saveAlarm(alarm)
            _events.emit(AlarmEditEvent.Saved)
        }
    }

    fun deleteAlarm() {
        val currentAlarmId = _uiState.value.alarmId ?: return
        viewModelScope.launch {
            alarmCoordinator.deleteAlarm(currentAlarmId)
            _events.emit(AlarmEditEvent.Deleted)
        }
    }

    companion object {
        fun factory(
            appContainer: AppContainer,
            alarmId: Long?,
        ): ViewModelProvider.Factory {
            return viewModelFactory {
                initializer {
                    AlarmEditViewModel(
                        alarmId = alarmId,
                        alarmRepository = appContainer.alarmRepository,
                        alarmCoordinator = appContainer.alarmCoordinator,
                    )
                }
            }
        }
    }
}
