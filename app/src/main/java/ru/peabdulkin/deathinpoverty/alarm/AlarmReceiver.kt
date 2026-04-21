package ru.peabdulkin.deathinpoverty.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.peabdulkin.deathinpoverty.appContainer
import ru.peabdulkin.deathinpoverty.ui.ringing.AlarmRingingActivity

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

                withContext(Dispatchers.Main) {
                    AlarmPlayer.start(appContext)
                    appContext.startActivity(
                        Intent(appContext, AlarmRingingActivity::class.java).apply {
                            putExtra(EXTRA_ALARM_ID, alarm.id)
                            putExtra(EXTRA_ALARM_TIME, alarm.formattedTime())
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        },
                    )
                }

                appContext.appContainer.alarmCoordinator.handleAlarmTriggered(alarmId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_ALARM_TIME = "extra_alarm_time"
    }
}
