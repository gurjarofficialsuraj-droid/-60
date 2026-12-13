package com.example.domain

import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import java.time.DayOfWeek
import java.time.ZonedDateTime

enum class HabitWindowStatus(val hindiLabel: String) {
    NOT_SCHEDULED_TODAY("आज के लिए निर्धारित नहीं"),
    LOCKED_BEFORE_WINDOW("लॉक है (समय से पहले)"),
    IN_PROGRESS("अभी सक्रिय (चालू)"),
    COMPLETED("पूर्ण"),
    MISSED("चूक गया")
}

data class EvaluatedHabit(
    val habit: HabitEntity,
    val log: HabitLogEntity?,
    val status: HabitWindowStatus,
    val isDoneButtonEnabled: Boolean,
    val windowText: String,
    val statusHelperText: String
)

object HabitWindowEvaluator {

    fun isScheduledOnDay(habit: HabitEntity, dayOfWeek: DayOfWeek): Boolean {
        if (habit.frequencyType == "DAILY") return true
        val bitIndex = dayOfWeek.value - 1 // Monday=0 .. Sunday=6
        return (habit.weekdaysMask and (1 shl bitIndex)) != 0
    }

    fun formatMinutesAsTime(totalMinutes: Int): String {
        val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val period = if (hour24 < 12) "सुबह" else if (hour24 < 17) "दोपहर" else if (hour24 < 20) "शाम" else "रात"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format("%s %d:%02d", period, hour12, minute)
    }

    fun formatMinutes24(totalMinutes: Int): String {
        val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
        return String.format("%02d:%02d", clamped / 60, clamped % 60)
    }

    /**
     * Strictly enforces the habit completion window using real device time:
     * - Locked before windowStartMinutes (no early completion allowed)
     * - Active between [windowStartMinutes, windowEndMinutes]
     * - Marked MISSED after windowEndMinutes if not already COMPLETED (never silently auto-completed)
     */
    fun evaluate(
        habit: HabitEntity,
        log: HabitLogEntity?,
        now: ZonedDateTime
    ): EvaluatedHabit {
        val windowText = "${formatMinutesAsTime(habit.windowStartMinutes)} - ${formatMinutesAsTime(habit.windowEndMinutes)}"

        if (!isScheduledOnDay(habit, now.dayOfWeek)) {
            return EvaluatedHabit(
                habit = habit,
                log = log,
                status = HabitWindowStatus.NOT_SCHEDULED_TODAY,
                isDoneButtonEnabled = false,
                windowText = windowText,
                statusHelperText = "आज के सप्ताह-दिन में यह आदत निर्धारित नहीं है"
            )
        }

        if (log?.status == "COMPLETED") {
            return EvaluatedHabit(
                habit = habit,
                log = log,
                status = HabitWindowStatus.COMPLETED,
                isDoneButtonEnabled = false,
                windowText = windowText,
                statusHelperText = "शाबाश! आपने समय-सीमा के भीतर इसे पूरा किया"
            )
        }

        val nowMinutes = now.hour * 60 + now.minute
        val start = habit.windowStartMinutes
        val end = habit.windowEndMinutes

        return when {
            nowMinutes < start -> {
                val minsLeft = start - nowMinutes
                val hrs = minsLeft / 60
                val rem = minsLeft % 60
                val leftStr = if (hrs > 0) "${hrs} घंटे ${rem} मिनट में खुलेगा" else "${rem} मिनट में खुलेगा"
                EvaluatedHabit(
                    habit = habit,
                    log = log,
                    status = HabitWindowStatus.LOCKED_BEFORE_WINDOW,
                    isDoneButtonEnabled = false,
                    windowText = windowText,
                    statusHelperText = "समय से पहले लॉक • $leftStr"
                )
            }
            nowMinutes <= end -> {
                val minsLeft = end - nowMinutes
                EvaluatedHabit(
                    habit = habit,
                    log = log,
                    status = HabitWindowStatus.IN_PROGRESS,
                    isDoneButtonEnabled = true,
                    windowText = windowText,
                    statusHelperText = "समय-सीमा खुली है • ${minsLeft} मिनट शेष"
                )
            }
            else -> {
                EvaluatedHabit(
                    habit = habit,
                    log = log,
                    status = HabitWindowStatus.MISSED,
                    isDoneButtonEnabled = false,
                    windowText = windowText,
                    statusHelperText = "निर्धारित समय समाप्त हो गया (चूक गया)"
                )
            }
        }
    }

    fun suggestEmoji(habitName: String): String {
        val lower = habitName.lowercase()
        return when {
            listOf("पानी", "जल", "water", "drink", "hydrate").any { it in lower } -> "💧"
            listOf("उठ", "जाग", "सुबह", "wake", "morning").any { it in lower } -> "🌅"
            listOf("पढ़", "अध्ययन", "study", "पाठ", "रिवीजन", "दोहरा").any { it in lower } -> "📚"
            listOf("व्यायाम", "कसरत", "वर्कआउट", "दौड़", "workout", "exercise", "gym").any { it in lower } -> "💪"
            listOf("ध्यान", "मेडिटेशन", "योग", "साँस", "meditation", "breath").any { it in lower } -> "🧘"
            listOf("किताब", "पुस्तक", "read", "book").any { it in lower } -> "📖"
            listOf("सोना", "नींद", "sleep", "बिस्तर").any { it in lower } -> "😴"
            listOf("स्क्रॉल", "मोबाइल", "फोन", "रील", "scroll", "phone", "social").any { it in lower } -> "📵"
            listOf("स्वच्छ", "ब्रश", "नहा", "hygiene", "clean").any { it in lower } -> "🪥"
            listOf("भोजन", "खाना", "नाश्ता", "फल", "diet", "food").any { it in lower } -> "🥗"
            listOf("लिख", "डायरी", "नोट", "journal", "write").any { it in lower } -> "✍️"
            else -> "✨"
        }
    }

    fun parseTimeToMinutes(hhmm: String, fallbackMinutes: Int): Int {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return fallbackMinutes
        val h = parts[0].toIntOrNull() ?: return fallbackMinutes
        val m = parts[1].toIntOrNull() ?: return fallbackMinutes
        return (h.coerceIn(0, 23) * 60) + m.coerceIn(0, 59)
    }

    fun defaultSuggestedHabits(
        wakeUpTime: String,
        sleepTime: String,
        startEpochDay: Long
    ): List<HabitEntity> {
        val wakeMins = parseTimeToMinutes(wakeUpTime, 5 * 60 + 30)
        val sleepMins = parseTimeToMinutes(sleepTime, 22 * 60 + 30)

        return listOf(
            HabitEntity(
                name = "समय पर उठना",
                emoji = "🌅",
                category = "सुबह की दिनचर्या",
                reminderHour = wakeMins / 60,
                reminderMinute = wakeMins % 60,
                windowStartMinutes = wakeMins,
                windowEndMinutes = (wakeMins + 60).coerceAtMost(23 * 60 + 50),
                targetLabel = "निर्धारित समय पर उठें",
                createdEpochDay = startEpochDay
            ),
            HabitEntity(
                name = "पानी पीना (8 गिलास लक्ष्य)",
                emoji = "💧",
                category = "स्वास्थ्य",
                reminderHour = 8,
                reminderMinute = 0,
                windowStartMinutes = wakeMins,
                windowEndMinutes = 21 * 60,
                targetLabel = "दिनभर में पर्याप्त जल",
                targetCount = 8,
                createdEpochDay = startEpochDay
            ),
            HabitEntity(
                name = "स्वच्छता बनाए रखना (ब्रश व स्नान)",
                emoji = "🪥",
                category = "स्वास्थ्य",
                reminderHour = ((wakeMins + 20) / 60).coerceAtMost(23),
                reminderMinute = (wakeMins + 20) % 60,
                windowStartMinutes = wakeMins,
                windowEndMinutes = (wakeMins + 120).coerceAtMost(23 * 60 + 50),
                targetLabel = "प्रातः दैनिक स्वच्छता",
                createdEpochDay = startEpochDay
            ),
            HabitEntity(
                name = "व्यायाम करना",
                emoji = "💪",
                category = "फिटनेस",
                reminderHour = ((wakeMins + 45) / 60).coerceAtMost(23),
                reminderMinute = (wakeMins + 45) % 60,
                windowStartMinutes = wakeMins + 30,
                windowEndMinutes = 20 * 60,
                targetLabel = "दैनिक फिटनेस सत्र",
                createdEpochDay = startEpochDay
            ),
            HabitEntity(
                name = "ध्यान (Meditation)",
                emoji = "🧘",
                category = "मानसिक शांति",
                reminderHour = ((wakeMins + 90) / 60).coerceAtMost(23),
                reminderMinute = (wakeMins + 90) % 60,
                windowStartMinutes = wakeMins,
                windowEndMinutes = 22 * 60,
                targetLabel = "कम से कम 3-5 मिनट",
                createdEpochDay = startEpochDay
            ),
            HabitEntity(
                name = "बिना भटकाव के पढ़ाई",
                emoji = "📚",
                category = "अध्ययन",
                reminderHour = 18,
                reminderMinute = 30,
                windowStartMinutes = 6 * 60,
                windowEndMinutes = 22 * 60,
                targetLabel = "फोकस अध्ययन सत्र",
                createdEpochDay = startEpochDay
            ),
            HabitEntity(
                name = "किताबें पढ़ना (अतिरिक्त ज्ञान)",
                emoji = "📖",
                category = "अध्ययन",
                reminderHour = 17,
                reminderMinute = 0,
                windowStartMinutes = 12 * 60,
                windowEndMinutes = 22 * 60,
                targetLabel = "15 मिनट पठन",
                createdEpochDay = startEpochDay
            ),
            HabitEntity(
                name = "दैनिक पाठ का दोहराव",
                emoji = "🔁",
                category = "अध्ययन",
                reminderHour = 20,
                reminderMinute = 30,
                windowStartMinutes = 18 * 60,
                windowEndMinutes = 23 * 60,
                targetLabel = "आज पढ़े पाठ दोहराएं",
                createdEpochDay = startEpochDay
            ),
            HabitEntity(
                name = "स्क्रॉलिंग कम करना",
                emoji = "📵",
                category = "डिजिटल अनुशासन",
                isBadHabitReduction = true,
                reminderHour = 20,
                reminderMinute = 0,
                windowStartMinutes = 18 * 60,
                windowEndMinutes = 23 * 60 + 30,
                targetLabel = "अनावश्यक स्क्रॉलिंग से बचें",
                createdEpochDay = startEpochDay
            ),
            HabitEntity(
                name = "समय पर सोना",
                emoji = "😴",
                category = "नींद व विश्राम",
                reminderHour = ((sleepMins - 15).coerceAtLeast(0)) / 60,
                reminderMinute = ((sleepMins - 15).coerceAtLeast(0)) % 60,
                windowStartMinutes = (sleepMins - 30).coerceAtLeast(19 * 60),
                windowEndMinutes = (sleepMins + 30).coerceAtMost(23 * 60 + 59),
                targetLabel = "पर्याप्त 7-8 घंटे नींद",
                createdEpochDay = startEpochDay
            )
        )
    }
}
