package com.example.domain

import java.util.Calendar

data class CalendarDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<CalendarDate> {
    override fun compareTo(other: CalendarDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    val dayOfYear: Int
        get() = CalendarMath.dayOfYear(year, month, day)

    val shortLabel: String
        get() = "${CalendarMath.shortMonthName(month)} $day"

    val fullLabel: String
        get() = "${CalendarMath.monthName(month)} $day, $year"

    companion object {
        fun today(): CalendarDate {
            val cal = Calendar.getInstance()
            return CalendarDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

object CalendarMath {
    private val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val shortMonthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    val weekdayHeaders = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }

    fun daysInYear(year: Int): Int = if (isLeapYear(year)) 366 else 365

    fun daysInMonth(year: Int, month: Int): Int {
        return when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }
    }

    fun dayOfYear(year: Int, month: Int, day: Int): Int {
        var total = 0
        for (m in 1 until month) {
            total += daysInMonth(year, m)
        }
        return total + day
    }

    fun fromDayOfYear(year: Int, dayOfYear: Int): CalendarDate {
        var remaining = dayOfYear.coerceIn(1, daysInYear(year))
        var month = 1
        while (month < 12) {
            val dim = daysInMonth(year, month)
            if (remaining <= dim) break
            remaining -= dim
            month++
        }
        return CalendarDate(year = year, month = month, day = remaining)
    }

    /** Returns 0 = Sunday, 1 = Monday, ..., 6 = Saturday using Sakamoto's algorithm. */
    fun dayOfWeek(year: Int, month: Int, day: Int): Int {
        val offsets = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
        val adjustedYear = if (month < 3) year - 1 else year
        return (adjustedYear + adjustedYear / 4 - adjustedYear / 100 + adjustedYear / 400 +
            offsets[month - 1] + day) % 7
    }

    fun monthName(month: Int): String = monthNames.getOrElse(month - 1) { "January" }

    fun shortMonthName(month: Int): String = shortMonthNames.getOrElse(month - 1) { "Jan" }
}
