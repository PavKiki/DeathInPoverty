package ru.peabdulkin.deathinpoverty.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.peabdulkin.deathinpoverty.data.AppContainer
import ru.peabdulkin.deathinpoverty.ui.navigation.AlarmNavGraph

@Composable
fun AlarmApp(
    appContainer: AppContainer,
    modifier: Modifier = Modifier,
) {
    AlarmNavGraph(
        appContainer = appContainer,
        modifier = modifier,
    )
}
