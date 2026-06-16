package ru.peabdulkin.deathinpoverty.alarm

import android.app.ActivityOptions
import android.app.AlarmManager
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
import android.provider.Settings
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
        openRingingActivityDirectlyIfAllowed(alarmId, alarmTime)
        openRingingActivity(ringingIntent)
        scheduleSystemRingingActivityRetry(alarmId, alarmTime)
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

    private fun openRingingActivityDirectlyIfAllowed(alarmId: Long, alarmTime: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            return
        }

        try {
            startActivity(createRingingActivityIntent(alarmId, alarmTime))
        } catch (exception: RuntimeException) {
            Log.w(TAG, "Could not directly open alarm ringing activity", exception)
        }
    }

    private fun scheduleSystemRingingActivityRetry(alarmId: Long, alarmTime: String) {
        val alarmManager = getSystemService(AlarmManager::class.java)
        val retryIntent = createSystemRetryPendingIntent(alarmId, alarmTime)
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(
                System.currentTimeMillis() + FULL_SCREEN_RETRY_DELAY_MILLIS,
                retryIntent,
            ),
            retryIntent,
        )
    }

    private fun createRingingPendingIntent(alarmId: Long, alarmTime: String): PendingIntent {
        val intent = createRingingActivityIntent(alarmId, alarmTime)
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

    private fun createSystemRetryPendingIntent(alarmId: Long, alarmTime: String): PendingIntent {
        val intent = createRingingActivityIntent(alarmId, alarmTime)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            PendingIntent.getActivity(
                this,
                FULL_SCREEN_RETRY_REQUEST_CODE,
                intent,
                flags,
                createCreatorBackgroundActivityStartOptions().toBundle(),
            )
        } else {
            PendingIntent.getActivity(this, FULL_SCREEN_RETRY_REQUEST_CODE, intent, flags)
        }
    }

    private fun createRingingActivityIntent(alarmId: Long, alarmTime: String): Intent {
        return Intent(this, AlarmRingingActivity::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_ALARM_TIME, alarmTime)
            putExtra(AlarmReceiver.EXTRA_FROM_ALARM, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
    }

    private fun createSenderBackgroundActivityStartOptions(): ActivityOptions {
        return ActivityOptions.makeBasic().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                setPendingIntentBackgroundActivityStartMode(
                    backgroundActivityStartMode(),
                )
            }
        }
    }

    private fun createCreatorBackgroundActivityStartOptions(): ActivityOptions {
        return ActivityOptions.makeBasic().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                setPendingIntentCreatorBackgroundActivityStartMode(
                    backgroundActivityStartMode(),
                )
            }
        }
    }

    private fun backgroundActivityStartMode(): Int {
        return if (Build.VERSION.SDK_INT >= 36) {
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
        } else {
            @Suppress("DEPRECATION")
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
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
        private const val FULL_SCREEN_RETRY_REQUEST_CODE = 20_001
        private const val FULL_SCREEN_RETRY_DELAY_MILLIS = 750L

        fun start(context: Context, alarmId: Long, alarmTime: String) {
            val intent = Intent(context, AlarmRingingService::class.java).apply {
                putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmReceiver.EXTRA_ALARM_TIME, alarmTime)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            val retryIntent = PendingIntent.getActivity(
                context,
                FULL_SCREEN_RETRY_REQUEST_CODE,
                Intent(context, AlarmRingingActivity::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            retryIntent?.let(alarmManager::cancel)
            context.stopService(Intent(context, AlarmRingingService::class.java))
        }
    }
}
