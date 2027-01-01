package com.example.data

import com.example.domain.CalendarDate
import com.example.domain.ChallengeCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SavingsRepository(
    private val dao: SavingsDao,
    private val preferencesStore: UserPreferencesStore
) {
    private val seedMutex = Mutex()

    val allJars: Flow<List<SavingsJarEntity>> = dao.observeAllJars()
    val allCheckIns: Flow<List<DayCheckInEntity>> = dao.observeAllCheckIns()
    val allFreezes: Flow<List<StreakFreezeEntity>> = dao.observeAllFreezes()
    val preferences: Flow<UserPreferences> = preferencesStore.preferencesFlow

    fun observeCheckIns(jarId: Long): Flow<List<DayCheckInEntity>> =
        dao.observeCheckInsForJar(jarId)

    suspend fun ensureDefaultJarExists() = seedMutex.withLock {
        val existing = dao.getAllJarsOnce()
        if (existing.isEmpty()) {
            val year = CalendarDate.today().year
            val jarId = dao.insertJar(
                SavingsJarEntity(
                    name = "$year 365-Day Challenge",
                    year = year,
                    multiplier = 1.0,
                    iconKey = "SAVINGS",
                    colorKey = "EMERALD",
                    isDefault = true,
                    challengeMode = "STANDARD"
                )
            )
            preferencesStore.setActiveJarId(jarId)
        } else {
            val prefs = preferencesStore.getPreferencesOnce()
            if (existing.none { it.id == prefs.activeJarId }) {
                preferencesStore.setActiveJarId(existing.first().id)
            }
        }
    }

    suspend fun selectActiveJar(jarId: Long) {
        preferencesStore.setActiveJarId(jarId)
    }

    suspend fun toggleDay(jar: SavingsJarEntity, dayOfYear: Int): DayCheckInEntity? {
        val existing = dao.getCheckIn(jar.id, dayOfYear)
        return if (existing != null) {
            dao.deleteCheckIn(jar.id, dayOfYear)
            existing
        } else {
            // Remove any freeze on this day since it's now saved!
            dao.deleteFreeze(jar.id, dayOfYear)
            val target = ChallengeCalculator.targetAmountForJarDay(jar, dayOfYear)
            dao.upsertCheckIn(
                DayCheckInEntity(
                    jarId = jar.id,
                    dayOfYear = dayOfYear,
                    targetAmount = target,
                    savedAmount = target,
                    note = "",
                    savedAt = System.currentTimeMillis()
                )
            )
            null
        }
    }

    suspend fun saveCustomCheckIn(
        jar: SavingsJarEntity,
        dayOfYear: Int,
        savedAmount: Double,
        note: String
    ) {
        dao.deleteFreeze(jar.id, dayOfYear)
        val target = ChallengeCalculator.targetAmountForJarDay(jar, dayOfYear)
        val existing = dao.getCheckIn(jar.id, dayOfYear)
        dao.upsertCheckIn(
            DayCheckInEntity(
                id = existing?.id ?: 0L,
                jarId = jar.id,
                dayOfYear = dayOfYear,
                targetAmount = target,
                savedAmount = savedAmount.coerceAtLeast(0.01),
                note = note.trim(),
                savedAt = existing?.savedAt ?: System.currentTimeMillis()
            )
        )
    }

    suspend fun restoreCheckIn(checkIn: DayCheckInEntity) {
        dao.upsertCheckIn(checkIn)
    }

    suspend fun removeCheckIn(jarId: Long, dayOfYear: Int): DayCheckInEntity? {
        val existing = dao.getCheckIn(jarId, dayOfYear)
        if (existing != null) {
            dao.deleteCheckIn(jarId, dayOfYear)
        }
        return existing
    }

    suspend fun catchUpDays(jar: SavingsJarEntity, dayNumbers: List<Int>, note: String = "Caught up") {
        if (dayNumbers.isEmpty()) return
        val now = System.currentTimeMillis()
        val entries = dayNumbers.distinct().map { doy ->
            dao.deleteFreeze(jar.id, doy)
            val target = ChallengeCalculator.targetAmountForJarDay(jar, doy)
            DayCheckInEntity(
                jarId = jar.id,
                dayOfYear = doy,
                targetAmount = target,
                savedAmount = target,
                note = note,
                savedAt = now
            )
        }
        dao.upsertCheckIns(entries)
    }

    suspend fun applyStreakFreeze(jarId: Long, dayOfYear: Int) {
        dao.insertFreeze(
            StreakFreezeEntity(
                jarId = jarId,
                dayOfYear = dayOfYear,
                appliedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeStreakFreeze(jarId: Long, dayOfYear: Int) {
        dao.deleteFreeze(jarId, dayOfYear)
    }

    suspend fun createJar(
        name: String,
        year: Int,
        multiplier: Double,
        iconKey: String,
        colorKey: String,
        challengeMode: String = "STANDARD",
        customTargetAmount: Double = 0.0,
        customDurationDays: Int = 0,
        switchToNew: Boolean = true
    ): Long {
        val id = dao.insertJar(
            SavingsJarEntity(
                name = name.trim(),
                year = year,
                multiplier = multiplier.coerceIn(0.1, 100.0),
                iconKey = iconKey,
                colorKey = colorKey,
                challengeMode = challengeMode,
                customTargetAmount = customTargetAmount.coerceAtLeast(0.0),
                customDurationDays = customDurationDays.coerceAtLeast(0),
                isDefault = false
            )
        )
        if (switchToNew) {
            preferencesStore.setActiveJarId(id)
        }
        return id
    }

    suspend fun updateJar(jar: SavingsJarEntity) {
        dao.updateJar(jar)
    }

    suspend fun deleteJar(jarId: Long) {
        dao.deleteJarById(jarId)
        val remaining = dao.getAllJarsOnce()
        if (remaining.isEmpty()) {
            ensureDefaultJarExists()
        } else {
            val prefs = preferencesStore.getPreferencesOnce()
            if (prefs.activeJarId == jarId) {
                preferencesStore.setActiveJarId(remaining.first().id)
            }
        }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        preferencesStore.setReminderEnabled(enabled)
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        preferencesStore.setReminderTime(hour, minute)
    }

    suspend fun setReminderMode(mode: String) {
        preferencesStore.setReminderMode(mode)
    }

    suspend fun setWeeklyRecapEnabled(enabled: Boolean) {
        preferencesStore.setWeeklyRecapEnabled(enabled)
    }

    suspend fun setThemeMode(mode: String) {
        preferencesStore.setThemeMode(mode)
    }

    suspend fun getActiveJarSnapshot(): Triple<SavingsJarEntity?, List<DayCheckInEntity>, List<StreakFreezeEntity>> {
        val prefs = preferencesStore.getPreferencesOnce()
        val jars = dao.getAllJarsOnce()
        val active = jars.firstOrNull { it.id == prefs.activeJarId } ?: jars.firstOrNull()
        val checkIns = active?.let { dao.getCheckInsForJarOnce(it.id) }.orEmpty()
        val freezes = active?.let { dao.getFreezesForJarOnce(it.id) }.orEmpty()
        return Triple(active, checkIns, freezes)
    }
}
