package ru.peabdulkin.deathinpoverty.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import ru.peabdulkin.deathinpoverty.MainActivity
import ru.peabdulkin.deathinpoverty.domain.model.Alarm
import ru.peabdulkin.deathinpoverty.ui.ringing.AlarmRingingActivity

class AlarmScheduler(
    private val context: Context,
    private val alarmTimeCalculator: AlarmTimeCalculator,
) : AlarmScheduling {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    override fun schedule(alarm: Alarm) {
        if (!alarm.enabled) {
            cancel(alarm.id)
            return
        }

        cancel(alarm.id)
        val triggerAtMillis = alarmTimeCalculator.getNextTriggerAtMillis(alarm)
        val operation = createPendingIntent(alarm)
        val showAppIntent = PendingIntent.getActivity(
            context,
            alarm.id.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAtMillis, showAppIntent),
            operation,
        )
    }

    override fun cancel(alarmId: Long) {
        val pendingIntent = PendingIntent.getActivity(
            context,
            alarmId.toInt(),
            Intent(context, AlarmRingingActivity::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        val legacyPendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )

        pendingIntent?.let { alarmManager.cancel(it) }
        legacyPendingIntent?.let { alarmManager.cancel(it) }
    }

    private fun createPendingIntent(alarm: Alarm): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            Intent(context, AlarmReceiver::class.java).apply {
                putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.id)
                putExtra(AlarmReceiver.EXTRA_ALARM_TIME, alarm.formattedTime())
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
