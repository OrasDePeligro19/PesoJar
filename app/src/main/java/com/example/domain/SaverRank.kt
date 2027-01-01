package com.example.domain

enum class ChallengeMode(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    STANDARD(
        label = "Standard Ramp",
        shortLabel = "₱1→₱365",
        description = "Jan 1 starts easy at ₱1 and builds up to ₱365 by Dec 31"
    ),
    REVERSE(
        label = "Reverse Ramp",
        shortLabel = "₱365→₱1",
        description = "Tackle the biggest days in January and cruise easily through December"
    ),
    SHUFFLE(
        label = "Shuffle Pool",
        shortLabel = "Shuffle",
        description = "Cross off any ₱1–₱365 tile whenever you have spare cash or payday arrives"
    ),
    CUSTOM_GOAL(
        label = "Custom Goal",
        shortLabel = "Custom",
        description = "Enter any dream amount & duration—we auto-build a smooth daily ramp"
    );

    companion object {
        fun fromKey(key: String): ChallengeMode = entries.firstOrNull { it.name == key } ?: STANDARD
    }
}

enum class SaverRank(
    val title: String,
    val tagline: String,
    val minDays: Int,
    val nextMinDays: Int?
) {
    NEWBIE("Newbie", "Taking your first steps into daily saving", 0, 7),
    STARTER("Starter", "Building your first weekly rhythm", 7, 30),
    STEADY("Steady Saver", "Consistency is turning into a real habit", 30, 90),
    PRO("Pro Saver", "Ahead of the crowd with serious momentum", 90, 180),
    ELITE("Elite", "Top-tier discipline—halfway to legendary", 180, 300),
    MASTER("Grand Master", "Unstoppable focus approaching the finish line", 300, 365),
    LEGEND("Legend", "Conquered the entire savings challenge!", 365, null);

    companion object {
        fun forSavedDays(savedDays: Int, totalDaysInYear: Int): SaverRank {
            if (totalDaysInYear > 0 && savedDays >= totalDaysInYear) return LEGEND
            return entries
                .filter { it != LEGEND }
                .lastOrNull { savedDays >= it.minDays } ?: NEWBIE
        }
    }
}

data class RankProgressInfo(
    val current: SaverRank,
    val next: SaverRank?,
    val daysToNext: Int,
    val progressToNext: Float
) {
    companion object {
        fun from(savedDays: Int, totalDaysInYear: Int): RankProgressInfo {
            val current = SaverRank.forSavedDays(savedDays, totalDaysInYear)
            val all = SaverRank.entries
            val nextIdx = all.indexOf(current) + 1
            val next = all.getOrNull(nextIdx)
            if (next == null) {
                return RankProgressInfo(current = current, next = null, daysToNext = 0, progressToNext = 1f)
            }
            val targetFloor = if (next == SaverRank.LEGEND) totalDaysInYear else next.minDays
            val span = (targetFloor - current.minDays).coerceAtLeast(1)
            val filled = (savedDays - current.minDays).coerceIn(0, span)
            return RankProgressInfo(
                current = current,
                next = next,
                daysToNext = (targetFloor - savedDays).coerceAtLeast(0),
                progressToNext = filled.toFloat() / span.toFloat()
            )
        }
    }
}
