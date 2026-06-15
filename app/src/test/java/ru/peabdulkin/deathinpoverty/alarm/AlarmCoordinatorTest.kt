package ru.peabdulkin.deathinpoverty.alarm

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.peabdulkin.deathinpoverty.data.local.AlarmEntity
import ru.peabdulkin.deathinpoverty.data.repository.AlarmRepository
import ru.peabdulkin.deathinpoverty.data.repository.FakeAlarmDao
import ru.peabdulkin.deathinpoverty.domain.model.Alarm
import ru.peabdulkin.deathinpoverty.domain.model.WeekDay
import ru.peabdulkin.deathinpoverty.domain.model.toBitMask

class AlarmCoordinatorTest {
    private val dao = FakeAlarmDao()
    private val repository = AlarmRepository(dao)
    private val scheduler = FakeAlarmScheduling()
    private val coordinator = AlarmCoordinator(repository, scheduler)

    @Test
    fun saveAlarmSchedulesEnabledAlarmWithGeneratedId() = runBlocking {
        val savedAlarm = coordinator.saveAlarm(Alarm(hour = 7, minute = 0, enabled = true))

        assertEquals(1L, savedAlarm.id)
        assertEquals(listOf(savedAlarm), scheduler.scheduledAlarms)
        assertEquals(emptyList<Long>(), scheduler.cancelledAlarmIds)
        assertEquals(savedAlarm, repository.getAlarmById(1L))
    }

    @Test
    fun saveAlarmCancelsDisabledAlarm() = runBlocking {
        val savedAlarm = coordinator.saveAlarm(Alarm(hour = 7, minute = 0, enabled = false))

        assertEquals(emptyList<Alarm>(), scheduler.scheduledAlarms)
        assertEquals(listOf(savedAlarm.id), scheduler.cancelledAlarmIds)
        assertEquals(savedAlarm, repository.getAlarmById(savedAlarm.id))
    }

    @Test
    fun deleteAlarmCancelsAndDeletesAlarm() = runBlocking {
        dao.seed(AlarmEntity(id = 7L, hour = 7, minute = 0, enabled = true, repeatDaysMask = 0, label = ""))

        coordinator.deleteAlarm(7L)

        assertEquals(listOf(7L), scheduler.cancelledAlarmIds)
        assertEquals(null, repository.getAlarmById(7L))
    }

    @Test
    fun setAlarmEnabledSchedulesAlarmWhenEnabled() = runBlocking {
        dao.seed(AlarmEntity(id = 3L, hour = 7, minute = 0, enabled = false, repeatDaysMask = 0, label = ""))

        coordinator.setAlarmEnabled(alarmId = 3L, enabled = true)

        val expectedAlarm = Alarm(id = 3L, hour = 7, minute = 0, enabled = true)
        assertEquals(listOf(expectedAlarm), scheduler.scheduledAlarms)
        assertEquals(expectedAlarm, repository.getAlarmById(3L))
    }

    @Test
    fun handleAlarmTriggeredDisablesOneTimeAlarm() = runBlocking {
        dao.seed(AlarmEntity(id = 4L, hour = 7, minute = 0, enabled = true, repeatDaysMask = 0, label = ""))

        coordinator.handleAlarmTriggered(4L)

        assertEquals(Alarm(id = 4L, hour = 7, minute = 0, enabled = false), repository.getAlarmById(4L))
        assertEquals(emptyList<Alarm>(), scheduler.scheduledAlarms)
    }

    @Test
    fun handleAlarmTriggeredReschedulesRepeatingAlarm() = runBlocking {
        val repeatDaysMask = setOf(WeekDay.MONDAY).toBitMask()
        dao.seed(AlarmEntity(id = 5L, hour = 7, minute = 0, enabled = true, repeatDaysMask = repeatDaysMask, label = ""))

        coordinator.handleAlarmTriggered(5L)

        val expectedAlarm = Alarm(id = 5L, hour = 7, minute = 0, enabled = true, repeatDaysMask = repeatDaysMask)
        assertEquals(listOf(expectedAlarm), scheduler.scheduledAlarms)
        assertEquals(expectedAlarm, repository.getAlarmById(5L))
    }

    @Test
    fun rescheduleEnabledAlarmsSchedulesOnlyEnabledAlarms() = runBlocking {
        dao.seed(
            AlarmEntity(id = 1L, hour = 7, minute = 0, enabled = true, repeatDaysMask = 0, label = ""),
            AlarmEntity(id = 2L, hour = 8, minute = 0, enabled = false, repeatDaysMask = 0, label = ""),
            AlarmEntity(id = 3L, hour = 9, minute = 0, enabled = true, repeatDaysMask = 0, label = ""),
        )

        coordinator.rescheduleEnabledAlarms()

        assertEquals(
            listOf(
                Alarm(id = 1L, hour = 7, minute = 0, enabled = true),
                Alarm(id = 3L, hour = 9, minute = 0, enabled = true),
            ),
            scheduler.scheduledAlarms,
        )
    }
}

private class FakeAlarmScheduling : AlarmScheduling {
    val scheduledAlarms = mutableListOf<Alarm>()
    val cancelledAlarmIds = mutableListOf<Long>()

    override fun schedule(alarm: Alarm) {
        scheduledAlarms += alarm
    }

    override fun cancel(alarmId: Long) {
        cancelledAlarmIds += alarmId
    }
}
