package ru.peabdulkin.deathinpoverty.ui.ringing

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.peabdulkin.deathinpoverty.R
import ru.peabdulkin.deathinpoverty.alarm.AlarmPlayer
import ru.peabdulkin.deathinpoverty.alarm.AlarmReceiver
import ru.peabdulkin.deathinpoverty.alarm.AlarmRingingService
import ru.peabdulkin.deathinpoverty.appContainer
import ru.peabdulkin.deathinpoverty.ui.theme.DeathInPovertyTheme

class AlarmRingingActivity : ComponentActivity() {
    private var startedFromAlarm = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        showOverLockScreen()
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = Unit
            },
        )

        val isPreview = intent.getBooleanExtra(AlarmReceiver.EXTRA_PREVIEW, false)
        val alarmId = intent.getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, -1L)
        if (!isPreview && alarmId == -1L) {
            finish()
            return
        }
        val alarmTime = intent.getStringExtra(AlarmReceiver.EXTRA_ALARM_TIME) ?: "--:--"
        startedFromAlarm = intent.getBooleanExtra(AlarmReceiver.EXTRA_FROM_ALARM, false)

        setContent {
            DeathInPovertyTheme {
                AlarmRingingScreen(
                    alarmTime = alarmTime,
                    onDismiss = {
                        AlarmRingingService.stop(applicationContext)
                        AlarmPlayer.stop()
                        finish()
                    },
                )
            }
        }

        if (isPreview) return

        lifecycleScope.launch {
            val alarm = withContext(Dispatchers.IO) {
                applicationContext.appContainer.alarmRepository.getAlarmById(alarmId)
            }
            if (alarm == null || (!startedFromAlarm && !alarm.enabled)) {
                finish()
                return@launch
            }

            if (!startedFromAlarm) {
                AlarmPlayer.start(applicationContext)
                withContext(Dispatchers.IO) {
                    applicationContext.appContainer.alarmCoordinator.handleAlarmTriggered(alarmId)
                }
            }
        }
    }

    override fun onDestroy() {
        if (!startedFromAlarm) {
            AlarmPlayer.stop()
        }
        super.onDestroy()
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
        )
    }
}

@Preview
@Composable
private fun AlarmRingingScreen(
    alarmTime: String,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101113)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LionAvatar()

            Column(
                modifier = Modifier.padding(top = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "смерть в нищете",
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            Row(
                modifier = Modifier.padding(top = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StopAlarmButton(onClick = onDismiss)
                StopAlarmButton(onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun LionAvatar() {
    Image(
        painter = painterResource(R.drawable.lion),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(172.dp)
            .clip(CircleShape)
            .border(5.dp, Color(0xFF24272C), CircleShape),
    )
}

@Composable
private fun StopAlarmButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF22C36A),
            contentColor = Color.White,
        ),
        modifier = Modifier.size(104.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.accept_call_icon),
            contentDescription = null,
            modifier = Modifier.size(42.dp),
        )
    }
}
