package com.example

import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.HabitWindowEvaluator
import com.example.domain.HabitWindowStatus
import com.example.domain.PdfSyllabusExtractor
import com.example.domain.StudyScheduler
import com.example.domain.WorkoutPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class Life60DomainTest {

    @Test
    fun habitWindow_strictlyLocksBeforeStart_enablesInsideWindow_andMarksMissedAfter() {
        val habit = HabitEntity(
            id = 1L,
            name = "सुबह 7 बजे पढ़ाई",
            emoji = "📚",
            category = "अध्ययन",
            windowStartMinutes = 7 * 60,
            windowEndMinutes = 8 * 60,
            frequencyType = "DAILY"
        )
        val zone = ZoneId.of("Asia/Kolkata")
        val date = LocalDate.of(2026, 12, 14)

        val before = HabitWindowEvaluator.evaluate(habit, null, ZonedDateTime.of(date, LocalTime.of(6, 55), zone))
        assertEquals(HabitWindowStatus.LOCKED_BEFORE_WINDOW, before.status)
        assertFalse(before.isDoneButtonEnabled)

        val inside = HabitWindowEvaluator.evaluate(habit, null, ZonedDateTime.of(date, LocalTime.of(7, 30), zone))
        assertEquals(HabitWindowStatus.IN_PROGRESS, inside.status)
        assertTrue(inside.isDoneButtonEnabled)

        val after = HabitWindowEvaluator.evaluate(habit, null, ZonedDateTime.of(date, LocalTime.of(8, 5), zone))
        assertEquals(HabitWindowStatus.MISSED, after.status)
        assertFalse(after.isDoneButtonEnabled)

        val completedLog = HabitLogEntity(habitId = 1L, epochDay = date.toEpochDay(), status = "COMPLETED")
        val completed = HabitWindowEvaluator.evaluate(habit, completedLog, ZonedDateTime.of(date, LocalTime.of(8, 10), zone))
        assertEquals(HabitWindowStatus.COMPLETED, completed.status)
    }

    @Test
    fun studyScheduler_distributesAndReschedulesMissedTopicsWithoutLoss() {
        val startEpoch = 20_000L
        val topics = listOf(
            SyllabusTopicEntity(id = 1, subjectKey = "PHYSICS", chapterName = "Ch 1", topicName = "T1", subtopicName = "S1", estimatedMinutes = 45),
            SyllabusTopicEntity(id = 2, subjectKey = "CHEMISTRY", chapterName = "Ch 1", topicName = "T2", subtopicName = "S2", estimatedMinutes = 45),
            SyllabusTopicEntity(id = 3, subjectKey = "BIOLOGY", chapterName = "Ch 1", topicName = "T3", subtopicName = "S3", estimatedMinutes = 45)
        )

        val scheduled = StudyScheduler.scheduleTopicsFor60Days(
            topics = topics,
            startEpochDay = startEpoch,
            dailyAvailableHours = 4f,
            weakSubjectKeys = setOf("PHYSICS")
        )
        assertEquals(3, scheduled.size)
        assertTrue(scheduled.all { it.plannedDayNumber in 1..60 })

        // Simulate Day 5 where Day 1 topics are missed
        val rescheduled = StudyScheduler.rescheduleMissedTopics(
            allTopics = scheduled,
            startEpochDay = startEpoch,
            todayEpochDay = startEpoch + 4,
            dailyAvailableHours = 4f
        )
        assertEquals(3, rescheduled.size)
        assertTrue(rescheduled.all { it.plannedEpochDay >= startEpoch + 4 })
    }

    @Test
    fun pdfTextParser_extractsChaptersTopicsAndSubtopics() {
        val sample = """
            अध्याय 1: वैद्युत आवेश तथा क्षेत्र
            - कूलॉम का नियम
            - गाउस का नियम
            अध्याय 2: स्थिर वैद्युत विभव
            - विभवांतर और धारिता
        """.trimIndent()

        val parsed = PdfSyllabusExtractor.parseStructuredText(sample, "PHYSICS")
        assertEquals(3, parsed.size)
        assertTrue(parsed.any { it.chapterName.contains("अध्याय 1") && it.subtopicName.contains("कूलॉम") })
        assertTrue(parsed.any { it.chapterName.contains("अध्याय 2") && it.subtopicName.contains("धारिता") })
    }

    @Test
    fun workoutPlanner_adaptsSafelyToKneeRestrictions() {
        val plan = WorkoutPlanner.generatePlanForDay(
            dayNumber = 2,
            equipmentCsv = "बिना उपकरण",
            dailyMinutesBudget = 25,
            staminaLevel = "कम (Low)",
            healthRestrictions = "घुटनों में हल्का दर्द"
        )
        assertTrue(plan.exercises.isNotEmpty())
        assertTrue(plan.safetyNote.contains("घुटनों"))
    }
}
