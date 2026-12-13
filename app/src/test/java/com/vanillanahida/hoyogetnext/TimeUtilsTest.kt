package com.vanillanahida.hoyogetnext

import com.vanillanahida.hoyogetnext.core.isSameDay
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TimeUtilsTest {
    private fun at(year: Int, month: Int, day: Int, hour: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, 0, 0)
        }.timeInMillis

    @Test
    fun `same day is true`() {
        assertTrue(isSameDay(at(2026, Calendar.DECEMBER, 14, 1), at(2026, Calendar.DECEMBER, 14, 23)))
    }

    @Test
    fun `different day is false`() {
        assertFalse(isSameDay(at(2026, Calendar.DECEMBER, 14, 23), at(2026, Calendar.DECEMBER, 15, 0)))
    }

    @Test
    fun `zero means never recorded`() {
        assertFalse(isSameDay(0L, System.currentTimeMillis()))
    }
}
