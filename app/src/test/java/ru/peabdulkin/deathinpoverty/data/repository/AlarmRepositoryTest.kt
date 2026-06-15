package ru.peabdulkin.deathinpoverty.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.peabdulkin.deathinpoverty.data.local.AlarmDao
import ru.peabdulkin.deathinpoverty.data.local.AlarmEntity
import ru.peabdulkin.deathinpoverty.domain.model.Alarm

class AlarmRepositoryTest {
    private val dao = FakeAlarmDao()
    private val repository = AlarmRepository(dao)

    @Test
    fun saveAlarmInsertsNewAlarmAndReturnsGeneratedId() = runBlocking {
        val savedAlarm = repository.saveAlarm(
            Alarm(
                hour = 7,
                minute = 30,
                enabled = true,
                repeatDaysMask = 3,
                label = "Morning",
            ),
        )

        assertEquals(1L, savedAlarm.id)
        assertEquals(savedAlarm, repository.getAlarmById(1L))
    }

    @Test
    fun saveAlarmUpdatesExistingAlarm() = runBlocking {
        dao.seed(AlarmEntity(id = 5L, hour = 7, minute = 0, enabled = true, repeatDaysMask = 0, label = ""))

        val updatedAlarm = Alarm(id = 5L, hour = 8, minute = 45, enabled = false, repeatDaysMask = 1, label = "Updated")
        val savedAlarm = repository.saveAlarm(updatedAlarm)

        assertEquals(updatedAlarm, savedAlarm)
        assertEquals(updatedAlarm, repository.getAlarmById(5L))
    }

    @Test
    fun observeAlarmsMapsEntitiesToDomainModels() = runBlocking {
        dao.seed(
            AlarmEntity(id = 2L, hour = 8, minute = 15, enabled = true, repeatDaysMask = 0, label = ""),
            AlarmEntity(id = 1L, hour = 7, minute = 0, enabled = false, repeatDaysMask = 2, label = "Work"),
        )

        val alarms = repository.observeAlarms().first()

        assertEquals(
            listOf(
                Alarm(id = 1L, hour = 7, minute = 0, enabled = false, repeatDaysMask = 2, label = "Work"),
                Alarm(id = 2L, hour = 8, minute = 15, enabled = true, repeatDaysMask = 0, label = ""),
            ),
            alarms,
        )
    }

    @Test
    fun getEnabledAlarmsReturnsOnlyEnabledAlarms() = runBlocking {
        dao.seed(
            AlarmEntity(id = 1L, hour = 7, minute = 0, enabled = false, repeatDaysMask = 0, label = ""),
            AlarmEntity(id = 2L, hour = 8, minute = 15, enabled = true, repeatDaysMask = 0, label = ""),
        )

        val alarms = repository.getEnabledAlarms()

        assertEquals(listOf(Alarm(id = 2L, hour = 8, minute = 15, enabled = true)), alarms)
    }

    @Test
    fun deleteAlarmRemovesAlarm() = runBlocking {
        dao.seed(AlarmEntity(id = 1L, hour = 7, minute = 0, enabled = true, repeatDaysMask = 0, label = ""))

        repository.deleteAlarm(1L)

        assertNull(repository.getAlarmById(1L))
    }
}

class FakeAlarmDao : AlarmDao {
    private val alarms = linkedMapOf<Long, AlarmEntity>()
    private val alarmFlow = MutableStateFlow<List<AlarmEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAlarms(): Flow<List<AlarmEntity>> {
        return alarmFlow
    }

    override suspend fun getAlarmById(id: Long): AlarmEntity? {
        return alarms[id]
    }

    override suspend fun getEnabledAlarms(): List<AlarmEntity> {
        return alarms.values.filter { it.enabled }
    }

    override suspend fun insertAlarm(alarm: AlarmEntity): Long {
        val id = nextId++
        alarms[id] = alarm.copy(id = id)
        publish()
        return id
    }

    override suspend fun updateAlarm(alarm: AlarmEntity) {
        alarms[alarm.id] = alarm
        publish()
    }

    override suspend fun deleteAlarmById(id: Long) {
        alarms.remove(id)
        publish()
    }

    fun seed(vararg seededAlarms: AlarmEntity) {
        alarms.clear()
        seededAlarms.forEach { alarm ->
            alarms[alarm.id] = alarm
        }
        nextId = (alarms.keys.maxOrNull() ?: 0L) + 1L
        publish()
    }

    private fun publish() {
        alarmFlow.value = alarms.values.sortedWith(compareBy<AlarmEntity> { it.hour }.thenBy { it.minute }.thenBy { it.id })
    }
}

