package ru.peabdulkin.deathinpoverty.domain.model

import java.time.DayOfWeek

enum class WeekDay(
    val bitMask: Int,
    val shortLabel: String,
    val fullLabel: String,
    val javaDayOfWeek: DayOfWeek,
) {
    MONDAY(1 shl 0, "Пн", "Понедельник", DayOfWeek.MONDAY),
    TUESDAY(1 shl 1, "Вт", "Вторник", DayOfWeek.TUESDAY),
    WEDNESDAY(1 shl 2, "Ср", "Среда", DayOfWeek.WEDNESDAY),
    THURSDAY(1 shl 3, "Чт", "Четверг", DayOfWeek.THURSDAY),
    FRIDAY(1 shl 4, "Пт", "Пятница", DayOfWeek.FRIDAY),
    SATURDAY(1 shl 5, "Сб", "Суббота", DayOfWeek.SATURDAY),
    SUNDAY(1 shl 6, "Вс", "Воскресенье", DayOfWeek.SUNDAY),
    ;

    companion object {
        fun fromJava(dayOfWeek: DayOfWeek): WeekDay {
            return entries.first { it.javaDayOfWeek == dayOfWeek }
        }
    }
}

fun Int.toWeekDays(): Set<WeekDay> {
    return WeekDay.entries
        .filterTo(linkedSetOf()) { day -> this and day.bitMask != 0 }
}

fun Set<WeekDay>.toBitMask(): Int {
    return fold(0) { currentMask, day -> currentMask or day.bitMask }
}
