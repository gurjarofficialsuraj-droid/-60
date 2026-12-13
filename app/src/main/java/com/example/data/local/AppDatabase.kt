package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        SyllabusTopicEntity::class,
        StudySessionEntity::class,
        UploadedDocumentEntity::class,
        WorkoutLogEntity::class,
        MeditationSessionEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        ScreenTimeLogEntity::class,
        DailyReviewEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun syllabusDao(): SyllabusDao
    abstract fun wellnessDao(): WellnessDao
    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "life60_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
