package com.example

import com.example.data.DayCheckInEntity
import com.example.data.SavingsJarEntity
import com.example.data.StreakFreezeEntity
import com.example.domain.CalendarDate
import com.example.domain.CalendarMath
import com.example.domain.ChallengeCalculator
import com.example.domain.ChallengeMode
import com.example.domain.DayStatus
import com.example.domain.MatchCandidate
import com.example.domain.MatchStrategy
import com.example.domain.SaverRank
import com.example.domain.SmartMatcher
import com.example.domain.formatPeso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeCalculatorTest {

    @Test
    fun `365 day ramp totals exactly 66795 pesos`() {
        assertEquals(365, CalendarMath.daysInYear(2027))
        assertEquals(1.0, ChallengeCalculator.targetAmountForDay(1, 1.0), 0.001)
        assertEquals(2.0, ChallengeCalculator.targetAmountForDay(2, 1.0), 0.001)
        assertEquals(32.0, ChallengeCalculator.targetAmountForDay(CalendarMath.dayOfYear(2027, 2, 1), 1.0), 0.001)
        assertEquals(365.0, ChallengeCalculator.targetAmountForDay(365, 1.0), 0.001)
        assertEquals(66795.0, ChallengeCalculator.totalChallengeTarget(2027, 1.0), 0.001)
    }

    @Test
    fun `reverse mode starts at 365 and ends at 1`() {
        assertEquals(365.0, ChallengeCalculator.targetAmountForDay(1, 1.0, 2027, ChallengeMode.REVERSE), 0.001)
        assertEquals(1.0, ChallengeCalculator.targetAmountForDay(365, 1.0, 2027, ChallengeMode.REVERSE), 0.001)
    }

    @Test
    fun `leap year ramp totals 67161 pesos`() {
        assertTrue(CalendarMath.isLeapYear(2028))
        assertEquals(366, CalendarMath.daysInYear(2028))
        assertEquals(67161.0, ChallengeCalculator.totalChallengeTarget(2028, 1.0), 0.001)
        assertEquals(29, CalendarMath.daysInMonth(2028, 2))
    }

    @Test
    fun `january target total equals 496 pesos`() {
        assertEquals(496.0, ChallengeCalculator.monthTargetTotal(2027, 1, 1.0), 0.001)
    }

    @Test
    fun `streak freeze bridges missed day without inflating saved count`() {
        val jar = SavingsJarEntity(id = 1L, name = "2027", year = 2027, multiplier = 1.0)
        // Saved days 1, 2, 4, 5. Day 3 is frozen!
        val savedDays = listOf(1, 2, 4, 5).map { doy ->
            DayCheckInEntity(jarId = 1L, dayOfYear = doy, targetAmount = doy.toDouble(), savedAmount = doy.toDouble())
        }
        val freezes = listOf(StreakFreezeEntity(jarId = 1L, dayOfYear = 3))
        val today = CalendarDate(2027, 1, 5)
        val analytics = ChallengeCalculator.buildAnalytics(jar, savedDays, freezes, today)

        // Streak bridges across frozen day 3 -> 4 actual saved days!
        assertEquals(4, analytics.currentStreak)
        assertEquals(4, analytics.longestStreak)
        assertTrue(analytics.catchUpPlan.missedDays.isEmpty())
        assertEquals(0, analytics.freezeStatus.availableTokens) // 1 starter earned, 1 used
    }

    @Test
    fun `saver rank progresses from newbie through elite and legend`() {
        assertEquals(SaverRank.NEWBIE, SaverRank.forSavedDays(0, 365))
        assertEquals(SaverRank.NEWBIE, SaverRank.forSavedDays(6, 365))
        assertEquals(SaverRank.STARTER, SaverRank.forSavedDays(7, 365))
        assertEquals(SaverRank.STEADY, SaverRank.forSavedDays(30, 365))
        assertEquals(SaverRank.PRO, SaverRank.forSavedDays(90, 365))
        assertEquals(SaverRank.ELITE, SaverRank.forSavedDays(180, 365))
        assertEquals(SaverRank.MASTER, SaverRank.forSavedDays(300, 365))
        assertEquals(SaverRank.LEGEND, SaverRank.forSavedDays(365, 365))
    }

    @Test
    fun `smart matcher selects highest and most days accurately`() {
        val candidates = listOf(
            MatchCandidate(1, CalendarDate(2027, 1, 1), 100.0, isMissed = true),
            MatchCandidate(2, CalendarDate(2027, 1, 2), 200.0, isMissed = false),
            MatchCandidate(3, CalendarDate(2027, 1, 3), 300.0, isMissed = false),
            MatchCandidate(4, CalendarDate(2027, 1, 4), 50.0, isMissed = false)
        )
        val highest = SmartMatcher.findBestMatch(350.0, candidates, MatchStrategy.HIGHEST_FIRST)
        assertEquals(listOf(3, 4), highest.matched.map { it.dayOfYear })
        assertEquals(350.0, highest.totalMatched, 0.001)
        assertEquals(0.0, highest.leftover, 0.001)

        val most = SmartMatcher.findBestMatch(350.0, candidates, MatchStrategy.MOST_DAYS)
        assertEquals(listOf(1, 2, 4), most.matched.map { it.dayOfYear })
        assertEquals(350.0, most.totalMatched, 0.001)
    }

    @Test
    fun `month grid marks statuses including frozen`() {
        val jar = SavingsJarEntity(id = 1L, name = "2027", year = 2027, multiplier = 1.0)
        val checkIns = mapOf(
            1 to DayCheckInEntity(jarId = 1L, dayOfYear = 1, targetAmount = 1.0, savedAmount = 1.0)
        )
        val today = CalendarDate(2027, 1, 4)
        val grid = ChallengeCalculator.buildMonthGrid(jar, 1, checkIns, setOf(2), today)

        assertEquals(DayStatus.SAVED, grid[0].status)
        assertEquals(DayStatus.FROZEN, grid[1].status)
        assertEquals(DayStatus.MISSED, grid[2].status)
        assertEquals(DayStatus.TODAY, grid[3].status)
        assertEquals(DayStatus.UPCOMING, grid[4].status)
    }

    @Test
    fun `peso formatting displays clean integers and commas`() {
        assertEquals("₱1", formatPeso(1.0))
        assertEquals("₱66,795", formatPeso(66795.0))
        assertEquals("₱12.50", formatPeso(12.5))
    }

    @Test
    fun `streak and catch up plan compute accurately`() {
        val jar = SavingsJarEntity(id = 1L, name = "2027", year = 2027, multiplier = 1.0)
        val savedDays = listOf(1, 2, 5, 6, 7, 8, 9).map { doy ->
            DayCheckInEntity(jarId = 1L, dayOfYear = doy, targetAmount = doy.toDouble(), savedAmount = doy.toDouble())
        }
        val today = CalendarDate(2027, 1, 10)
        val analytics = ChallengeCalculator.buildAnalytics(jar, savedDays, emptyList(), today)

        assertEquals(5, analytics.currentStreak)
        assertEquals(5, analytics.longestStreak)
        assertEquals(listOf(3, 4), analytics.catchUpPlan.missedDays.map { it.dayOfYear })
        assertEquals(7.0, analytics.catchUpPlan.totalMissedAmount, 0.001)
        assertEquals(1.0, analytics.catchUpPlan.spreadSevenDayExtra, 0.001)
        assertEquals(38.0, analytics.savedTotal, 0.001)
        assertFalse(analytics.isTodaySaved)
        assertEquals(10.0, analytics.todayTargetAmount, 0.001)
    }

    @Test
    fun `custom goal generator sums exactly to target across durations`() {
        val cases = listOf(
            30 to 10_000.0,
            60 to 15_000.0,
            90 to 25_000.0,
            180 to 30_000.0,
            365 to 50_000.0
        )
        for ((days, target) in cases) {
            val amounts = (1..days).map { ChallengeCalculator.customGoalDayAmount(it, days, target) }
            assertEquals("Exact sum for $days days / $target", target, amounts.sum(), 0.001)
            assertTrue("First day should be positive", amounts.first() >= 1.0)
            assertTrue("Ramp should escalate", amounts.last() > amounts.first())
        }
    }

    @Test
    fun `custom goal analytics and month grid respect custom duration`() {
        val jar = SavingsJarEntity(
            id = 2L,
            name = "New Phone",
            year = 2027,
            multiplier = 1.0,
            challengeMode = ChallengeMode.CUSTOM_GOAL.name,
            customTargetAmount = 10_000.0,
            customDurationDays = 30
        )
        val today = CalendarDate(2027, 1, 15)
        val analytics = ChallengeCalculator.buildAnalytics(jar, emptyList(), emptyList(), today)

        assertEquals(30, analytics.totalDaysInYear)
        assertEquals(10_000.0, analytics.targetTotal, 0.001)
        assertEquals(14, analytics.catchUpPlan.missedDays.size)

        val janGrid = ChallengeCalculator.buildMonthGrid(jar, 1, emptyMap(), emptySet(), today)
        assertEquals(DayStatus.MISSED, janGrid[0].status)
        assertEquals(DayStatus.TODAY, janGrid[14].status)
        assertEquals(DayStatus.UPCOMING, janGrid[29].status)
        // Day 31 exceeds the 30-day custom duration
        assertEquals(DayStatus.UPCOMING, janGrid[30].status)
        assertEquals(0.0, janGrid[30].targetAmount, 0.001)
    }
}
