package ru.peabdulkin.deathinpoverty.alarm

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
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
                    val ringingIntent = createRingingPendingIntent(appContext, alarm.id, alarm.formattedTime())
                    trySendRingingIntent(ringingIntent)
                }

                appContext.appContainer.alarmCoordinator.handleAlarmTriggered(alarmId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun trySendRingingIntent(ringingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ringingIntent.send(createBackgroundActivityStartOptions().toBundle())
            } else {
                ringingIntent.send()
            }
        } catch (exception: PendingIntent.CanceledException) {
            Log.w(TAG, "Could not open alarm ringing activity", exception)
        }
    }

    private fun createRingingPendingIntent(
        context: Context,
        alarmId: Long,
        alarmTime: String,
    ): PendingIntent {
        val intent = Intent(context, AlarmRingingActivity::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_TIME, alarmTime)
            putExtra(EXTRA_FROM_ALARM, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            PendingIntent.getActivity(
                context,
                alarmId.toInt(),
                intent,
                flags,
                createCreatorBackgroundActivityStartOptions().toBundle(),
            )
        } else {
            PendingIntent.getActivity(context, alarmId.toInt(), intent, flags)
        }
    }

    private fun createBackgroundActivityStartOptions(): ActivityOptions {
        return ActivityOptions.makeBasic().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                )
            }
        }
    }

    private fun createCreatorBackgroundActivityStartOptions(): ActivityOptions {
        return ActivityOptions.makeBasic().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                setPendingIntentCreatorBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                )
            }
        }
    }

    companion object {
        private const val TAG = "AlarmReceiver"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_FROM_ALARM = "extra_from_alarm"
        const val EXTRA_PREVIEW = "extra_preview"
        const val EXTRA_ALARM_TIME = "extra_alarm_time"
    }
}
