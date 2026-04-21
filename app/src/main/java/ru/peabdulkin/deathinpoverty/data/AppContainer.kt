package ru.peabdulkin.deathinpoverty.data

import android.app.Application
import ru.peabdulkin.deathinpoverty.alarm.AlarmCoordinator
import ru.peabdulkin.deathinpoverty.alarm.AlarmScheduler
import ru.peabdulkin.deathinpoverty.alarm.AlarmTimeCalculator
import ru.peabdulkin.deathinpoverty.data.local.AlarmDatabase
import ru.peabdulkin.deathinpoverty.data.repository.AlarmRepository

class AppContainer(application: Application) {
    private val database by lazy {
        AlarmDatabase.getDatabase(application)
    }

    val alarmRepository: AlarmRepository by lazy {
        AlarmRepository(database.alarmDao())
    }

    private val alarmTimeCalculator by lazy {
        AlarmTimeCalculator()
    }

    val alarmScheduler: AlarmScheduler by lazy {
        AlarmScheduler(application, alarmTimeCalculator)
    }

    val alarmCoordinator: AlarmCoordinator by lazy {
        AlarmCoordinator(alarmRepository, alarmScheduler)
    }
}
