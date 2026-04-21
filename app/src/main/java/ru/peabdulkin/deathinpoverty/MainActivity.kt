package ru.peabdulkin.deathinpoverty

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.peabdulkin.deathinpoverty.ui.AlarmApp
import ru.peabdulkin.deathinpoverty.ui.theme.DeathInPovertyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = appContainer

        setContent {
            DeathInPovertyTheme(dynamicColor = false) {
                AlarmApp(appContainer = appContainer)
            }
        }
    }
}
