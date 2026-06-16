package ru.peabdulkin.deathinpoverty.alarm

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import ru.peabdulkin.deathinpoverty.R
import ru.peabdulkin.deathinpoverty.ui.ringing.AlarmRingingActivity

class AlarmRingingService : Service() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val alarmId = intent?.getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, -1L) ?: -1L
        if (alarmId == -1L) {
            stopSelf()
            return START_NOT_STICKY
        }

        val alarmTime = intent?.getStringExtra(AlarmReceiver.EXTRA_ALARM_TIME) ?: "--:--"
        val ringingIntent = createRingingPendingIntent(alarmId, alarmTime)
        startForegroundCompat(buildNotification(alarmTime, ringingIntent))
        AlarmPlayer.start(applicationContext)
        openRingingActivity(ringingIntent)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        AlarmPlayer.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(alarmTime: String, ringingIntent: PendingIntent): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Будильник")
            .setContentText(alarmTime)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(ringingIntent, true)
            .setContentIntent(ringingIntent)
            .build()
    }

    private fun openRingingActivity(ringingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ringingIntent.send(createSenderBackgroundActivityStartOptions().toBundle())
            } else {
                ringingIntent.send()
            }
        } catch (exception: PendingIntent.CanceledException) {
            Log.w(TAG, "Could not open alarm ringing activity", exception)
        }
    }

    private fun createRingingPendingIntent(alarmId: Long, alarmTime: String): PendingIntent {
        val intent = Intent(this, AlarmRingingActivity::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_ALARM_TIME, alarmTime)
            putExtra(AlarmReceiver.EXTRA_FROM_ALARM, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            PendingIntent.getActivity(
                this,
                alarmId.toInt(),
                intent,
                flags,
                createCreatorBackgroundActivityStartOptions().toBundle(),
            )
        } else {
            PendingIntent.getActivity(this, alarmId.toInt(), intent, flags)
        }
    }

    private fun createSenderBackgroundActivityStartOptions(): ActivityOptions {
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

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Будильник",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Срабатывание будильника"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "AlarmRingingService"
        private const val CHANNEL_ID = "alarm_ringing"
        private const val NOTIFICATION_ID = 10_001

        fun start(context: Context, alarmId: Long, alarmTime: String) {
            val intent = Intent(context, AlarmRingingService::class.java).apply {
                putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmReceiver.EXTRA_ALARM_TIME, alarmTime)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AlarmRingingService::class.java))
        }
    }
}
