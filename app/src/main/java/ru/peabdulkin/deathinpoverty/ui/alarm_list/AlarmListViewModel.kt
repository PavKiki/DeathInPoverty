package ru.peabdulkin.deathinpoverty.ui.alarm_list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.peabdulkin.deathinpoverty.alarm.AlarmCoordinator
import ru.peabdulkin.deathinpoverty.data.AppContainer
import ru.peabdulkin.deathinpoverty.data.repository.AlarmRepository
import ru.peabdulkin.deathinpoverty.domain.model.Alarm

class AlarmListViewModel(
    private val alarmRepository: AlarmRepository,
    private val alarmCoordinator: AlarmCoordinator,
) : ViewModel() {
    val alarms: StateFlow<List<Alarm>> = alarmRepository.observeAlarms()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun onAlarmEnabledChanged(alarmId: Long, enabled: Boolean) {
        viewModelScope.launch {
            alarmCoordinator.setAlarmEnabled(alarmId, enabled)
        }
    }

    companion object {
        fun factory(appContainer: AppContainer): ViewModelProvider.Factory {
            return viewModelFactory {
                initializer {
                    AlarmListViewModel(
                        alarmRepository = appContainer.alarmRepository,
                        alarmCoordinator = appContainer.alarmCoordinator,
                    )
                }
            }
        }
    }
}
