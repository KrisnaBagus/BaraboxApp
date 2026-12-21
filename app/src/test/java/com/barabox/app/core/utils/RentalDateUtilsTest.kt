package com.barabox.app.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RentalDateUtilsTest {

    @Test
    fun calculateReturnDate_1DayRental_returnsSameDay() {
        val start = RentalDate(2026, 12, 12)
        val returnDate = RentalCalendarMath.calculateReturnDate(start, 1)
        assertEquals(RentalDate(2026, 12, 12), returnDate)
    }

    @Test
    fun calculateReturnDate_2DayRental_returnsNextDay() {
        val start = RentalDate(2026, 12, 12)
        val returnDate = RentalCalendarMath.calculateReturnDate(start, 2)
        assertEquals(RentalDate(2026, 12, 13), returnDate)
    }

    @Test
    fun calculateReturnDate_3DayRental_returnsPlusTwoDays() {
        val start = RentalDate(2026, 12, 12)
        val returnDate = RentalCalendarMath.calculateReturnDate(start, 3)
        assertEquals(RentalDate(2026, 12, 14), returnDate)
    }

    @Test
    fun calculateReturnDate_monthAndYearRollover_calculatesAccurately() {
        val start = RentalDate(2026, 12, 30)
        val returnDate = RentalCalendarMath.calculateReturnDate(start, 3)
        assertEquals(RentalDate(2027, 1, 1), returnDate)
    }

    @Test
    fun datesInRentalRange_returnsExactSpan() {
        val start = RentalDate(2026, 12, 12)
        val range = RentalCalendarMath.datesInRentalRange(start, 3)
        assertEquals(
            listOf(
                RentalDate(2026, 12, 12),
                RentalDate(2026, 12, 13),
                RentalDate(2026, 12, 14)
            ),
            range
        )
    }

    @Test
    fun isPastDate_detectsPastDatesCorrectly() {
        val today = RentalDate(2026, 12, 6)
        assertTrue(RentalCalendarMath.isPastDate(RentalDate(2026, 12, 5), today))
        assertFalse(RentalCalendarMath.isPastDate(today, today))
        assertFalse(RentalCalendarMath.isPastDate(RentalDate(2026, 12, 7), today))
    }
}
