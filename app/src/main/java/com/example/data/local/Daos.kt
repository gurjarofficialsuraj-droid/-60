package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)
}

@Dao
interface SyllabusDao {
    @Query("SELECT * FROM syllabus_topics ORDER BY plannedDayNumber ASC, id ASC")
    fun observeAllTopics(): Flow<List<SyllabusTopicEntity>>

    @Query("SELECT * FROM syllabus_topics ORDER BY plannedDayNumber ASC, id ASC")
    suspend fun getAllTopicsOnce(): List<SyllabusTopicEntity>

    @Query("SELECT * FROM syllabus_topics WHERE subjectKey = :subjectKey ORDER BY chapterName ASC, id ASC")
    fun observeTopicsBySubject(subjectKey: String): Flow<List<SyllabusTopicEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopic(topic: SyllabusTopicEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopics(topics: List<SyllabusTopicEntity>)

    @Update
    suspend fun updateTopic(topic: SyllabusTopicEntity)

    @Update
    suspend fun updateTopics(topics: List<SyllabusTopicEntity>)

    @Delete
    suspend fun deleteTopic(topic: SyllabusTopicEntity)

    @Query("DELETE FROM syllabus_topics WHERE subjectKey = :subjectKey")
    suspend fun deleteBySubject(subjectKey: String)

    @Query("DELETE FROM syllabus_topics")
    suspend fun clearAllTopics()

    @Query("SELECT * FROM study_sessions ORDER BY timestampMillis DESC")
    fun observeStudySessions(): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions ORDER BY timestampMillis DESC")
    suspend fun getStudySessionsOnce(): List<StudySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySession(session: StudySessionEntity): Long

    @Query("DELETE FROM study_sessions")
    suspend fun clearStudySessions()

    @Query("SELECT * FROM uploaded_documents ORDER BY uploadedAtMillis DESC")
    fun observeUploadedDocuments(): Flow<List<UploadedDocumentEntity>>

    @Query("SELECT * FROM uploaded_documents ORDER BY uploadedAtMillis DESC")
    suspend fun getUploadedDocumentsOnce(): List<UploadedDocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUploadedDocument(doc: UploadedDocumentEntity): Long

    @Delete
    suspend fun deleteUploadedDocument(doc: UploadedDocumentEntity)
}

@Dao
interface WellnessDao {
    @Query("SELECT * FROM workout_logs ORDER BY epochDay DESC, timestampMillis DESC")
    fun observeWorkoutLogs(): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_logs ORDER BY epochDay DESC, timestampMillis DESC")
    suspend fun getWorkoutLogsOnce(): List<WorkoutLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutLog(log: WorkoutLogEntity): Long

    @Query("DELETE FROM workout_logs")
    suspend fun clearWorkoutLogs()

    @Query("SELECT * FROM meditation_sessions ORDER BY epochDay DESC, timestampMillis DESC")
    fun observeMeditationSessions(): Flow<List<MeditationSessionEntity>>

    @Query("SELECT * FROM meditation_sessions ORDER BY epochDay DESC, timestampMillis DESC")
    suspend fun getMeditationSessionsOnce(): List<MeditationSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeditationSession(session: MeditationSessionEntity): Long

    @Query("DELETE FROM meditation_sessions")
    suspend fun clearMeditationSessions()

    @Query("SELECT * FROM screen_time_logs ORDER BY epochDay DESC")
    fun observeScreenTimeLogs(): Flow<List<ScreenTimeLogEntity>>

    @Query("SELECT * FROM screen_time_logs ORDER BY epochDay DESC")
    suspend fun getScreenTimeLogsOnce(): List<ScreenTimeLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScreenTimeLog(log: ScreenTimeLogEntity)

    @Query("DELETE FROM screen_time_logs")
    suspend fun clearScreenTimeLogs()

    @Query("SELECT * FROM daily_reviews ORDER BY epochDay DESC")
    fun observeDailyReviews(): Flow<List<DailyReviewEntity>>

    @Query("SELECT * FROM daily_reviews ORDER BY epochDay DESC")
    suspend fun getDailyReviewsOnce(): List<DailyReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyReview(review: DailyReviewEntity)

    @Query("DELETE FROM daily_reviews")
    suspend fun clearDailyReviews()
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY isBadHabitReduction ASC, windowStartMinutes ASC, id ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY id ASC")
    suspend fun getHabitsOnce(): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    @Query("SELECT * FROM habit_logs ORDER BY epochDay DESC")
    fun observeHabitLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY epochDay DESC")
    suspend fun getHabitLogsOnce(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay LIMIT 1")
    suspend fun getLogForHabitAndDay(habitId: Long, epochDay: Long): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(log: HabitLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitLogs(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs")
    suspend fun clearHabitLogs()
}
