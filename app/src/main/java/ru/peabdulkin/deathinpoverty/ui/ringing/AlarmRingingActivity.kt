package ru.peabdulkin.deathinpoverty.ui.ringing

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.peabdulkin.deathinpoverty.alarm.AlarmPlayer
import ru.peabdulkin.deathinpoverty.alarm.AlarmReceiver
import ru.peabdulkin.deathinpoverty.ui.theme.DeathInPovertyTheme

class AlarmRingingActivity : ComponentActivity() {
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

        val alarmTime = intent.getStringExtra(AlarmReceiver.EXTRA_ALARM_TIME) ?: "--:--"

        setContent {
            DeathInPovertyTheme {
                AlarmRingingScreen(
                    alarmTime = alarmTime,
                    onDismiss = {
                        AlarmPlayer.stop()
                        finish()
                    },
                )
            }
        }
    }

    override fun onDestroy() {
        AlarmPlayer.stop()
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

@Composable
private fun AlarmRingingScreen(
    alarmTime: String,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF081B33),
                        Color(0xFF11355B),
                        Color(0xFF1F5A7A),
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Подъём",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = alarmTime,
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }

            AlarmIllustration()

            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                colors = ButtonDefaults.textButtonColors(
                    containerColor = Color(0xFFFFB347),
                    contentColor = Color(0xFF12263F),
                ),
                modifier = Modifier.size(150.dp),
            ) {
                Text(
                    text = "Стоп",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun AlarmIllustration() {
    Canvas(
        modifier = Modifier.size(260.dp),
    ) {
        val center = center
        val faceRadius = size.minDimension * 0.28f

        drawCircle(
            color = Color(0x33FFFFFF),
            radius = size.minDimension * 0.48f,
            center = center,
        )
        drawCircle(
            color = Color.White,
            radius = faceRadius,
            center = center,
        )
        drawCircle(
            color = Color(0xFF1B4B72),
            radius = faceRadius,
            center = center,
            style = Stroke(width = 16f),
        )

        drawArc(
            color = Color(0xFFFFB347),
            startAngle = 205f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(center.x - faceRadius * 1.15f, center.y - faceRadius * 1.6f),
            size = Size(faceRadius * 0.9f, faceRadius * 0.7f),
            style = Stroke(width = 18f, cap = StrokeCap.Round),
        )
        drawArc(
            color = Color(0xFFFFB347),
            startAngle = -80f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(center.x + faceRadius * 0.25f, center.y - faceRadius * 1.6f),
            size = Size(faceRadius * 0.9f, faceRadius * 0.7f),
            style = Stroke(width = 18f, cap = StrokeCap.Round),
        )

        drawLine(
            color = Color(0xFF1B4B72),
            start = center,
            end = Offset(center.x, center.y - faceRadius * 0.55f),
            strokeWidth = 12f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color(0xFF1B4B72),
            start = center,
            end = Offset(center.x + faceRadius * 0.48f, center.y),
            strokeWidth = 12f,
            cap = StrokeCap.Round,
        )

        drawCircle(
            color = Color(0xFFFFB347),
            radius = 12f,
            center = center,
        )

        drawLine(
            color = Color.White,
            start = Offset(center.x - faceRadius * 0.55f, center.y + faceRadius * 1.1f),
            end = Offset(center.x - faceRadius * 0.2f, center.y + faceRadius * 0.75f),
            strokeWidth = 18f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White,
            start = Offset(center.x + faceRadius * 0.55f, center.y + faceRadius * 1.1f),
            end = Offset(center.x + faceRadius * 0.2f, center.y + faceRadius * 0.75f),
            strokeWidth = 18f,
            cap = StrokeCap.Round,
        )
    }
}
