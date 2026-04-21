package ru.peabdulkin.deathinpoverty

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.peabdulkin.deathinpoverty.alarm.AlarmTimeCalculator
import ru.peabdulkin.deathinpoverty.domain.model.Alarm
import ru.peabdulkin.deathinpoverty.domain.model.WeekDay
import ru.peabdulkin.deathinpoverty.domain.model.toBitMask
import java.time.ZoneId
import java.time.ZonedDateTime

class ExampleUnitTest {
    private val calculator = AlarmTimeCalculator()
    private val zone = ZoneId.of("Europe/Moscow")

    @Test
    fun oneTimeAlarmSchedulesLaterToday() {
        val now = ZonedDateTime.of(2026, 4, 20, 7, 15, 0, 0, zone)
        val alarm = Alarm(hour = 8, minute = 30)

        val expected = ZonedDateTime.of(2026, 4, 20, 8, 30, 0, 0, zone)

        assertEquals(expected.toInstant().toEpochMilli(), calculator.getNextTriggerAtMillis(alarm, now))
    }

    @Test
    fun oneTimeAlarmMovesToTomorrowWhenTimePassed() {
        val now = ZonedDateTime.of(2026, 4, 20, 22, 0, 0, 0, zone)
        val alarm = Alarm(hour = 7, minute = 0)

        val expected = ZonedDateTime.of(2026, 4, 21, 7, 0, 0, 0, zone)

        assertEquals(expected.toInstant().toEpochMilli(), calculator.getNextTriggerAtMillis(alarm, now))
    }

    @Test
    fun repeatingAlarmFindsNextSelectedWeekday() {
        val now = ZonedDateTime.of(2026, 4, 20, 9, 0, 0, 0, zone)
        val alarm = Alarm(
            hour = 8,
            minute = 30,
            repeatDaysMask = setOf(WeekDay.MONDAY, WeekDay.WEDNESDAY).toBitMask(),
        )

        val expected = ZonedDateTime.of(2026, 4, 22, 8, 30, 0, 0, zone)

        assertEquals(expected.toInstant().toEpochMilli(), calculator.getNextTriggerAtMillis(alarm, now))
    }
}
