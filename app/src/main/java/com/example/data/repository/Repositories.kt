package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.DailyReviewEntity
import com.example.data.local.HabitDao
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.MeditationSessionEntity
import com.example.data.local.ScreenTimeLogEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.SyllabusDao
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.UploadedDocumentEntity
import com.example.data.local.UserProfileDao
import com.example.data.local.UserProfileEntity
import com.example.data.local.WellnessDao
import com.example.data.local.WorkoutLogEntity
import com.example.domain.HabitWindowEvaluator
import com.example.domain.ParsedSyllabusResult
import com.example.domain.PdfSyllabusExtractor
import com.example.domain.StudyScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.ZonedDateTime

class ProfileRepository(private val dao: UserProfileDao) {
    val profileFlow: Flow<UserProfileEntity?> = dao.observeProfile()

    suspend fun getProfileOnce(): UserProfileEntity? = dao.getProfileOnce()

    suspend fun saveProfile(profile: UserProfileEntity) {
        dao.upsertProfile(profile)
    }
}

class StudyRepository(private val dao: SyllabusDao) {
    val allTopicsFlow: Flow<List<SyllabusTopicEntity>> = dao.observeAllTopics()
    val studySessionsFlow: Flow<List<StudySessionEntity>> = dao.observeStudySessions()
    val uploadedDocsFlow: Flow<List<UploadedDocumentEntity>> = dao.observeUploadedDocuments()

    suspend fun addTopic(topic: SyllabusTopicEntity): Long = dao.insertTopic(topic)

    suspend fun addTopicsAndReschedule(
        newTopics: List<SyllabusTopicEntity>,
        startEpochDay: Long,
        dailyAvailableHours: Float,
        weakSubjects: Set<String>
    ) {
        if (newTopics.isEmpty()) return
        dao.insertTopics(newTopics)
        val all = dao.getAllTopicsOnce()
        val rescheduled = StudyScheduler.scheduleTopicsFor60Days(
            topics = all,
            startEpochDay = startEpochDay,
            dailyAvailableHours = dailyAvailableHours,
            weakSubjectKeys = weakSubjects
        )
        dao.updateTopics(rescheduled)
    }

    suspend fun rescheduleAll(
        startEpochDay: Long,
        dailyAvailableHours: Float,
        weakSubjects: Set<String>
    ) {
        val all = dao.getAllTopicsOnce()
        if (all.isEmpty()) return
        val scheduled = StudyScheduler.scheduleTopicsFor60Days(
            topics = all,
            startEpochDay = startEpochDay,
            dailyAvailableHours = dailyAvailableHours,
            weakSubjectKeys = weakSubjects
        )
        dao.updateTopics(scheduled)
    }

    suspend fun autoRescheduleMissedIfNeeded(
        startEpochDay: Long,
        todayEpochDay: Long,
        dailyAvailableHours: Float
    ) {
        val all = dao.getAllTopicsOnce()
        val updated = StudyScheduler.rescheduleMissedTopics(
            allTopics = all,
            startEpochDay = startEpochDay,
            todayEpochDay = todayEpochDay,
            dailyAvailableHours = dailyAvailableHours
        )
        if (updated != all) {
            dao.updateTopics(updated)
        }
    }

    suspend fun updateTopic(topic: SyllabusTopicEntity) = dao.updateTopic(topic)

    suspend fun deleteTopic(topic: SyllabusTopicEntity) = dao.deleteTopic(topic)

    suspend fun logStudySession(
        topic: SyllabusTopicEntity,
        durationSeconds: Int,
        notes: String,
        epochDay: Long
    ) {
        val addedMinutes = ((durationSeconds + 30) / 60).coerceAtLeast(1)
        dao.insertStudySession(
            StudySessionEntity(
                topicId = topic.id,
                subjectKey = topic.subjectKey,
                epochDay = epochDay,
                durationSeconds = durationSeconds,
                notes = notes
            )
        )
        dao.updateTopic(
            topic.copy(
                actualMinutesSpent = topic.actualMinutesSpent + addedMinutes,
                notes = if (notes.isNotBlank()) notes else topic.notes
            )
        )
    }

    suspend fun copyPdfAndExtractSyllabus(
        context: Context,
        uri: Uri,
        fileName: String,
        subjectKey: String,
        docType: String
    ): ParsedSyllabusResult = withContext(Dispatchers.IO) {
        val pdfDir = File(context.filesDir, "rbse_pdfs").apply { mkdirs() }
        val safeName = "${System.currentTimeMillis()}_${fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
        val destFile = File(pdfDir, safeName)

        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }

        val result = if (docType == "SYLLABUS" && destFile.exists()) {
            destFile.inputStream().use { stream ->
                PdfSyllabusExtractor.extractFromPdfStream(stream, subjectKey)
            }
        } else {
            ParsedSyllabusResult(extractedRawText = "", topics = emptyList(), isScannedOrEmpty = false)
        }

        dao.insertUploadedDocument(
            UploadedDocumentEntity(
                subjectKey = subjectKey,
                docType = docType,
                fileName = fileName,
                localPath = destFile.absolutePath,
                extractedTopicsCount = result.topics.size
            )
        )
        result
    }

    suspend fun deleteUploadedDocument(doc: UploadedDocumentEntity) = withContext(Dispatchers.IO) {
        runCatching { File(doc.localPath).delete() }
        dao.deleteUploadedDocument(doc)
    }
}

class HabitRepository(private val dao: HabitDao) {
    val habitsFlow: Flow<List<HabitEntity>> = dao.observeHabits()
    val habitLogsFlow: Flow<List<HabitLogEntity>> = dao.observeHabitLogs()

    suspend fun seedSuggestedHabitsIfEmpty(
        wakeUpTime: String,
        sleepTime: String,
        startEpochDay: Long
    ) {
        if (dao.getHabitsOnce().isEmpty()) {
            val defaults = HabitWindowEvaluator.defaultSuggestedHabits(
                wakeUpTime = wakeUpTime,
                sleepTime = sleepTime,
                startEpochDay = startEpochDay
            )
            dao.insertHabits(defaults)
        }
    }

    suspend fun addOrUpdateHabit(habit: HabitEntity): Long = dao.insertHabit(habit)

    suspend fun deleteHabit(habit: HabitEntity) = dao.deleteHabit(habit)

    /**
     * Marks past days' uncompleted scheduled habits as MISSED without ever silently marking them completed.
     * Also enforces the window check on today's completion attempt.
     */
    suspend fun syncPastMissedHabits(startEpochDay: Long, today: LocalDate) {
        if (startEpochDay <= 0L) return
        val habits = dao.getHabitsOnce().filter { it.isActive && !it.isBadHabitReduction }
        val todayEpoch = today.toEpochDay()
        val sweepStart = maxOf(startEpochDay, todayEpoch - 7)
        for (epoch in sweepStart until todayEpoch) {
            val date = LocalDate.ofEpochDay(epoch)
            for (habit in habits) {
                if (epoch >= habit.createdEpochDay &&
                    HabitWindowEvaluator.isScheduledOnDay(habit, date.dayOfWeek)
                ) {
                    val existing = dao.getLogForHabitAndDay(habit.id, epoch)
                    if (existing == null || (existing.status != "COMPLETED" && existing.status != "MISSED")) {
                        dao.upsertHabitLog(
                            HabitLogEntity(
                                id = existing?.id ?: 0L,
                                habitId = habit.id,
                                epochDay = epoch,
                                status = "MISSED"
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun completeHabitIfAllowed(
        habit: HabitEntity,
        now: ZonedDateTime
    ): Boolean {
        val todayEpoch = now.toLocalDate().toEpochDay()
        val existing = dao.getLogForHabitAndDay(habit.id, todayEpoch)
        val eval = HabitWindowEvaluator.evaluate(habit, existing, now)
        if (!eval.isDoneButtonEnabled) return false

        dao.upsertHabitLog(
            HabitLogEntity(
                id = existing?.id ?: 0L,
                habitId = habit.id,
                epochDay = todayEpoch,
                status = "COMPLETED",
                completedAtMillis = System.currentTimeMillis(),
                occurrenceCount = (existing?.occurrenceCount ?: 0),
                triggerReason = existing?.triggerReason ?: ""
            )
        )
        return true
    }

    suspend fun logBadHabitOccurrence(
        habit: HabitEntity,
        epochDay: Long,
        delta: Int,
        triggerReason: String
    ) {
        val existing = dao.getLogForHabitAndDay(habit.id, epochDay)
        val nextCount = ((existing?.occurrenceCount ?: 0) + delta).coerceAtLeast(0)
        val status = if (nextCount == 0) "COMPLETED" else "IN_PROGRESS"
        dao.upsertHabitLog(
            HabitLogEntity(
                id = existing?.id ?: 0L,
                habitId = habit.id,
                epochDay = epochDay,
                status = status,
                completedAtMillis = if (nextCount == 0) System.currentTimeMillis() else null,
                occurrenceCount = nextCount,
                triggerReason = triggerReason.ifBlank { existing?.triggerReason ?: "" }
            )
        )
    }
}

class WellnessRepository(private val dao: WellnessDao) {
    val workoutLogsFlow: Flow<List<WorkoutLogEntity>> = dao.observeWorkoutLogs()
    val meditationSessionsFlow: Flow<List<MeditationSessionEntity>> = dao.observeMeditationSessions()
    val screenTimeLogsFlow: Flow<List<ScreenTimeLogEntity>> = dao.observeScreenTimeLogs()
    val dailyReviewsFlow: Flow<List<DailyReviewEntity>> = dao.observeDailyReviews()

    suspend fun logWorkoutConfirmed(log: WorkoutLogEntity) {
        dao.insertWorkoutLog(log)
    }

    suspend fun logMeditationSession(session: MeditationSessionEntity) {
        dao.insertMeditationSession(session)
    }

    suspend fun saveScreenTimeLog(log: ScreenTimeLogEntity) {
        dao.upsertScreenTimeLog(log)
    }

    suspend fun saveDailyReview(review: DailyReviewEntity) {
        dao.upsertDailyReview(review)
    }
}
