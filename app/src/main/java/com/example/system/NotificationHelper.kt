package com.example.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {

    const val CHANNEL_TIMER = "life60_timer_channel"
    const val CHANNEL_REMINDERS = "life60_reminders_channel"
    const val CHANNEL_ALERTS = "life60_alerts_channel"

    const val NOTIF_ID_ACTIVE_TIMER = 1001
    const val NOTIF_ID_TIMER_DONE = 1002

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return

            val timerChannel = NotificationChannel(
                CHANNEL_TIMER,
                "चलता हुआ टाइमर",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "अध्ययन, व्यायाम और ध्यान का लाइव टाइमर"
            }

            val remindersChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "दैनिक अनुस्मारक (Reminders)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "अध्ययन, व्यायाम, ध्यान, आदतें, शाम की समीक्षा और सोने के समय के अलर्ट"
            }

            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "व्यायाम व सत्र पूर्ण अलर्ट",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "व्यायाम या विश्राम अंतराल समाप्त होने पर सूचना"
            }

            manager.createNotificationChannels(listOf(timerChannel, remindersChannel, alertsChannel))
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun mainActivityPendingIntent(context: Context, openRoute: String = "home"): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_route", openRoute)
        }
        return PendingIntent.getActivity(
            context,
            openRoute.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showReminderNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        openRoute: String = "home"
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val notif = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(mainActivityPendingIntent(context, openRoute))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notif)
        }
    }

    fun showTimerFinishedAlert(
        context: Context,
        title: String,
        body: String,
        openRoute: String
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val notif = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(mainActivityPendingIntent(context, openRoute))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_TIMER_DONE, notif)
        }
    }
}
