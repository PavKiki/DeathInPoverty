package ru.peabdulkin.deathinpoverty.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.peabdulkin.deathinpoverty.appContainer

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId == -1L) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarm = appContext.appContainer.alarmRepository.getAlarmById(alarmId)
                if (alarm == null || !alarm.enabled) return@launch

                AlarmRingingService.start(appContext, alarm.id, alarm.formattedTime())

                appContext.appContainer.alarmCoordinator.handleAlarmTriggered(alarmId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_FROM_ALARM = "extra_from_alarm"
        const val EXTRA_PREVIEW = "extra_preview"
        const val EXTRA_ALARM_TIME = "extra_alarm_time"
    }
}
