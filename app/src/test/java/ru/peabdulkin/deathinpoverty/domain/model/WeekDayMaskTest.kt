package ru.peabdulkin.deathinpoverty.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WeekDayMaskTest {
    @Test
    fun convertsWeekDaysToBitMaskAndBack() {
        val selectedDays = setOf(WeekDay.MONDAY, WeekDay.THURSDAY, WeekDay.SUNDAY)

        val bitMask = selectedDays.toBitMask()
        val restoredDays = bitMask.toWeekDays()

        assertEquals(selectedDays, restoredDays)
    }
}
