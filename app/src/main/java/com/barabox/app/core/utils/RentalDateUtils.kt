package com.barabox.app.core.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Immutable calendar date compatible with Android API 24+ (no java.time desugaring required).
 * [month] is 1-based (1 = January .. 12 = December).
 */
data class RentalDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<RentalDate> {

    override fun compareTo(other: RentalDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toCalendar(): Calendar = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, day)
    }

    fun plusDays(days: Int): RentalDate {
        val cal = toCalendar()
        cal.add(Calendar.DAY_OF_MONTH, days)
        return fromCalendar(cal)
    }

    fun toIsoString(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun formatShort(): String {
        val fmt = SimpleDateFormat("EEE, d MMM yyyy", Locale.US)
        return fmt.format(toCalendar().time)
    }

    fun formatDayMonth(): String {
        val fmt = SimpleDateFormat("d MMM", Locale.US)
        return fmt.format(toCalendar().time)
    }

    companion object {
        fun today(): RentalDate = fromCalendar(Calendar.getInstance())

        fun fromCalendar(calendar: Calendar): RentalDate = RentalDate(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH) + 1,
            day = calendar.get(Calendar.DAY_OF_MONTH)
        )
    }
}

object RentalCalendarMath {
    const val MIN_DURATION_DAYS = 1
    const val MAX_DURATION_DAYS = 7

    /**
     * Calendar-day return date rule:
     * Start date counts as Day 1, so Return Date = Start Date + (durationDays - 1).
     * Example: Dec 12 with 1-day rental -> Dec 12; 2-day -> Dec 13; 3-day -> Dec 14.
     */
    fun calculateReturnDate(startDate: RentalDate, durationDays: Int): RentalDate {
        val safeDuration = durationDays.coerceAtLeast(MIN_DURATION_DAYS)
        return startDate.plusDays(safeDuration - 1)
    }

    /**
     * Returns every calendar date occupied by a rental starting on [startDate] for [durationDays].
     */
    fun datesInRentalRange(startDate: RentalDate, durationDays: Int): List<RentalDate> {
        val safeDuration = durationDays.coerceAtLeast(MIN_DURATION_DAYS)
        return (0 until safeDuration).map { offset -> startDate.plusDays(offset) }
    }

    fun isPastDate(date: RentalDate, today: RentalDate = RentalDate.today()): Boolean = date < today

    fun daysInMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * Returns 0-based Sunday offset (0 = Sun, 1 = Mon .. 6 = Sat) for the 1st of the given month.
     */
    fun firstDayWeekdayOffset(year: Int, month: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun formatMonthYear(year: Int, month: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
    }

    fun shiftMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }
}
