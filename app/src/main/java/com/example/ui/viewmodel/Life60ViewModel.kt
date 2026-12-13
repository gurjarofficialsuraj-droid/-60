package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.Life60App
import com.example.data.local.DailyReviewEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.MeditationSessionEntity
import com.example.data.local.ScreenTimeLogEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.SubjectType
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.UploadedDocumentEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WorkoutLogEntity
import com.example.domain.BackupManager
import com.example.domain.DailyWorkoutPlan
import com.example.domain.EvaluatedHabit
import com.example.domain.HabitWindowEvaluator
import com.example.domain.ParsedSyllabusResult
import com.example.domain.PdfSyllabusExtractor
import com.example.domain.StudyScheduler
import com.example.domain.WorkoutPlanner
import com.example.system.ActiveTimerKind
import com.example.system.ActiveTimerState
import com.example.system.DeviceScreenTimeReport
import com.example.system.ReminderScheduler
import com.example.system.ScreenTimeManager
import com.example.system.TimerStateHolder
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

data class Life60UiState(
    val isLoading: Boolean = true,
    val profile: UserProfileEntity? = null,
    val now: ZonedDateTime = ZonedDateTime.now(),
    val currentDayNumber: Int = 1,
    val topics: List<SyllabusTopicEntity> = emptyList(),
    val todayTopics: List<SyllabusTopicEntity> = emptyList(),
    val syllabusSummary: StudyScheduler.SyllabusSummary = StudyScheduler.SyllabusSummary(0, 0, 0, 0f, 0f, 0),
    val studySessions: List<StudySessionEntity> = emptyList(),
    val uploadedDocs: List<UploadedDocumentEntity> = emptyList(),
    val workoutPlanToday: DailyWorkoutPlan? = null,
    val workoutLogs: List<WorkoutLogEntity> = emptyList(),
    val meditationSessions: List<MeditationSessionEntity> = emptyList(),
    val evaluatedGoodHabits: List<EvaluatedHabit> = emptyList(),
    val badHabits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val screenTimeReport: DeviceScreenTimeReport = DeviceScreenTimeReport(false, 0, 0, emptyList()),
    val screenTimeLogs: List<ScreenTimeLogEntity> = emptyList(),
    val dailyReviews: List<DailyReviewEntity> = emptyList(),
    val timerState: ActiveTimerState = ActiveTimerState(),
    val pendingParsedSyllabus: ParsedSyllabusResult? = null,
    val pendingParsedSubject: SubjectType = SubjectType.PHYSICS,
    val statusBannerMessage: String? = null
)

class Life60ViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as Life60App
    private val container = app.container

    private val _now = MutableStateFlow(ZonedDateTime.now())
    private val _screenTime = MutableStateFlow(ScreenTimeManager.readDeviceUsageReport(app))
    private val _pendingParsed = MutableStateFlow<Pair<SubjectType, ParsedSyllabusResult>?>(null)
    private val _bannerMessage = MutableStateFlow<String?>(null)

    private data class CoreBundle(
        val profile: UserProfileEntity?,
        val topics: List<SyllabusTopicEntity>,
        val sessions: List<StudySessionEntity>,
        val docs: List<UploadedDocumentEntity>,
        val workouts: List<WorkoutLogEntity>
    )

    private data class SecondaryBundle(
        val meditations: List<MeditationSessionEntity>,
        val habits: List<HabitEntity>,
        val habitLogs: List<HabitLogEntity>,
        val screenLogs: List<ScreenTimeLogEntity>,
        val reviews: List<DailyReviewEntity>
    )

    private val coreFlow = combine(
        container.profileRepository.profileFlow,
        container.studyRepository.allTopicsFlow,
        container.studyRepository.studySessionsFlow,
        container.studyRepository.uploadedDocsFlow,
        container.wellnessRepository.workoutLogsFlow
    ) { profile, topics, sessions, docs, workouts ->
        CoreBundle(profile, topics, sessions, docs, workouts)
    }

    private val secondaryFlow = combine(
        container.wellnessRepository.meditationSessionsFlow,
        container.habitRepository.habitsFlow,
        container.habitRepository.habitLogsFlow,
        container.wellnessRepository.screenTimeLogsFlow,
        container.wellnessRepository.dailyReviewsFlow
    ) { meditations, habits, habitLogs, screenLogs, reviews ->
        SecondaryBundle(meditations, habits, habitLogs, screenLogs, reviews)
    }

    val uiState: StateFlow<Life60UiState> = combine(
        coreFlow,
        secondaryFlow,
        _now,
        TimerStateHolder.state,
        combine(_screenTime, _pendingParsed, _bannerMessage) { a, b, c -> Triple(a, b, c) }
    ) { core, sec, now, timer, extras ->
        val profile = core.profile
        val today = now.toLocalDate()
        val todayEpoch = today.toEpochDay()
        val startEpoch = if ((profile?.challengeStartEpochDay ?: 0L) > 0L) {
            profile!!.challengeStartEpochDay
        } else {
            todayEpoch
        }
        val dayNumber = ((todayEpoch - startEpoch).toInt() + 1).coerceIn(1, 60)

        val todayTopics = core.topics.filter {
            it.plannedDayNumber == dayNumber || (!it.isCompleted && it.plannedEpochDay in 1..todayEpoch)
        }

        val todayLogsMap = sec.habitLogs
            .filter { it.epochDay == todayEpoch }
            .associateBy { it.habitId }

        val goodHabits = sec.habits.filter { it.isActive && !it.isBadHabitReduction }
            .map { habit -> HabitWindowEvaluator.evaluate(habit, todayLogsMap[habit.id], now) }

        val badHabits = sec.habits.filter { it.isActive && it.isBadHabitReduction }

        val workoutPlan = profile?.let {
            WorkoutPlanner.generatePlanForDay(
                dayNumber = dayNumber,
                equipmentCsv = it.equipmentCsv,
                dailyMinutesBudget = it.dailyExerciseMinutes,
                staminaLevel = it.staminaLevel,
                healthRestrictions = it.healthRestrictions
            )
        }

        Life60UiState(
            isLoading = false,
            profile = profile,
            now = now,
            currentDayNumber = dayNumber,
            topics = core.topics,
            todayTopics = todayTopics,
            syllabusSummary = StudyScheduler.calculateSummary(core.topics),
            studySessions = core.sessions,
            uploadedDocs = core.docs,
            workoutPlanToday = workoutPlan,
            workoutLogs = core.workouts,
            meditationSessions = sec.meditations,
            evaluatedGoodHabits = goodHabits,
            badHabits = badHabits,
            habitLogs = sec.habitLogs,
            screenTimeReport = extras.first,
            screenTimeLogs = sec.screenLogs,
            dailyReviews = sec.reviews,
            timerState = timer,
            pendingParsedSubject = extras.second?.first ?: SubjectType.PHYSICS,
            pendingParsedSyllabus = extras.second?.second,
            statusBannerMessage = extras.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Life60UiState()
    )

    init {
        startClockAndMaintenance()
    }

    private fun startClockAndMaintenance() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val profile = container.profileRepository.getProfileOnce()
            if (profile != null && profile.onboardingCompleted) {
                val startEpoch = if (profile.challengeStartEpochDay > 0L) profile.challengeStartEpochDay else today.toEpochDay()
                container.habitRepository.syncPastMissedHabits(startEpoch, today)
                container.studyRepository.autoRescheduleMissedIfNeeded(
                    startEpochDay = startEpoch,
                    todayEpochDay = today.toEpochDay(),
                    dailyAvailableHours = profile.availableStudyHours
                )
            }
            while (true) {
                delay(15_000L)
                _now.value = ZonedDateTime.now()
            }
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    fun completeOnboarding(draft: UserProfileEntity) {
        viewModelScope.launch {
            val todayEpoch = LocalDate.now().toEpochDay()
            val finalProfile = draft.copy(
                id = 1,
                onboardingCompleted = true,
                challengeStartEpochDay = if (draft.challengeStartEpochDay > 0L) draft.challengeStartEpochDay else todayEpoch
            )
            container.profileRepository.saveProfile(finalProfile)
            container.habitRepository.seedSuggestedHabitsIfEmpty(
                wakeUpTime = finalProfile.wakeUpTime,
                sleepTime = finalProfile.sleepTime,
                startEpochDay = finalProfile.challengeStartEpochDay
            )
            // Also seed user's custom desired bad habit reduction if specified
            if (finalProfile.badHabitsToReduce.isNotBlank()) {
                val existing = container.habitRepository.habitsFlow
                val badName = finalProfile.badHabitsToReduce.split(",", "।").firstOrNull()?.trim().orEmpty()
                if (badName.length >= 3) {
                    val already = uiState.value.badHabits.any { it.name.equals(badName, ignoreCase = true) }
                    if (!already) {
                        container.habitRepository.addOrUpdateHabit(
                            HabitEntity(
                                name = badName,
                                emoji = "📵",
                                category = "बुरी आदत नियंत्रण",
                                isBadHabitReduction = true,
                                reminderHour = 20,
                                reminderMinute = 30,
                                windowStartMinutes = 6 * 60,
                                windowEndMinutes = 23 * 60,
                                targetLabel = "कम करने का लक्ष्य",
                                createdEpochDay = finalProfile.challengeStartEpochDay
                            )
                        )
                    }
                }
            }
            ReminderScheduler.scheduleAllFromDatabase(app)
            _bannerMessage.value = "बधाई हो ${finalProfile.fullName}! आपकी 60-दिन की LIFE 60 यात्रा शुरू हो गई है।"
        }
    }

    fun updateProfile(updated: UserProfileEntity) {
        viewModelScope.launch {
            container.profileRepository.saveProfile(updated)
            val startEpoch = if (updated.challengeStartEpochDay > 0L) updated.challengeStartEpochDay else LocalDate.now().toEpochDay()
            val weakSet = updated.weakSubjectsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
            container.studyRepository.rescheduleAll(startEpoch, updated.availableStudyHours, weakSet)
            ReminderScheduler.scheduleAllFromDatabase(app)
            _bannerMessage.value = "प्रोफ़ाइल और दैनिक समय-सारिणी अपडेट की गई।"
        }
    }

    // --- Syllabus & PDF ---
    fun uploadPdfDocument(uri: Uri, subject: SubjectType, docType: String) {
        viewModelScope.launch {
            val fileName = resolveDisplayName(uri) ?: "${subject.key}_RBSE.pdf"
            val result = container.studyRepository.copyPdfAndExtractSyllabus(
                context = app,
                uri = uri,
                fileName = fileName,
                subjectKey = subject.key,
                docType = docType
            )
            if (docType == "SYLLABUS") {
                if (result.topics.isEmpty()) {
                    _bannerMessage.value = "इस PDF में पढ़ने योग्य टेक्स्ट नहीं मिला (संभवतः स्कैन की गई छवि है)। कृपया पाठ कॉपी-पेस्ट करें या मैन्युअल टॉपिक जोड़ें।"
                } else {
                    _pendingParsed.value = subject to result
                }
            } else {
                _bannerMessage.value = "${subject.hindiName} की पाठ्यपुस्तक PDF सहेजी गई।"
            }
        }
    }

    fun parsePastedSyllabusText(rawText: String, subject: SubjectType) {
        val topics = PdfSyllabusExtractor.parseStructuredText(rawText, subject.key)
        if (topics.isEmpty()) {
            _bannerMessage.value = "टेक्स्ट से कोई टॉपिक नहीं बन सका। प्रत्येक पंक्ति में अध्याय या टॉपिक लिखें।"
        } else {
            _pendingParsed.value = subject to ParsedSyllabusResult(rawText, topics, false)
        }
    }

    fun dismissPendingParsed() {
        _pendingParsed.value = null
    }

    fun confirmAndSaveParsedTopics(topicsToSave: List<SyllabusTopicEntity>) {
        viewModelScope.launch {
            val profile = uiState.value.profile ?: UserProfileEntity()
            val startEpoch = if (profile.challengeStartEpochDay > 0L) profile.challengeStartEpochDay else LocalDate.now().toEpochDay()
            val weakSet = profile.weakSubjectsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
            container.studyRepository.addTopicsAndReschedule(
                newTopics = topicsToSave,
                startEpochDay = startEpoch,
                dailyAvailableHours = profile.availableStudyHours,
                weakSubjects = weakSet
            )
            _pendingParsed.value = null
            _bannerMessage.value = "${topicsToSave.size} टॉपिक 60-दिन की योजना में जोड़ दिए गए।"
        }
    }

    fun addManualTopic(
        subject: SubjectType,
        chapterName: String,
        topicName: String,
        subtopicName: String,
        estimatedMinutes: Int,
        difficulty: String,
        priority: String
    ) {
        viewModelScope.launch {
            val profile = uiState.value.profile ?: UserProfileEntity()
            val startEpoch = if (profile.challengeStartEpochDay > 0L) profile.challengeStartEpochDay else LocalDate.now().toEpochDay()
            val weakSet = profile.weakSubjectsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
            val entity = SyllabusTopicEntity(
                subjectKey = subject.key,
                chapterName = chapterName.trim(),
                topicName = topicName.trim(),
                subtopicName = subtopicName.trim().ifBlank { topicName.trim() },
                estimatedMinutes = estimatedMinutes.coerceIn(10, 180),
                difficulty = difficulty,
                priority = priority
            )
            container.studyRepository.addTopicsAndReschedule(
                newTopics = listOf(entity),
                startEpochDay = startEpoch,
                dailyAvailableHours = profile.availableStudyHours,
                weakSubjects = weakSet
            )
            _bannerMessage.value = "नया टॉपिक जोड़ा गया और समय-सारिणी अपडेट हुई।"
        }
    }

    fun updateTopic(topic: SyllabusTopicEntity) {
        viewModelScope.launch {
            container.studyRepository.updateTopic(topic)
        }
    }

    fun deleteTopic(topic: SyllabusTopicEntity) {
        viewModelScope.launch {
            container.studyRepository.deleteTopic(topic)
            _bannerMessage.value = "टॉपिक हटाया गया।"
        }
    }

    fun deleteUploadedDoc(doc: UploadedDocumentEntity) {
        viewModelScope.launch {
            container.studyRepository.deleteUploadedDocument(doc)
        }
    }

    fun toggleTopicCompleted(topic: SyllabusTopicEntity) {
        viewModelScope.launch {
            val next = !topic.isCompleted
            container.studyRepository.updateTopic(
                topic.copy(
                    isCompleted = next,
                    completedAtMillis = if (next) System.currentTimeMillis() else null
                )
            )
        }
    }

    fun toggleTopicRevised(topic: SyllabusTopicEntity) {
        viewModelScope.launch {
            container.studyRepository.updateTopic(topic.copy(isRevised = !topic.isRevised))
        }
    }

    fun toggleTopicPractice(topic: SyllabusTopicEntity) {
        viewModelScope.launch {
            container.studyRepository.updateTopic(topic.copy(isPracticeDone = !topic.isPracticeDone))
        }
    }

    fun saveTopicNotes(topic: SyllabusTopicEntity, notes: String) {
        viewModelScope.launch {
            container.studyRepository.updateTopic(topic.copy(notes = notes))
            _bannerMessage.value = "नोट्स सहेजे गए।"
        }
    }

    fun rescheduleMissedTopicsNow() {
        viewModelScope.launch {
            val profile = uiState.value.profile ?: return@launch
            val startEpoch = if (profile.challengeStartEpochDay > 0L) profile.challengeStartEpochDay else LocalDate.now().toEpochDay()
            container.studyRepository.autoRescheduleMissedIfNeeded(
                startEpochDay = startEpoch,
                todayEpochDay = LocalDate.now().toEpochDay(),
                dailyAvailableHours = profile.availableStudyHours
            )
            _bannerMessage.value = "छूटे हुए टॉपिक बिना किसी कटौती के आगे पुनर्व्यवस्थित किए गए।"
        }
    }

    // --- Timers ---
    fun startStudyTimer(topic: SyllabusTopicEntity) {
        TimerStateHolder.startTimer(
            context = app,
            kind = ActiveTimerKind.STUDY,
            itemId = topic.id,
            title = "${SubjectType.fromKey(topic.subjectKey).shortName}: ${topic.subtopicName}",
            durationSeconds = topic.estimatedMinutes * 60
        )
    }

    fun finishAndSaveStudyTimer(topic: SyllabusTopicEntity, notes: String) {
        val elapsed = uiState.value.timerState.elapsedSeconds
        TimerStateHolder.stopTimer(app)
        if (elapsed > 0) {
            viewModelScope.launch {
                container.studyRepository.logStudySession(
                    topic = topic,
                    durationSeconds = elapsed,
                    notes = notes,
                    epochDay = LocalDate.now().toEpochDay()
                )
                _bannerMessage.value = "अध्ययन समय (${(elapsed + 30) / 60} मिनट) सहेजा गया।"
            }
        }
    }

    fun startWorkoutExerciseTimer(exerciseIdHash: Long, name: String, seconds: Int) {
        TimerStateHolder.startTimer(
            context = app,
            kind = ActiveTimerKind.WORKOUT_EXERCISE,
            itemId = exerciseIdHash,
            title = name,
            durationSeconds = seconds
        )
    }

    fun startWorkoutRestTimer(exerciseIdHash: Long, nextExerciseName: String, seconds: Int) {
        TimerStateHolder.startTimer(
            context = app,
            kind = ActiveTimerKind.WORKOUT_REST,
            itemId = exerciseIdHash,
            title = "अगला: $nextExerciseName",
            durationSeconds = seconds
        )
    }

    fun startMeditationTimer(techniqueName: String, minutes: Int) {
        TimerStateHolder.startTimer(
            context = app,
            kind = ActiveTimerKind.MEDITATION,
            itemId = minutes.toLong(),
            title = techniqueName,
            durationSeconds = minutes * 60
        )
    }

    fun pauseTimer() = TimerStateHolder.pauseTimer(app)
    fun resumeTimer() = TimerStateHolder.resumeTimer(app)
    fun stopTimer() = TimerStateHolder.stopTimer(app)

    // --- Workout & Meditation ---
    fun confirmWorkoutCompleted(
        plan: DailyWorkoutPlan,
        completedCount: Int,
        actualMinutes: Int,
        energyNote: String
    ) {
        viewModelScope.launch {
            TimerStateHolder.stopTimer(app)
            container.wellnessRepository.logWorkoutConfirmed(
                WorkoutLogEntity(
                    epochDay = LocalDate.now().toEpochDay(),
                    dayNumber = plan.dayNumber,
                    planTitle = plan.title,
                    exercisesCompletedCount = completedCount,
                    totalExercisesCount = plan.exercises.size,
                    actualMinutes = actualMinutes.coerceAtLeast(1),
                    userConfirmedComplete = true,
                    energyNote = energyNote
                )
            )
            _bannerMessage.value = "शाबाश! आज का व्यायाम आपकी पुष्टि के साथ दर्ज हो गया।"
        }
    }

    fun saveMeditationSession(
        techniqueName: String,
        plannedMinutes: Int,
        actualSeconds: Int,
        moodAfter: String
    ) {
        viewModelScope.launch {
            TimerStateHolder.stopTimer(app)
            container.wellnessRepository.logMeditationSession(
                MeditationSessionEntity(
                    epochDay = LocalDate.now().toEpochDay(),
                    techniqueName = techniqueName,
                    plannedMinutes = plannedMinutes,
                    actualSeconds = actualSeconds.coerceAtLeast(60),
                    moodAfter = moodAfter
                )
            )
            _bannerMessage.value = "ध्यान सत्र सफलतापूर्वक सहेजा गया।"
        }
    }

    // --- Habits & Bad Habits ---
    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val todayEpoch = LocalDate.now().toEpochDay()
            val toSave = if (habit.createdEpochDay == 0L) habit.copy(createdEpochDay = todayEpoch) else habit
            container.habitRepository.addOrUpdateHabit(toSave)
            ReminderScheduler.scheduleAllFromDatabase(app)
            _bannerMessage.value = "${toSave.emoji} '${toSave.name}' सहेजी गई।"
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            container.habitRepository.deleteHabit(habit)
            _bannerMessage.value = "आदत हटाई गई।"
        }
    }

    fun completeHabitToday(habit: HabitEntity) {
        viewModelScope.launch {
            val ok = container.habitRepository.completeHabitIfAllowed(habit, ZonedDateTime.now())
            _now.value = ZonedDateTime.now()
            if (!ok) {
                _bannerMessage.value = "यह आदत अभी लॉक है या समय-सीमा समाप्त हो चुकी है।"
            } else {
                _bannerMessage.value = "${habit.emoji} '${habit.name}' पूर्ण!"
            }
        }
    }

    fun logBadHabitOccurrence(habit: HabitEntity, delta: Int, triggerReason: String) {
        viewModelScope.launch {
            container.habitRepository.logBadHabitOccurrence(
                habit = habit,
                epochDay = LocalDate.now().toEpochDay(),
                delta = delta,
                triggerReason = triggerReason
            )
        }
    }

    // --- Screen Time & Daily Review ---
    fun refreshDeviceScreenTime() {
        _screenTime.value = ScreenTimeManager.readDeviceUsageReport(app)
    }

    fun saveManualScreenTime(totalMinutes: Int, scrollingMinutes: Int, goalMinutes: Int, note: String) {
        viewModelScope.launch {
            container.wellnessRepository.saveScreenTimeLog(
                ScreenTimeLogEntity(
                    epochDay = LocalDate.now().toEpochDay(),
                    manualTotalMinutes = totalMinutes.coerceAtLeast(0),
                    manualScrollingMinutes = scrollingMinutes.coerceAtLeast(0),
                    goalMinutes = goalMinutes.coerceAtLeast(10),
                    note = note
                )
            )
            uiState.value.profile?.let {
                container.profileRepository.saveProfile(it.copy(dailyScrollGoalMinutes = goalMinutes))
            }
            _bannerMessage.value = "स्क्रीन-टाइम रिकॉर्ड सहेजा गया।"
        }
    }

    fun saveDailyReview(review: DailyReviewEntity) {
        viewModelScope.launch {
            container.wellnessRepository.saveDailyReview(review)
            val profile = uiState.value.profile
            if (profile != null) {
                val startEpoch = if (profile.challengeStartEpochDay > 0L) profile.challengeStartEpochDay else LocalDate.now().toEpochDay()
                // Prepare tomorrow's plan by rescheduling any uncompleted/missed topics smoothly
                container.studyRepository.autoRescheduleMissedIfNeeded(
                    startEpochDay = startEpoch,
                    todayEpochDay = LocalDate.now().plusDays(1).toEpochDay(),
                    dailyAvailableHours = profile.availableStudyHours
                )
            }
            _bannerMessage.value = "दैनिक समीक्षा सहेजी गई और कल की योजना तैयार कर दी गई!"
        }
    }

    // --- Backup & Restore ---
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val res = BackupManager.exportToUri(app, container.database, uri)
            _bannerMessage.value = res.fold(
                onSuccess = { count -> "बैकअप सफलतापूर्वक निर्यात किया गया ($count रिकॉर्ड)।" },
                onFailure = { err -> "निर्यात विफल: ${err.message}" }
            )
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val res = BackupManager.importFromUri(app, container.database, uri)
            _bannerMessage.value = res.fold(
                onSuccess = { msg ->
                    ReminderScheduler.scheduleAllFromDatabase(app)
                    msg
                },
                onFailure = { err -> "पुनर्स्थापना विफल: ${err.message}" }
            )
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            app.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()
    }
}
