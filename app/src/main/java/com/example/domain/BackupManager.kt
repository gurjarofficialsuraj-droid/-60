package com.example.domain

import android.content.Context
import android.net.Uri
import com.example.data.local.AppDatabase
import com.example.data.local.DailyReviewEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.MeditationSessionEntity
import com.example.data.local.ScreenTimeLogEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WorkoutLogEntity
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class Life60BackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val profile: UserProfileEntity? = null,
    val syllabusTopics: List<SyllabusTopicEntity> = emptyList(),
    val studySessions: List<StudySessionEntity> = emptyList(),
    val workoutLogs: List<WorkoutLogEntity> = emptyList(),
    val meditationSessions: List<MeditationSessionEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val screenTimeLogs: List<ScreenTimeLogEntity> = emptyList(),
    val dailyReviews: List<DailyReviewEntity> = emptyList()
)

object BackupManager {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    suspend fun exportToUri(context: Context, db: AppDatabase, uri: Uri): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = Life60BackupPayload(
                    profile = db.userProfileDao().getProfileOnce(),
                    syllabusTopics = db.syllabusDao().getAllTopicsOnce(),
                    studySessions = db.syllabusDao().getStudySessionsOnce(),
                    workoutLogs = db.wellnessDao().getWorkoutLogsOnce(),
                    meditationSessions = db.wellnessDao().getMeditationSessionsOnce(),
                    habits = db.habitDao().getHabitsOnce(),
                    habitLogs = db.habitDao().getHabitLogsOnce(),
                    screenTimeLogs = db.wellnessDao().getScreenTimeLogsOnce(),
                    dailyReviews = db.wellnessDao().getDailyReviewsOnce()
                )
                val adapter = moshi.adapter(Life60BackupPayload::class.java).indent("  ")
                val json = adapter.toJson(payload)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("फ़ाइल लिखने की अनुमति नहीं मिली")
                payload.syllabusTopics.size + payload.habits.size + payload.dailyReviews.size
            }
        }

    suspend fun importFromUri(context: Context, db: AppDatabase, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("बैकअप फ़ाइल पढ़ी नहीं जा सकी")

                val adapter = moshi.adapter(Life60BackupPayload::class.java)
                val payload = adapter.fromJson(json) ?: error("अमान्य बैकअप फ़ाइल प्रारूप")

                payload.profile?.let { db.userProfileDao().upsertProfile(it) }

                if (payload.syllabusTopics.isNotEmpty()) {
                    db.syllabusDao().clearAllTopics()
                    db.syllabusDao().insertTopics(payload.syllabusTopics)
                }
                if (payload.studySessions.isNotEmpty()) {
                    db.syllabusDao().clearStudySessions()
                    payload.studySessions.forEach { db.syllabusDao().insertStudySession(it) }
                }
                if (payload.workoutLogs.isNotEmpty()) {
                    db.wellnessDao().clearWorkoutLogs()
                    payload.workoutLogs.forEach { db.wellnessDao().insertWorkoutLog(it) }
                }
                if (payload.meditationSessions.isNotEmpty()) {
                    db.wellnessDao().clearMeditationSessions()
                    payload.meditationSessions.forEach { db.wellnessDao().insertMeditationSession(it) }
                }
                if (payload.habits.isNotEmpty()) {
                    db.habitDao().clearHabitLogs()
                    db.habitDao().clearHabits()
                    db.habitDao().insertHabits(payload.habits)
                    if (payload.habitLogs.isNotEmpty()) {
                        db.habitDao().insertHabitLogs(payload.habitLogs)
                    }
                }
                payload.screenTimeLogs.forEach { db.wellnessDao().upsertScreenTimeLog(it) }
                payload.dailyReviews.forEach { db.wellnessDao().upsertDailyReview(it) }

                "बैकअप सफलतापूर्वक पुनर्स्थापित किया गया (${payload.syllabusTopics.size} विषय, ${payload.habits.size} आदतें)"
            }
        }
}
