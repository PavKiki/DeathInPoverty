package ru.peabdulkin.deathinpoverty.alarm

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.peabdulkin.deathinpoverty.domain.model.Alarm
import ru.peabdulkin.deathinpoverty.domain.model.WeekDay
import ru.peabdulkin.deathinpoverty.domain.model.toBitMask
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmTimeCalculatorTest {
    private val calculator = AlarmTimeCalculator()
    private val zone = ZoneId.of("Europe/Moscow")

    @Test
    fun oneTimeAlarmUsesTodayWhenTimeIsStillInFuture() {
        val now = dateTime(day = 15, hour = 6, minute = 30)
        val alarm = alarm(hour = 7, minute = 0)

        val nextTrigger = calculator.getNextTriggerAtMillis(alarm, now)

        assertEquals(dateTime(day = 15, hour = 7, minute = 0).toMillis(), nextTrigger)
    }

    @Test
    fun oneTimeAlarmUsesTomorrowWhenTimeAlreadyPassedToday() {
        val now = dateTime(day = 15, hour = 8, minute = 0)
        val alarm = alarm(hour = 7, minute = 0)

        val nextTrigger = calculator.getNextTriggerAtMillis(alarm, now)

        assertEquals(dateTime(day = 16, hour = 7, minute = 0).toMillis(), nextTrigger)
    }

    @Test
    fun oneTimeAlarmUsesTomorrowWhenTimeEqualsNow() {
        val now = dateTime(day = 15, hour = 7, minute = 0)
        val alarm = alarm(hour = 7, minute = 0)

        val nextTrigger = calculator.getNextTriggerAtMillis(alarm, now)

        assertEquals(dateTime(day = 16, hour = 7, minute = 0).toMillis(), nextTrigger)
    }

    @Test
    fun repeatingAlarmUsesTodayWhenSelectedDayAndTimeIsStillInFuture() {
        val now = dateTime(day = 15, hour = 6, minute = 30)
        val alarm = alarm(
            hour = 7,
            minute = 0,
            repeatDays = setOf(WeekDay.MONDAY),
        )

        val nextTrigger = calculator.getNextTriggerAtMillis(alarm, now)

        assertEquals(dateTime(day = 15, hour = 7, minute = 0).toMillis(), nextTrigger)
    }

    @Test
    fun repeatingAlarmSkipsTodayWhenSelectedDayTimeAlreadyPassed() {
        val now = dateTime(day = 15, hour = 8, minute = 0)
        val alarm = alarm(
            hour = 7,
            minute = 0,
            repeatDays = setOf(WeekDay.MONDAY),
        )

        val nextTrigger = calculator.getNextTriggerAtMillis(alarm, now)

        assertEquals(dateTime(day = 22, hour = 7, minute = 0).toMillis(), nextTrigger)
    }

    @Test
    fun repeatingAlarmChoosesNearestSelectedFutureDay() {
        val now = dateTime(day = 15, hour = 8, minute = 0)
        val alarm = alarm(
            hour = 7,
            minute = 0,
            repeatDays = setOf(WeekDay.MONDAY, WeekDay.WEDNESDAY),
        )

        val nextTrigger = calculator.getNextTriggerAtMillis(alarm, now)

        assertEquals(dateTime(day = 17, hour = 7, minute = 0).toMillis(), nextTrigger)
    }

    private fun alarm(
        hour: Int,
        minute: Int,
        repeatDays: Set<WeekDay> = emptySet(),
    ): Alarm {
        return Alarm(
            hour = hour,
            minute = minute,
            repeatDaysMask = repeatDays.toBitMask(),
        )
    }

    private fun dateTime(
        day: Int,
        hour: Int,
        minute: Int,
    ): ZonedDateTime {
        return ZonedDateTime.of(2026, 6, day, hour, minute, 0, 0, zone)
    }

    private fun ZonedDateTime.toMillis(): Long {
        return toInstant().toEpochMilli()
    }
}

