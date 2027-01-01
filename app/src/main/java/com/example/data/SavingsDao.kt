package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsDao {
    @Query("SELECT * FROM savings_jars ORDER BY isDefault DESC, createdAt ASC")
    fun observeAllJars(): Flow<List<SavingsJarEntity>>

    @Query("SELECT * FROM savings_jars ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAllJarsOnce(): List<SavingsJarEntity>

    @Query("SELECT * FROM savings_jars WHERE id = :jarId LIMIT 1")
    suspend fun getJarById(jarId: Long): SavingsJarEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJar(jar: SavingsJarEntity): Long

    @Update
    suspend fun updateJar(jar: SavingsJarEntity)

    @Query("DELETE FROM savings_jars WHERE id = :jarId")
    suspend fun deleteJarById(jarId: Long)

    @Query("SELECT * FROM day_check_ins WHERE jarId = :jarId ORDER BY dayOfYear ASC")
    fun observeCheckInsForJar(jarId: Long): Flow<List<DayCheckInEntity>>

    @Query("SELECT * FROM day_check_ins ORDER BY jarId ASC, dayOfYear ASC")
    fun observeAllCheckIns(): Flow<List<DayCheckInEntity>>

    @Query("SELECT * FROM day_check_ins WHERE jarId = :jarId AND dayOfYear = :dayOfYear LIMIT 1")
    suspend fun getCheckIn(jarId: Long, dayOfYear: Int): DayCheckInEntity?

    @Query("SELECT * FROM day_check_ins WHERE jarId = :jarId ORDER BY dayOfYear ASC")
    suspend fun getCheckInsForJarOnce(jarId: Long): List<DayCheckInEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckIn(checkIn: DayCheckInEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckIns(checkIns: List<DayCheckInEntity>)

    @Query("DELETE FROM day_check_ins WHERE jarId = :jarId AND dayOfYear = :dayOfYear")
    suspend fun deleteCheckIn(jarId: Long, dayOfYear: Int)

    // Streak freeze days
    @Query("SELECT * FROM streak_freeze_days ORDER BY jarId ASC, dayOfYear ASC")
    fun observeAllFreezes(): Flow<List<StreakFreezeEntity>>

    @Query("SELECT * FROM streak_freeze_days WHERE jarId = :jarId ORDER BY dayOfYear ASC")
    suspend fun getFreezesForJarOnce(jarId: Long): List<StreakFreezeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFreeze(freeze: StreakFreezeEntity): Long

    @Query("DELETE FROM streak_freeze_days WHERE jarId = :jarId AND dayOfYear = :dayOfYear")
    suspend fun deleteFreeze(jarId: Long, dayOfYear: Int)
}
