package ru.peabdulkin.deathinpoverty.ui.navigation

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.peabdulkin.deathinpoverty.alarm.AlarmReceiver
import ru.peabdulkin.deathinpoverty.data.AppContainer
import ru.peabdulkin.deathinpoverty.ui.alarm_edit.AlarmEditScreenRoute
import ru.peabdulkin.deathinpoverty.ui.alarm_list.AlarmListScreenRoute
import ru.peabdulkin.deathinpoverty.ui.ringing.AlarmRingingActivity

@Composable
fun AlarmNavGraph(
    appContainer: AppContainer,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val context = LocalContext.current

    NavHost(
        navController = navController,
        startDestination = AppRoutes.ALARM_LIST,
        modifier = modifier,
    ) {
        composable(AppRoutes.ALARM_LIST) {
            AlarmListScreenRoute(
                appContainer = appContainer,
                onCreateAlarm = { navController.navigate(AppRoutes.editAlarmRoute()) },
                onEditAlarm = { alarmId -> navController.navigate(AppRoutes.editAlarmRoute(alarmId)) },
                onPreviewAlarm = {
                    context.startActivity(
                        Intent(context, AlarmRingingActivity::class.java).apply {
                            putExtra(AlarmReceiver.EXTRA_PREVIEW, true)
                            putExtra(AlarmReceiver.EXTRA_ALARM_TIME, "07:00")
                        },
                    )
                },
            )
        }

        composable(
            route = "${AppRoutes.ALARM_EDIT}/{${AppRoutes.ALARM_ID_ARG}}",
            arguments = listOf(
                navArgument(AppRoutes.ALARM_ID_ARG) { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val rawAlarmId = backStackEntry.arguments?.getLong(AppRoutes.ALARM_ID_ARG)
            val alarmId = rawAlarmId?.takeIf { it != AppRoutes.NEW_ALARM_ID }
            AlarmEditScreenRoute(
                appContainer = appContainer,
                alarmId = alarmId,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
