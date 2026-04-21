package ru.peabdulkin.deathinpoverty.ui.navigation

object AppRoutes {
    const val ALARM_LIST = "alarm_list"
    const val ALARM_EDIT = "alarm_edit"
    const val ALARM_ID_ARG = "alarmId"
    const val NEW_ALARM_ID = -1L

    fun editAlarmRoute(alarmId: Long? = null): String {
        val targetId = alarmId ?: NEW_ALARM_ID
        return "$ALARM_EDIT/$targetId"
    }
}
