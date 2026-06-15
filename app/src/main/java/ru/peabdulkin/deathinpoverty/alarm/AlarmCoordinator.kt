package ru.peabdulkin.deathinpoverty.alarm

import ru.peabdulkin.deathinpoverty.data.repository.AlarmRepository
import ru.peabdulkin.deathinpoverty.domain.model.Alarm

class AlarmCoordinator(
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduling,
) {
    suspend fun saveAlarm(alarm: Alarm): Alarm {
        val savedAlarm = repository.saveAlarm(alarm)
        if (savedAlarm.enabled) {
            scheduler.schedule(savedAlarm)
        } else {
            scheduler.cancel(savedAlarm.id)
        }
        return savedAlarm
    }

    suspend fun deleteAlarm(alarmId: Long) {
        scheduler.cancel(alarmId)
        repository.deleteAlarm(alarmId)
    }

    suspend fun setAlarmEnabled(alarmId: Long, enabled: Boolean) {
        val alarm = repository.getAlarmById(alarmId) ?: return
        saveAlarm(alarm.copy(enabled = enabled))
    }

    suspend fun handleAlarmTriggered(alarmId: Long) {
        val alarm = repository.getAlarmById(alarmId) ?: return
        if (!alarm.enabled) return

        if (alarm.isRepeating) {
            scheduler.schedule(alarm)
        } else {
            repository.saveAlarm(alarm.copy(enabled = false))
        }
    }

    suspend fun rescheduleEnabledAlarms() {
        repository.getEnabledAlarms().forEach { alarm ->
            scheduler.schedule(alarm)
        }
    }
}
