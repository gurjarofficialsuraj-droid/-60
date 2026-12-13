package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class SubjectType(
    val key: String,
    val hindiName: String,
    val shortName: String,
    val emoji: String
) {
    PHYSICS("PHYSICS", "भौतिक विज्ञान", "भौतिकी", "⚛️"),
    CHEMISTRY("CHEMISTRY", "रसायन विज्ञान", "रसायन", "🧪"),
    BIOLOGY("BIOLOGY", "जीव विज्ञान", "जीव विज्ञान", "🧬"),
    HINDI("HINDI", "हिंदी", "हिंदी", "📖"),
    ENGLISH("ENGLISH", "अंग्रेज़ी", "अंग्रेज़ी", "🔤");

    companion object {
        fun fromKey(key: String): SubjectType =
            entries.firstOrNull { it.key == key } ?: PHYSICS
    }
}

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String = "",
    val age: Int = 17,
    val classAndBoard: String = "कक्षा 12 (RBSE)",
    val sessionAndExamYear: String = "सत्र 2026-27 • परीक्षा 2027-28",
    val subjectsCsv: String = "PHYSICS,CHEMISTRY,BIOLOGY,HINDI,ENGLISH",
    val schoolTiming: String = "07:30 - 13:00",
    val coachingTiming: String = "16:00 - 18:00",
    val currentStudyHours: Float = 2.0f,
    val wakeUpTime: String = "05:30",
    val sleepTime: String = "22:30",
    val availableStudyHours: Float = 5.0f,
    val weakSubjectsCsv: String = "PHYSICS,CHEMISTRY",
    val strongSubjectsCsv: String = "BIOLOGY,HINDI",
    val subjectPrepLevels: String = "PHYSICS:2,CHEMISTRY:2,BIOLOGY:3,HINDI:3,ENGLISH:3",
    val availableBooksNote: String = "",
    val exerciseExperience: String = "शुरुआती (Beginner)",
    val equipmentCsv: String = "बिना उपकरण (No Equipment)",
    val dailyExerciseMinutes: Int = 25,
    val staminaLevel: String = "कम (Low)",
    val meditationExperience: String = "शुरुआती (Beginner)",
    val currentScreenTimeHours: Float = 4.0f,
    val mainDistractions: String = "रील्स और शॉर्ट वीडियो",
    val badHabitsToReduce: String = "बिना वजह मोबाइल स्क्रॉल करना",
    val desiredGoodHabits: String = "समय पर उठना, पानी पीना, ध्यान, बिना भटकाव पढ़ाई",
    val foodPreferences: String = "शाकाहारी घर का भोजन",
    val healthRestrictions: String = "कोई विशेष चोट नहीं",
    val preferredLanguage: String = "हिंदी",
    val onboardingCompleted: Boolean = false,
    val challengeStartEpochDay: Long = 0L,
    val eveningReviewHour: Int = 21,
    val eveningReviewMinute: Int = 0,
    val bedtimeReminderEnabled: Boolean = true,
    val dailyScrollGoalMinutes: Int = 45
)

@Entity(tableName = "syllabus_topics")
data class SyllabusTopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subjectKey: String,
    val chapterName: String,
    val topicName: String,
    val subtopicName: String,
    val estimatedMinutes: Int = 45,
    val difficulty: String = "मध्यम",
    val priority: String = "उच्च",
    val studyPhase: String = "अवधारणा सीखना",
    val plannedDayNumber: Int = 0,
    val plannedEpochDay: Long = 0L,
    val isCompleted: Boolean = false,
    val isRevised: Boolean = false,
    val isPracticeDone: Boolean = false,
    val actualMinutesSpent: Int = 0,
    val notes: String = "",
    val completedAtMillis: Long? = null
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val topicId: Long,
    val subjectKey: String,
    val epochDay: Long,
    val durationSeconds: Int,
    val notes: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "uploaded_documents")
data class UploadedDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subjectKey: String,
    val docType: String, // "SYLLABUS" or "TEXTBOOK"
    val fileName: String,
    val localPath: String,
    val extractedTopicsCount: Int = 0,
    val uploadedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val epochDay: Long,
    val dayNumber: Int,
    val planTitle: String,
    val exercisesCompletedCount: Int,
    val totalExercisesCount: Int,
    val actualMinutes: Int,
    val userConfirmedComplete: Boolean,
    val energyNote: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "meditation_sessions")
data class MeditationSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val epochDay: Long,
    val techniqueName: String,
    val plannedMinutes: Int,
    val actualSeconds: Int,
    val moodAfter: String = "शांत",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val emoji: String,
    val category: String,
    val isBadHabitReduction: Boolean = false,
    val reminderHour: Int = 7,
    val reminderMinute: Int = 0,
    val windowStartMinutes: Int = 7 * 60,
    val windowEndMinutes: Int = 8 * 60,
    val frequencyType: String = "DAILY", // "DAILY" or "WEEKDAYS"
    val weekdaysMask: Int = 127, // bit 0 = Monday ... bit 6 = Sunday
    val targetLabel: String = "1 बार प्रतिदिन",
    val targetCount: Int = 1,
    val isActive: Boolean = true,
    val createdEpochDay: Long = 0L
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId", "epochDay"], unique = true)]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val habitId: Long,
    val epochDay: Long,
    val status: String, // "PENDING", "IN_PROGRESS", "COMPLETED", "MISSED"
    val completedAtMillis: Long? = null,
    val occurrenceCount: Int = 0,
    val triggerReason: String = ""
)

@Entity(tableName = "screen_time_logs")
data class ScreenTimeLogEntity(
    @PrimaryKey val epochDay: Long,
    val manualTotalMinutes: Int = 0,
    val manualScrollingMinutes: Int = 0,
    val goalMinutes: Int = 45,
    val note: String = ""
)

@Entity(tableName = "daily_reviews")
data class DailyReviewEntity(
    @PrimaryKey val epochDay: Long,
    val completedTopicsSummary: String = "",
    val studyTimeMinutes: Int = 0,
    val exercised: Boolean = false,
    val meditated: Boolean = false,
    val completedHabitsSummary: String = "",
    val missedHabitsSummary: String = "",
    val scrollingMinutes: Int = 0,
    val biggestDistraction: String = "",
    val tomorrowImprovement: String = "",
    val savedAtMillis: Long = System.currentTimeMillis()
)
