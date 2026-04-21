package ru.peabdulkin.deathinpoverty

import android.app.Application
import android.content.Context
import ru.peabdulkin.deathinpoverty.data.AppContainer

class DeathInPovertyApplication : Application() {
    val appContainer: AppContainer by lazy {
        AppContainer(this)
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as DeathInPovertyApplication).appContainer
