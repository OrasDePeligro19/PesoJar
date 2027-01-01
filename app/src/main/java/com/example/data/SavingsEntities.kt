package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "savings_jars")
data class SavingsJarEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val year: Int,
    val multiplier: Double = 1.0,
    val iconKey: String = "SAVINGS",
    val colorKey: String = "EMERALD",
    val createdAt: Long = System.currentTimeMillis(),
    val isDefault: Boolean = false,
    val challengeMode: String = "STANDARD", // STANDARD, REVERSE, SHUFFLE, CUSTOM_GOAL
    val customTargetAmount: Double = 0.0,
    val customDurationDays: Int = 0
)

@Entity(
    tableName = "day_check_ins",
    foreignKeys = [
        ForeignKey(
            entity = SavingsJarEntity::class,
            parentColumns = ["id"],
            childColumns = ["jarId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["jarId", "dayOfYear"], unique = true),
        Index(value = ["jarId"])
    ]
)
data class DayCheckInEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jarId: Long,
    val dayOfYear: Int,
    val targetAmount: Double,
    val savedAmount: Double,
    val note: String = "",
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "streak_freeze_days",
    foreignKeys = [
        ForeignKey(
            entity = SavingsJarEntity::class,
            parentColumns = ["id"],
            childColumns = ["jarId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["jarId", "dayOfYear"], unique = true),
        Index(value = ["jarId"])
    ]
)
data class StreakFreezeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jarId: Long,
    val dayOfYear: Int,
    val appliedAt: Long = System.currentTimeMillis()
)
