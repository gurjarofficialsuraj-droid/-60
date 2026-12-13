package com.example.domain

import com.example.data.local.SyllabusTopicEntity
import kotlin.math.max
import kotlin.math.roundToInt

object StudyScheduler {

    data class SyllabusSummary(
        val totalChapters: Int,
        val totalTopics: Int,
        val totalSubtopics: Int,
        val totalEstimatedHours: Float,
        val dailyTopicsTarget: Float,
        val completedTopics: Int
    )

    fun calculateSummary(topics: List<SyllabusTopicEntity>): SyllabusSummary {
        val chapters = topics.map { "${it.subjectKey}::${it.chapterName.trim()}" }.distinct().size
        val distinctTopics = topics.map { "${it.subjectKey}::${it.chapterName}::${it.topicName.trim()}" }.distinct().size
        val totalSubtopics = topics.size
        val totalMinutes = topics.sumOf { it.estimatedMinutes }
        val completed = topics.count { it.isCompleted }
        return SyllabusSummary(
            totalChapters = chapters,
            totalTopics = distinctTopics,
            totalSubtopics = totalSubtopics,
            totalEstimatedHours = (totalMinutes / 60f * 10f).roundToInt() / 10f,
            dailyTopicsTarget = (totalSubtopics / 60f * 10f).roundToInt() / 10f,
            completedTopics = completed
        )
    }

    /**
     * Distributes all syllabus topics/subtopics intelligently across 60 days.
     * Balances subjects per day, prioritizes weak subjects slightly earlier,
     * and reserves weekly revision/test rhythm without overloading any single day.
     */
    fun scheduleTopicsFor60Days(
        topics: List<SyllabusTopicEntity>,
        startEpochDay: Long,
        dailyAvailableHours: Float,
        weakSubjectKeys: Set<String>
    ): List<SyllabusTopicEntity> {
        if (topics.isEmpty()) return emptyList()

        val completed = topics.filter { it.isCompleted }
        val pending = topics.filter { !it.isCompleted }
        if (pending.isEmpty()) return completed

        // Interleave subjects so a single day gets diverse subjects, with weak subjects weighted slightly higher
        val groupedBySubject = pending.groupBy { it.subjectKey }.mapValues { (subject, list) ->
            list.sortedWith(
                compareByDescending<SyllabusTopicEntity> {
                    if (subject in weakSubjectKeys) 1 else 0
                }.thenByDescending {
                    when (it.priority) {
                        "उच्च" -> 3
                        "मध्यम" -> 2
                        else -> 1
                    }
                }.thenBy { it.id }
            ).toMutableList()
        }

        val orderedQueue = mutableListOf<SyllabusTopicEntity>()
        val subjectKeys = groupedBySubject.keys.sortedByDescending { if (it in weakSubjectKeys) 1 else 0 }
        var remaining = true
        while (remaining) {
            remaining = false
            for (key in subjectKeys) {
                val list = groupedBySubject[key] ?: continue
                if (list.isNotEmpty()) {
                    orderedQueue.add(list.removeAt(0))
                    if (key in weakSubjectKeys && list.isNotEmpty()) {
                        // Weak subjects get 2nd slot per round for better spacing
                        orderedQueue.add(list.removeAt(0))
                    }
                    if (list.isNotEmpty()) remaining = true
                }
            }
        }

        val targetMinutesPerDay = max(45, (dailyAvailableHours * 60f).roundToInt())
        val totalPendingMinutes = orderedQueue.sumOf { it.estimatedMinutes }
        val balancedDailyBudget = max(targetMinutesPerDay, (totalPendingMinutes / 52f).roundToInt())

        // Distribute across study days (Days 1..60), reserving Day 7, 14, 21... as lighter weekly test/revision slots
        val dayMinutes = IntArray(61) // index 1..60
        var currentDay = 1
        val scheduled = mutableListOf<SyllabusTopicEntity>()

        for ((index, topic) in orderedQueue.withIndex()) {
            while (currentDay < 60) {
                val isWeeklyTestDay = currentDay % 7 == 0
                val dayCap = if (isWeeklyTestDay) (balancedDailyBudget * 0.6f).roundToInt() else balancedDailyBudget
                if (dayMinutes[currentDay] + topic.estimatedMinutes <= dayCap || dayMinutes[currentDay] == 0) {
                    break
                }
                currentDay++
            }
            val assignedDay = currentDay.coerceIn(1, 60)
            dayMinutes[assignedDay] += topic.estimatedMinutes

            val phase = when {
                assignedDay % 7 == 0 -> "साप्ताहिक परीक्षा व दोहराव"
                index % 5 == 4 -> "पिछले वर्ष के प्रश्न (PYQ)"
                index % 4 == 3 -> "प्रश्न अभ्यास"
                index % 3 == 2 -> "नोट्स बनाना"
                else -> "अवधारणा सीखना"
            }

            scheduled.add(
                topic.copy(
                    plannedDayNumber = assignedDay,
                    plannedEpochDay = startEpochDay + (assignedDay - 1),
                    studyPhase = if (topic.studyPhase.isBlank()) phase else topic.studyPhase
                )
            )
        }

        return completed + scheduled
    }

    /**
     * Automatically reschedules missed (past-due & uncompleted) topics onto today and upcoming days
     * up to Day 60 without dropping any remaining syllabus topic.
     */
    fun rescheduleMissedTopics(
        allTopics: List<SyllabusTopicEntity>,
        startEpochDay: Long,
        todayEpochDay: Long,
        dailyAvailableHours: Float
    ): List<SyllabusTopicEntity> {
        if (allTopics.isEmpty()) return emptyList()

        val hasMissed = allTopics.any { !it.isCompleted && it.plannedEpochDay in 1 until todayEpochDay }
        if (!hasMissed) return allTopics

        val completed = allTopics.filter { it.isCompleted }
        val futureOrToday = allTopics.filter { !it.isCompleted && it.plannedEpochDay >= todayEpochDay }
        val missed = allTopics.filter { !it.isCompleted && it.plannedEpochDay < todayEpochDay }

        val currentDayIndex = ((todayEpochDay - startEpochDay).toInt() + 1).coerceIn(1, 60)
        val remainingDaysCount = (60 - currentDayIndex + 1).coerceAtLeast(1)

        // Merge missed topics at the front of remaining pending topics and distribute cleanly from today..Day 60
        val combinedPending = missed + futureOrToday
        val totalMinutes = combinedPending.sumOf { it.estimatedMinutes }
        val targetDaily = max((dailyAvailableHours * 60f).roundToInt(), (totalMinutes.toFloat() / remainingDaysCount).roundToInt())

        val dayLoad = mutableMapOf<Int, Int>()
        var dayCursor = currentDayIndex
        val updatedPending = combinedPending.map { topic ->
            while (dayCursor < 60 && (dayLoad[dayCursor] ?: 0) >= targetDaily && (dayLoad[dayCursor] ?: 0) > 0) {
                dayCursor++
            }
            val assignedDay = dayCursor.coerceIn(currentDayIndex, 60)
            dayLoad[assignedDay] = (dayLoad[assignedDay] ?: 0) + topic.estimatedMinutes
            topic.copy(
                plannedDayNumber = assignedDay,
                plannedEpochDay = startEpochDay + (assignedDay - 1)
            )
        }

        return completed + updatedPending
    }
}
