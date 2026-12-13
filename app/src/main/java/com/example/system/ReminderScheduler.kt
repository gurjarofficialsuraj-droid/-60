package com.example.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.AppDatabase
import com.example.domain.HabitWindowEvaluator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

object ReminderScheduler {

    private const val REQ_EVENING_REVIEW = 3001
    private const val REQ_BEDTIME = 3002
    private const val REQ_STUDY = 3003
    private const val REQ_WORKOUT = 3004
    private const val REQ_MEDITATION = 3005
    private const val REQ_HABIT_BASE = 4000

    fun scheduleAllFromDatabase(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            val db = AppDatabase.getInstance(context)
            val profile = db.userProfileDao().getProfileOnce() ?: return@launch
            if (!profile.onboardingCompleted) return@launch

            // 1. Evening Daily Review
            scheduleDailyAlarm(
                context = context,
                requestCode = REQ_EVENING_REVIEW,
                hour = profile.eveningReviewHour,
                minute = profile.eveningReviewMinute,
                title = "शाम की दैनिक समीक्षा का समय 📝",
                body = "आज की पढ़ाई, व्यायाम, ध्यान और आदतों की समीक्षा दर्ज करें ताकि कल की योजना तैयार हो सके।",
                openRoute = "home_review"
            )

            // 2. Bedtime Reminder
            if (profile.bedtimeReminderEnabled) {
                val sleepMins = HabitWindowEvaluator.parseTimeToMinutes(profile.sleepTime, 22 * 60 + 30)
                val remindMins = (sleepMins - 15).coerceAtLeast(0)
                scheduleDailyAlarm(
                    context = context,
                    requestCode = REQ_BEDTIME,
                    hour = remindMins / 60,
                    minute = remindMins % 60,
                    title = "सोने का समय हो रहा है 😴",
                    body = "मोबाइल दूर रखें और समय पर सोएं ताकि कल सुबह ऊर्जावान उठ सकें।",
                    openRoute = "habits"
                )
            }

            // 3. Morning Study Reminder (wakeUp + 90m)
            val wakeMins = HabitWindowEvaluator.parseTimeToMinutes(profile.wakeUpTime, 5 * 60 + 30)
            val studyMins = (wakeMins + 90).coerceAtMost(21 * 60)
            scheduleDailyAlarm(
                context = context,
                requestCode = REQ_STUDY,
                hour = studyMins / 60,
                minute = studyMins % 60,
                title = "आज का अध्ययन सत्र 📚",
                body = "RBSE कक्षा 12 के आज के निर्धारित विषय और टॉपिक शुरू करने का समय है।",
                openRoute = "study"
            )

            // 4. Workout Reminder (wakeUp + 35m)
            val workoutMins = (wakeMins + 35).coerceAtMost(20 * 60)
            scheduleDailyAlarm(
                context = context,
                requestCode = REQ_WORKOUT,
                hour = workoutMins / 60,
                minute = workoutMins % 60,
                title = "फिटनेस व स्टैमिना सत्र 💪",
                body = "आज का हल्का शुरुआती व्यायाम शुरू करें और अपनी ऊर्जा बढ़ाएं।",
                openRoute = "workout"
            )

            // 5. Meditation Reminder (wakeUp + 20m)
            val medMins = (wakeMins + 20).coerceAtMost(21 * 60)
            scheduleDailyAlarm(
                context = context,
                requestCode = REQ_MEDITATION,
                hour = medMins / 60,
                minute = medMins % 60,
                title = "शांत ध्यान का समय 🧘",
                body = "सिर्फ 3-5 मिनट गहरी साँस और एकाग्रता के लिए निकालें।",
                openRoute = "meditation"
            )

            // 6. Individual Habit Reminders
            val habits = db.habitDao().getHabitsOnce().filter { it.isActive }
            habits.forEach { habit ->
                scheduleDailyAlarm(
                    context = context,
                    requestCode = REQ_HABIT_BASE + habit.id.toInt(),
                    hour = habit.reminderHour,
                    minute = habit.reminderMinute,
                    title = "${habit.emoji} आदत अनुस्मारक: ${habit.name}",
                    body = "निर्धारित समय-सीमा (${HabitWindowEvaluator.formatMinutesAsTime(habit.windowStartMinutes)} - ${HabitWindowEvaluator.formatMinutesAsTime(habit.windowEndMinutes)}) में पूरा करें।",
                    openRoute = "habits"
                )
            }
        }
    }

    fun scheduleDailyAlarm(
        context: Context,
        requestCode: Int,
        hour: Int,
        minute: Int,
        title: String,
        body: String,
        openRoute: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = ZonedDateTime.now()
        var target = now.withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val triggerAtMillis = target.toInstant().toEpochMilli()

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("notif_id", requestCode)
            putExtra("title", title)
            putExtra("body", body)
            putExtra("open_route", openRoute)
            putExtra("hour", hour)
            putExtra("minute", minute)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra("notif_id", 9000)
        val title = intent.getStringExtra("title") ?: "LIFE 60 अनुस्मारक"
        val body = intent.getStringExtra("body") ?: "आज के लक्ष्य की जाँच करें।"
        val openRoute = intent.getStringExtra("open_route") ?: "home"
        val hour = intent.getIntExtra("hour", -1)
        val minute = intent.getIntExtra("minute", -1)

        NotificationHelper.showReminderNotification(
            context = context,
            notificationId = notifId,
            title = title,
            body = body,
            openRoute = openRoute
        )

        // Schedule next day's occurrence reliably
        if (hour >= 0 && minute >= 0) {
            ReminderScheduler.scheduleDailyAlarm(
                context = context,
                requestCode = notifId,
                hour = hour,
                minute = minute,
                title = title,
                body = body,
                openRoute = openRoute
            )
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            NotificationHelper.createChannels(context)
            ReminderScheduler.scheduleAllFromDatabase(context)
        }
    }
}
