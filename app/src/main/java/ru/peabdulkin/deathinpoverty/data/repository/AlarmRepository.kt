package ru.peabdulkin.deathinpoverty.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.peabdulkin.deathinpoverty.data.local.AlarmDao
import ru.peabdulkin.deathinpoverty.data.local.toDomain
import ru.peabdulkin.deathinpoverty.data.local.toEntity
import ru.peabdulkin.deathinpoverty.domain.model.Alarm

class AlarmRepository(
    private val alarmDao: AlarmDao,
) {
    fun observeAlarms(): Flow<List<Alarm>> {
        return alarmDao.observeAlarms().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun getAlarmById(id: Long): Alarm? {
        return alarmDao.getAlarmById(id)?.toDomain()
    }

    suspend fun getEnabledAlarms(): List<Alarm> {
        return alarmDao.getEnabledAlarms().map { it.toDomain() }
    }

    suspend fun saveAlarm(alarm: Alarm): Alarm {
        return if (alarm.id == 0L) {
            val newId = alarmDao.insertAlarm(alarm.toEntity())
            alarm.copy(id = newId)
        } else {
            alarmDao.updateAlarm(alarm.toEntity())
            alarm
        }
    }

    suspend fun deleteAlarm(alarmId: Long) {
        alarmDao.deleteAlarmById(alarmId)
    }
}
