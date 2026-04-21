package ru.peabdulkin.deathinpoverty.alarm

import ru.peabdulkin.deathinpoverty.domain.model.Alarm
import java.time.LocalTime
import java.time.ZonedDateTime

class AlarmTimeCalculator {
    fun getNextTriggerAtMillis(
        alarm: Alarm,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Long {
        val alarmTime = LocalTime.of(alarm.hour, alarm.minute)

        return if (alarm.isRepeating) {
            findNextRepeatingTrigger(alarm, alarmTime, now)
        } else {
            findNextSingleTrigger(alarmTime, now)
        }.toInstant().toEpochMilli()
    }

    private fun findNextSingleTrigger(
        alarmTime: LocalTime,
        now: ZonedDateTime,
    ): ZonedDateTime {
        val todayCandidate = now.toLocalDate().atTime(alarmTime).atZone(now.zone)
        return if (todayCandidate.isAfter(now)) {
            todayCandidate
        } else {
            todayCandidate.plusDays(1)
        }
    }

    private fun findNextRepeatingTrigger(
        alarm: Alarm,
        alarmTime: LocalTime,
        now: ZonedDateTime,
    ): ZonedDateTime {
        for (daysAhead in 0..7) {
            val candidateDate = now.toLocalDate().plusDays(daysAhead.toLong())
            val candidateDateTime = candidateDate.atTime(alarmTime).atZone(now.zone)
            if (alarm.repeatsOn(candidateDate.dayOfWeek) && candidateDateTime.isAfter(now)) {
                return candidateDateTime
            }
        }

        return now.plusDays(1).with(alarmTime)
    }
}
