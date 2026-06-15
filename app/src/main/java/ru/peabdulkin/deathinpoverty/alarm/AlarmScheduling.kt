package ru.peabdulkin.deathinpoverty.alarm

import ru.peabdulkin.deathinpoverty.domain.model.Alarm

interface AlarmScheduling {
    fun schedule(alarm: Alarm)

    fun cancel(alarmId: Long)
}

