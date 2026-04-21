package ru.peabdulkin.deathinpoverty.domain.model

import java.time.DayOfWeek

data class Alarm(
    val id: Long = 0L,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val repeatDaysMask: Int = 0,
    val label: String = "",
) {
    val repeatDays: Set<WeekDay>
        get() = repeatDaysMask.toWeekDays()

    val isRepeating: Boolean
        get() = repeatDaysMask != 0

    fun repeatsOn(dayOfWeek: DayOfWeek): Boolean {
        return repeatDays.contains(WeekDay.fromJava(dayOfWeek))
    }

    fun formattedTime(): String {
        return "%02d:%02d".format(hour, minute)
    }

    fun repeatSummary(): String {
        return if (repeatDays.isEmpty()) {
            "Один раз"
        } else {
            repeatDays.joinToString(" ") { it.shortLabel }
        }
    }
}
