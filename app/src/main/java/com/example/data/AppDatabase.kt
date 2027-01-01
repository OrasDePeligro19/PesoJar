package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SavingsJarEntity::class,
        DayCheckInEntity::class,
        StreakFreezeEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun savingsDao(): SavingsDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE savings_jars ADD COLUMN challengeMode TEXT NOT NULL DEFAULT 'STANDARD'"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS streak_freeze_days (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        jarId INTEGER NOT NULL,
                        dayOfYear INTEGER NOT NULL,
                        appliedAt INTEGER NOT NULL,
                        FOREIGN KEY(jarId) REFERENCES savings_jars(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_streak_freeze_days_jarId_dayOfYear ON streak_freeze_days(jarId, dayOfYear)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_streak_freeze_days_jarId ON streak_freeze_days(jarId)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE savings_jars ADD COLUMN customTargetAmount REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE savings_jars ADD COLUMN customDurationDays INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pesojar_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
