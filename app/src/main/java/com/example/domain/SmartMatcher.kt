package com.example.domain

import kotlin.math.roundToLong

enum class MatchStrategy(val label: String, val hint: String) {
    MISSED_FIRST("Missed First", "Clear skipped past days before picking ahead"),
    HIGHEST_FIRST("Payday Big", "Knock out the largest ₱ amounts first"),
    MOST_DAYS("Most Days", "Cross off as many small day tiles as possible")
}

data class MatchCandidate(
    val dayOfYear: Int,
    val date: CalendarDate,
    val amount: Double,
    val isMissed: Boolean
)

data class SmartMatchResult(
    val budget: Double,
    val matched: List<MatchCandidate>,
    val totalMatched: Double,
    val leftover: Double
)

object SmartMatcher {
    fun findBestMatch(
        budget: Double,
        candidates: List<MatchCandidate>,
        strategy: MatchStrategy
    ): SmartMatchResult {
        if (budget <= 0.0 || candidates.isEmpty()) {
            return SmartMatchResult(budget.coerceAtLeast(0.0), emptyList(), 0.0, budget.coerceAtLeast(0.0))
        }

        val ordered = when (strategy) {
            MatchStrategy.MISSED_FIRST -> candidates.sortedWith(
                compareByDescending<MatchCandidate> { it.isMissed }
                    .thenBy { it.dayOfYear }
            )
            MatchStrategy.HIGHEST_FIRST -> candidates.sortedWith(
                compareByDescending<MatchCandidate> { it.amount }
                    .thenBy { it.dayOfYear }
            )
            MatchStrategy.MOST_DAYS -> candidates.sortedWith(
                compareBy<MatchCandidate> { it.amount }
                    .thenBy { it.dayOfYear }
            )
        }

        var remaining = budget
        val picked = mutableListOf<MatchCandidate>()
        for (item in ordered) {
            if (item.amount <= remaining + 0.001) {
                picked.add(item)
                remaining = ((remaining - item.amount) * 100.0).roundToLong() / 100.0
            }
            if (remaining < 0.01) break
        }

        val totalMatched = ((picked.sumOf { it.amount }) * 100.0).roundToLong() / 100.0
        val leftover = ((budget - totalMatched).coerceAtLeast(0.0) * 100.0).roundToLong() / 100.0
        return SmartMatchResult(
            budget = budget,
            matched = picked.sortedBy { it.dayOfYear },
            totalMatched = totalMatched,
            leftover = leftover
        )
    }
}
