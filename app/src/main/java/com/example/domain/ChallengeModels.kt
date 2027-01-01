package com.example.domain

import com.example.data.DayCheckInEntity
import com.example.data.SavingsJarEntity
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class DayStatus {
    SAVED,
    FROZEN,
    TODAY,
    MISSED,
    UPCOMING
}

enum class JarColorKey(val label: String) {
    EMERALD("Emerald"),
    TEAL("Teal"),
    AMBER("Gold"),
    TERRACOTTA("Clay"),
    SAGE("Sage"),
    SLATE("Slate");

    companion object {
        fun fromKey(key: String): JarColorKey = entries.firstOrNull { it.name == key } ?: EMERALD
    }
}

enum class JarIconKey(val label: String) {
    SAVINGS("Jar"),
    TRAVEL("Travel"),
    HOME("Home"),
    EMERGENCY("Shield"),
    TECH("Gadget"),
    GIFT("Gift");

    companion object {
        fun fromKey(key: String): JarIconKey = entries.firstOrNull { it.name == key } ?: SAVINGS
    }
}

enum class ReminderMode(val label: String, val subtitle: String) {
    DAILY_AMOUNT("Today's Amount", "Shows the exact peso amount due today"),
    STREAK_GUARD("Streak Guard", "Focuses on keeping your daily streak alive");

    companion object {
        fun fromKey(key: String): ReminderMode = entries.firstOrNull { it.name == key } ?: DAILY_AMOUNT
    }
}

data class CalendarDayItem(
    val date: CalendarDate,
    val dayOfYear: Int,
    val targetAmount: Double,
    val savedAmount: Double?,
    val note: String,
    val savedAt: Long?,
    val status: DayStatus
)

data class MonthlyProgress(
    val month: Int,
    val shortName: String,
    val fullName: String,
    val targetTotal: Double,
    val savedTotal: Double,
    val savedDays: Int,
    val totalDays: Int
) {
    val completionFraction: Float
        get() = if (targetTotal > 0) (savedTotal / targetTotal).toFloat().coerceIn(0f, 1f) else 0f
}

data class GrowthPoint(
    val dayOfYear: Int,
    val idealCumulative: Double,
    val actualCumulative: Double
)

data class MilestoneBadge(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressFraction: Float,
    val progressLabel: String
)

data class MissedDayItem(
    val date: CalendarDate,
    val dayOfYear: Int,
    val targetAmount: Double
)

data class CatchUpPlan(
    val missedDays: List<MissedDayItem>,
    val totalMissedAmount: Double,
    val spreadSevenDayExtra: Double,
    val daysElapsedBeforeToday: Int
)

data class StreakFreezeStatus(
    val earnedTokens: Int,
    val usedTokens: Int,
    val availableTokens: Int,
    val daysUntilNextToken: Int,
    val frozenDayNumbers: Set<Int>
)

data class JarSummary(
    val jar: SavingsJarEntity,
    val savedTotal: Double,
    val targetTotal: Double,
    val savedDaysCount: Int,
    val totalDaysInYear: Int,
    val currentStreak: Int,
    val missedCount: Int,
    val rank: SaverRank
) {
    val progressFraction: Float
        get() = if (targetTotal > 0) (savedTotal / targetTotal).toFloat().coerceIn(0f, 1f) else 0f
}

data class ChallengeAnalytics(
    val jar: SavingsJarEntity,
    val challengeMode: ChallengeMode,
    val totalDaysInYear: Int,
    val targetTotal: Double,
    val savedTotal: Double,
    val remainingTotal: Double,
    val savedDaysCount: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val averageSavedPerEntry: Double,
    val projectedYearEndTotal: Double,
    val monthlyProgress: List<MonthlyProgress>,
    val growthPoints: List<GrowthPoint>,
    val milestones: List<MilestoneBadge>,
    val catchUpPlan: CatchUpPlan,
    val freezeStatus: StreakFreezeStatus,
    val rankInfo: RankProgressInfo,
    val matchCandidates: List<MatchCandidate>,
    val todayDayOfYear: Int,
    val todayTargetAmount: Double,
    val todayCheckIn: DayCheckInEntity?
) {
    val completionFraction: Float
        get() = if (targetTotal > 0) (savedTotal / targetTotal).toFloat().coerceIn(0f, 1f) else 0f
    val isTodaySaved: Boolean
        get() = todayCheckIn != null
}

fun formatPeso(amount: Double, showDecimalsIfNeeded: Boolean = true): String {
    val rounded = (amount * 100.0).roundToLong() / 100.0
    val hasFraction = showDecimalsIfNeeded && abs(rounded - rounded.roundToLong()) > 0.001
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = if (hasFraction) 2 else 0
        maximumFractionDigits = if (hasFraction) 2 else 0
    }
    return "₱${nf.format(rounded)}"
}

fun formatPesoCompact(amount: Double): String {
    return when {
        amount >= 1000.0 -> {
            val k = amount / 1000.0
            val formatted = if (abs(k - k.roundToLong()) < 0.05) {
                "${k.roundToLong()}k"
            } else {
                String.format(Locale.US, "%.1fk", k)
            }
            "₱$formatted"
        }
        else -> formatPeso(amount, showDecimalsIfNeeded = true)
    }
}
