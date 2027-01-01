package com.example.domain

import com.example.data.DayCheckInEntity
import com.example.data.SavingsJarEntity
import com.example.data.StreakFreezeEntity
import kotlin.math.ceil
import kotlin.math.roundToLong

object ChallengeCalculator {

    const val DAYS_PER_FREEZE_TOKEN = 14

    /**
     * Exact day count for a jar: customDurationDays for CUSTOM_GOAL jars,
     * otherwise the full calendar year (365 or 366).
     */
    fun jarDurationDays(jar: SavingsJarEntity): Int {
        val mode = ChallengeMode.fromKey(jar.challengeMode)
        val yearDays = CalendarMath.daysInYear(jar.year)
        return if (mode == ChallengeMode.CUSTOM_GOAL && jar.customDurationDays > 0) {
            jar.customDurationDays.coerceIn(7, yearDays)
        } else {
            yearDays
        }
    }

    /**
     * Generates a smooth integer-peso escalating ramp whose exact sum equals [targetAmount]
     * across [durationDays]. Ideal for the Custom Target Goal Generator!
     */
    fun customGoalDayAmount(dayIndex: Int, durationDays: Int, targetAmount: Double): Double {
        if (durationDays <= 0 || targetAmount <= 0.0 || dayIndex < 1 || dayIndex > durationDays) return 0.0
        val total = targetAmount.roundToLong().toDouble()
        val triangularSum = durationDays * (durationDays + 1) / 2.0
        val scale = total / triangularSum

        // Base proportional integer amounts using rounded cumulative difference so sum matches total EXACTLY!
        val prevCum = ((dayIndex - 1) * dayIndex / 2.0 * scale).roundToLong()
        val currCum = (dayIndex * (dayIndex + 1) / 2.0 * scale).roundToLong()
        val diff = (currCum - prevCum).coerceAtLeast(1L)
        return if (dayIndex == durationDays) {
            // Compute exact remainder to guarantee sum matches targetAmount
            val sumSoFar = ((durationDays - 1) * durationDays / 2.0 * scale).roundToLong()
            (total - sumSoFar).coerceAtLeast(1.0)
        } else {
            diff.toDouble()
        }
    }

    fun targetAmountForDay(
        dayOfYear: Int,
        multiplier: Double,
        year: Int = 2027,
        mode: ChallengeMode = ChallengeMode.STANDARD,
        customTargetAmount: Double = 0.0,
        customDurationDays: Int = 0
    ): Double {
        val totalDays = CalendarMath.daysInYear(year)
        if (mode == ChallengeMode.CUSTOM_GOAL && customDurationDays > 0 && customTargetAmount > 0.0) {
            if (dayOfYear > customDurationDays) return 0.0
            return customGoalDayAmount(dayOfYear, customDurationDays.coerceIn(7, totalDays), customTargetAmount)
        }
        val clampedDay = dayOfYear.coerceIn(1, totalDays)
        val effectiveNumber = when (mode) {
            ChallengeMode.STANDARD -> clampedDay
            ChallengeMode.REVERSE -> (totalDays - clampedDay + 1)
            ChallengeMode.SHUFFLE -> clampedDay
            ChallengeMode.CUSTOM_GOAL -> clampedDay
        }
        val raw = effectiveNumber * multiplier
        return (raw * 100.0).roundToLong() / 100.0
    }

    fun targetAmountForJarDay(jar: SavingsJarEntity, dayOfYear: Int): Double {
        return targetAmountForDay(
            dayOfYear = dayOfYear,
            multiplier = jar.multiplier,
            year = jar.year,
            mode = ChallengeMode.fromKey(jar.challengeMode),
            customTargetAmount = jar.customTargetAmount,
            customDurationDays = jar.customDurationDays
        )
    }

    fun totalChallengeTarget(
        year: Int,
        multiplier: Double,
        mode: ChallengeMode = ChallengeMode.STANDARD,
        customTargetAmount: Double = 0.0,
        customDurationDays: Int = 0
    ): Double {
        if (mode == ChallengeMode.CUSTOM_GOAL && customTargetAmount > 0.0 && customDurationDays > 0) {
            return customTargetAmount.roundToLong().toDouble()
        }
        val days = CalendarMath.daysInYear(year)
        val baseSum = days * (days + 1) / 2.0
        return (baseSum * multiplier * 100.0).roundToLong() / 100.0
    }

    fun monthTargetTotal(
        year: Int,
        month: Int,
        multiplier: Double,
        mode: ChallengeMode = ChallengeMode.STANDARD,
        customTargetAmount: Double = 0.0,
        customDurationDays: Int = 0
    ): Double {
        var sum = 0.0
        val dim = CalendarMath.daysInMonth(year, month)
        for (d in 1..dim) {
            sum += targetAmountForDay(
                CalendarMath.dayOfYear(year, month, d),
                multiplier,
                year,
                mode,
                customTargetAmount,
                customDurationDays
            )
        }
        return (sum * 100.0).roundToLong() / 100.0
    }

    fun referenceDayOfYear(jar: SavingsJarEntity, today: CalendarDate): Int {
        val duration = jarDurationDays(jar)
        return when {
            jar.year < today.year -> duration
            jar.year > today.year -> 0
            else -> today.dayOfYear.coerceAtMost(duration)
        }
    }

    fun calculateCurrentStreak(
        savedDays: Set<Int>,
        frozenDays: Set<Int>,
        referenceDay: Int,
        maxDayInYear: Int
    ): Int {
        if (savedDays.isEmpty() || referenceDay <= 0) return 0
        val covered = savedDays + frozenDays
        val start = when {
            covered.contains(referenceDay) -> referenceDay
            referenceDay > 1 && covered.contains(referenceDay - 1) -> referenceDay - 1
            else -> return 0
        }
        var streak = 0
        var cursor = start.coerceAtMost(maxDayInYear)
        while (cursor >= 1 && covered.contains(cursor)) {
            if (cursor in savedDays) streak++
            cursor--
        }
        return streak
    }

    fun calculateLongestStreak(
        savedDays: Set<Int>,
        frozenDays: Set<Int>,
        maxDayInYear: Int
    ): Int {
        if (savedDays.isEmpty()) return 0
        val covered = savedDays + frozenDays
        var longest = 0
        var current = 0
        for (day in 1..maxDayInYear) {
            if (covered.contains(day)) {
                if (day in savedDays) current++
                if (current > longest) longest = current
            } else {
                current = 0
            }
        }
        return longest
    }

    fun buildMonthGrid(
        jar: SavingsJarEntity,
        month: Int,
        checkInsByDay: Map<Int, DayCheckInEntity>,
        frozenDays: Set<Int>,
        today: CalendarDate
    ): List<CalendarDayItem> {
        val mode = ChallengeMode.fromKey(jar.challengeMode)
        val duration = jarDurationDays(jar)
        val dim = CalendarMath.daysInMonth(jar.year, month)
        return (1..dim).map { dayOfMonth ->
            val date = CalendarDate(jar.year, month, dayOfMonth)
            val doy = date.dayOfYear
            val checkIn = checkInsByDay[doy]
            val target = targetAmountForJarDay(jar, doy)
            val status = when {
                checkIn != null -> DayStatus.SAVED
                doy in frozenDays -> DayStatus.FROZEN
                doy > duration -> DayStatus.UPCOMING
                date == today -> DayStatus.TODAY
                date < today && mode != ChallengeMode.SHUFFLE -> DayStatus.MISSED
                else -> DayStatus.UPCOMING
            }
            CalendarDayItem(
                date = date,
                dayOfYear = doy,
                targetAmount = target,
                savedAmount = checkIn?.savedAmount,
                note = checkIn?.note.orEmpty(),
                savedAt = checkIn?.savedAt,
                status = status
            )
        }
    }

    fun buildAnalytics(
        jar: SavingsJarEntity,
        checkIns: List<DayCheckInEntity>,
        freezes: List<StreakFreezeEntity> = emptyList(),
        today: CalendarDate
    ): ChallengeAnalytics {
        val mode = ChallengeMode.fromKey(jar.challengeMode)
        val totalDays = jarDurationDays(jar)
        val yearDays = CalendarMath.daysInYear(jar.year)
        val checkInsByDay = checkIns.associateBy { it.dayOfYear }
        val savedDaySet = checkInsByDay.keys
        val frozenDaySet = freezes.map { it.dayOfYear }.filter { it !in savedDaySet }.toSet()

        val targetTotal = totalChallengeTarget(
            year = jar.year,
            multiplier = jar.multiplier,
            mode = mode,
            customTargetAmount = jar.customTargetAmount,
            customDurationDays = jar.customDurationDays
        )
        val savedTotal = (checkIns.sumOf { it.savedAmount } * 100.0).roundToLong() / 100.0
        val remainingTotal = (targetTotal - savedTotal).coerceAtLeast(0.0)

        val refDay = referenceDayOfYear(jar, today)
        val currentStreak = calculateCurrentStreak(savedDaySet, frozenDaySet, refDay, yearDays)
        val longestStreak = calculateLongestStreak(savedDaySet, frozenDaySet, yearDays)
        val averageSaved = if (checkIns.isNotEmpty()) savedTotal / checkIns.size else 0.0

        val projected = if (refDay > 0 && jar.year == today.year) {
            val savedThroughToday = checkIns.filter { it.dayOfYear <= refDay }.sumOf { it.savedAmount }
            val scheduledThroughToday = (1..refDay).sumOf { targetAmountForJarDay(jar, it) }
            val paceRatio = if (scheduledThroughToday > 0) {
                (savedThroughToday / scheduledThroughToday).coerceIn(0.0, 2.0)
            } else 1.0
            (targetTotal * paceRatio).coerceAtLeast(savedTotal)
        } else {
            savedTotal
        }

        // Monthly progress buckets
        val monthly = (1..12).map { m ->
            val dim = CalendarMath.daysInMonth(jar.year, m)
            var mTarget = 0.0
            var mSaved = 0.0
            var mSavedDays = 0
            for (d in 1..dim) {
                val doy = CalendarMath.dayOfYear(jar.year, m, d)
                mTarget += targetAmountForJarDay(jar, doy)
                val entry = checkInsByDay[doy]
                if (entry != null) {
                    mSaved += entry.savedAmount
                    mSavedDays++
                }
            }
            MonthlyProgress(
                month = m,
                shortName = CalendarMath.shortMonthName(m),
                fullName = CalendarMath.monthName(m),
                targetTotal = (mTarget * 100.0).roundToLong() / 100.0,
                savedTotal = (mSaved * 100.0).roundToLong() / 100.0,
                savedDays = mSavedDays,
                totalDays = dim
            )
        }

        // Cumulative growth points
        var runningIdeal = 0.0
        var runningActual = 0.0
        val points = mutableListOf(GrowthPoint(0, 0.0, 0.0))
        for (doy in 1..totalDays) {
            runningIdeal += targetAmountForJarDay(jar, doy)
            runningActual += checkInsByDay[doy]?.savedAmount ?: 0.0
            val date = CalendarMath.fromDayOfYear(jar.year, doy)
            val isMonthEnd = date.day == CalendarMath.daysInMonth(jar.year, date.month)
            val isTodayPoint = jar.year == today.year && doy == today.dayOfYear
            if (isMonthEnd || isTodayPoint || doy == totalDays) {
                points.add(
                    GrowthPoint(
                        dayOfYear = doy,
                        idealCumulative = runningIdeal,
                        actualCumulative = runningActual
                    )
                )
            }
        }

        val missedCutoff = when {
            jar.year < today.year -> totalDays
            jar.year > today.year -> 0
            else -> (today.dayOfYear - 1).coerceAtLeast(0).coerceAtMost(totalDays)
        }
        val missedItems = if (mode == ChallengeMode.SHUFFLE) {
            emptyList()
        } else {
            (1..missedCutoff)
                .filter { it !in savedDaySet && it !in frozenDaySet }
                .map { doy ->
                    MissedDayItem(
                        date = CalendarMath.fromDayOfYear(jar.year, doy),
                        dayOfYear = doy,
                        targetAmount = targetAmountForJarDay(jar, doy)
                    )
                }
        }
        val totalMissed = (missedItems.sumOf { it.targetAmount } * 100.0).roundToLong() / 100.0
        val spreadSeven = if (totalMissed > 0) ceil(totalMissed / 7.0) else 0.0

        val matchCandidates = (1..totalDays)
            .filter { it !in savedDaySet }
            .map { doy ->
                MatchCandidate(
                    dayOfYear = doy,
                    date = CalendarMath.fromDayOfYear(jar.year, doy),
                    amount = targetAmountForJarDay(jar, doy),
                    isMissed = mode != ChallengeMode.SHUFFLE && doy <= missedCutoff && doy !in frozenDaySet
                )
            }

        val earnedTokens = (checkIns.size / DAYS_PER_FREEZE_TOKEN) + 1
        val usedTokens = frozenDaySet.size
        val availableTokens = (earnedTokens - usedTokens).coerceAtLeast(0)
        val daysUntilNext = DAYS_PER_FREEZE_TOKEN - (checkIns.size % DAYS_PER_FREEZE_TOKEN)

        val freezeStatus = StreakFreezeStatus(
            earnedTokens = earnedTokens,
            usedTokens = usedTokens,
            availableTokens = availableTokens,
            daysUntilNextToken = daysUntilNext,
            frozenDayNumbers = frozenDaySet
        )

        val milestones = buildMilestones(
            savedDays = checkIns.size,
            totalDays = totalDays,
            longestStreak = longestStreak,
            savedTotal = savedTotal,
            targetTotal = targetTotal
        )

        val rankInfo = RankProgressInfo.from(checkIns.size, totalDays)

        val effectiveTodayDoy = if (jar.year == today.year) today.dayOfYear.coerceAtMost(totalDays) else 1
        val todayTarget = targetAmountForJarDay(jar, effectiveTodayDoy)

        return ChallengeAnalytics(
            jar = jar,
            challengeMode = mode,
            totalDaysInYear = totalDays,
            targetTotal = targetTotal,
            savedTotal = savedTotal,
            remainingTotal = remainingTotal,
            savedDaysCount = checkIns.size,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            averageSavedPerEntry = averageSaved,
            projectedYearEndTotal = projected,
            monthlyProgress = monthly,
            growthPoints = points,
            milestones = milestones,
            catchUpPlan = CatchUpPlan(
                missedDays = missedItems,
                totalMissedAmount = totalMissed,
                spreadSevenDayExtra = spreadSeven,
                daysElapsedBeforeToday = missedCutoff
            ),
            freezeStatus = freezeStatus,
            rankInfo = rankInfo,
            matchCandidates = matchCandidates,
            todayDayOfYear = effectiveTodayDoy,
            todayTargetAmount = todayTarget,
            todayCheckIn = if (jar.year == today.year) checkInsByDay[today.dayOfYear] else null
        )
    }

    fun buildJarSummary(
        jar: SavingsJarEntity,
        checkIns: List<DayCheckInEntity>,
        freezes: List<StreakFreezeEntity> = emptyList(),
        today: CalendarDate
    ): JarSummary {
        val mode = ChallengeMode.fromKey(jar.challengeMode)
        val totalDays = jarDurationDays(jar)
        val savedDaySet = checkIns.map { it.dayOfYear }.toSet()
        val frozenDaySet = freezes.map { it.dayOfYear }.filter { it !in savedDaySet }.toSet()
        val refDay = referenceDayOfYear(jar, today)
        val missedCutoff = when {
            jar.year < today.year -> totalDays
            jar.year > today.year -> 0
            else -> (today.dayOfYear - 1).coerceAtLeast(0).coerceAtMost(totalDays)
        }
        val missedCount = if (mode == ChallengeMode.SHUFFLE) 0 else {
            (1..missedCutoff).count { it !in savedDaySet && it !in frozenDaySet }
        }
        return JarSummary(
            jar = jar,
            savedTotal = (checkIns.sumOf { it.savedAmount } * 100.0).roundToLong() / 100.0,
            targetTotal = totalChallengeTarget(
                jar.year,
                jar.multiplier,
                mode,
                jar.customTargetAmount,
                jar.customDurationDays
            ),
            savedDaysCount = checkIns.size,
            totalDaysInYear = totalDays,
            currentStreak = calculateCurrentStreak(savedDaySet, frozenDaySet, refDay, totalDays),
            missedCount = missedCount,
            rank = SaverRank.forSavedDays(checkIns.size, totalDays)
        )
    }

    private fun buildMilestones(
        savedDays: Int,
        totalDays: Int,
        longestStreak: Int,
        savedTotal: Double,
        targetTotal: Double
    ): List<MilestoneBadge> {
        val halfwayTarget = (targetTotal / 2.0).roundToLong().toDouble()
        val thousandTarget = 1000.0
        return listOf(
            MilestoneBadge(
                id = "first_peso",
                title = "First Deposit",
                description = "Log your very first day in the jar",
                unlocked = savedDays >= 1,
                progressFraction = if (savedDays >= 1) 1f else 0f,
                progressLabel = "${savedDays.coerceAtMost(1)} / 1 day"
            ),
            MilestoneBadge(
                id = "streak_7",
                title = "7-Day Rhythm",
                description = "Build a full week streak without skipping",
                unlocked = longestStreak >= 7,
                progressFraction = (longestStreak / 7f).coerceIn(0f, 1f),
                progressLabel = "${longestStreak.coerceAtMost(7)} / 7 days"
            ),
            MilestoneBadge(
                id = "club_1k",
                title = "₱1,000 Club",
                description = "Grow your jar past your first thousand pesos",
                unlocked = savedTotal >= thousandTarget,
                progressFraction = (savedTotal / thousandTarget).toFloat().coerceIn(0f, 1f),
                progressLabel = "${formatPeso(savedTotal.coerceAtMost(thousandTarget))} / ₱1,000"
            ),
            MilestoneBadge(
                id = "streak_30",
                title = "30-Day Habit",
                description = "Keep your streak glowing for a full month",
                unlocked = longestStreak >= 30,
                progressFraction = (longestStreak / 30f).coerceIn(0f, 1f),
                progressLabel = "${longestStreak.coerceAtMost(30)} / 30 days"
            ),
            MilestoneBadge(
                id = "halfway",
                title = "Halfway Hero",
                description = "Cross 50% of your jar's target goal",
                unlocked = targetTotal > 0 && savedTotal >= halfwayTarget,
                progressFraction = if (halfwayTarget > 0) (savedTotal / halfwayTarget).toFloat().coerceIn(0f, 1f) else 0f,
                progressLabel = "${formatPesoCompact(savedTotal.coerceAtMost(halfwayTarget))} / ${formatPesoCompact(halfwayTarget)}"
            ),
            MilestoneBadge(
                id = "champion",
                title = "Challenge Finisher",
                description = "Complete all $totalDays days of this jar",
                unlocked = savedDays >= totalDays,
                progressFraction = (savedDays.toFloat() / totalDays).coerceIn(0f, 1f),
                progressLabel = "$savedDays / $totalDays days"
            )
        )
    }
}
