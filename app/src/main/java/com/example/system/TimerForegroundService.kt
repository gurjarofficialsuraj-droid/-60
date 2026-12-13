package com.example.system

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ActiveTimerKind(val hindiLabel: String, val route: String) {
    STUDY("अध्ययन टाइमर", "study"),
    WORKOUT_EXERCISE("व्यायाम टाइमर", "workout"),
    WORKOUT_REST("विश्राम अंतराल", "workout"),
    MEDITATION("ध्यान टाइमर", "meditation")
}

data class ActiveTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val kind: ActiveTimerKind = ActiveTimerKind.STUDY,
    val itemId: Long = -1L,
    val title: String = "",
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val finishedEventTick: Long = 0L
)

object TimerStateHolder {
    private val _state = MutableStateFlow(ActiveTimerState())
    val state: StateFlow<ActiveTimerState> = _state.asStateFlow()

    fun update(newState: ActiveTimerState) {
        _state.value = newState
    }

    fun startTimer(
        context: Context,
        kind: ActiveTimerKind,
        itemId: Long,
        title: String,
        durationSeconds: Int
    ) {
        val intent = Intent(context, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_START
            putExtra("kind", kind.name)
            putExtra("item_id", itemId)
            putExtra("title", title)
            putExtra("duration_seconds", durationSeconds)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun pauseTimer(context: Context) {
        val intent = Intent(context, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_PAUSE
        }
        context.startService(intent)
    }

    fun resumeTimer(context: Context) {
        val intent = Intent(context, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_RESUME
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun stopTimer(context: Context) {
        val intent = Intent(context, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_STOP
        }
        context.startService(intent)
    }
}

class TimerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationHelper.createChannels(this)

        when (intent?.action) {
            ACTION_START -> {
                val kindName = intent.getStringExtra("kind") ?: ActiveTimerKind.STUDY.name
                val kind = runCatching { ActiveTimerKind.valueOf(kindName) }.getOrDefault(ActiveTimerKind.STUDY)
                val itemId = intent.getLongExtra("item_id", -1L)
                val title = intent.getStringExtra("title") ?: kind.hindiLabel
                val duration = intent.getIntExtra("duration_seconds", 60).coerceAtLeast(1)

                val newState = ActiveTimerState(
                    isRunning = true,
                    isPaused = false,
                    kind = kind,
                    itemId = itemId,
                    title = title,
                    totalSeconds = duration,
                    remainingSeconds = duration,
                    elapsedSeconds = 0
                )
                TimerStateHolder.update(newState)
                startForegroundWithNotification(newState)
                startTicker()
            }
            ACTION_PAUSE -> {
                val curr = TimerStateHolder.state.value
                if (curr.isRunning && !curr.isPaused) {
                    tickerJob?.cancel()
                    val paused = curr.copy(isPaused = true)
                    TimerStateHolder.update(paused)
                    updateNotification(paused)
                }
            }
            ACTION_RESUME -> {
                val curr = TimerStateHolder.state.value
                if (curr.isRunning && curr.isPaused) {
                    val resumed = curr.copy(isPaused = false)
                    TimerStateHolder.update(resumed)
                    startForegroundWithNotification(resumed)
                    startTicker()
                }
            }
            ACTION_STOP -> {
                tickerJob?.cancel()
                TimerStateHolder.update(ActiveTimerState())
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (true) {
                delay(1000L)
                val curr = TimerStateHolder.state.value
                if (!curr.isRunning || curr.isPaused) break

                val nextRemaining = (curr.remainingSeconds - 1).coerceAtLeast(0)
                val nextElapsed = curr.elapsedSeconds + 1
                val updated = curr.copy(
                    remainingSeconds = nextRemaining,
                    elapsedSeconds = nextElapsed
                )
                TimerStateHolder.update(updated)
                updateNotification(updated)

                if (nextRemaining == 0) {
                    val doneTitle = when (curr.kind) {
                        ActiveTimerKind.STUDY -> "अध्ययन सत्र पूर्ण! 📚"
                        ActiveTimerKind.WORKOUT_EXERCISE -> "व्यायाम सेट पूरा हुआ! 💪"
                        ActiveTimerKind.WORKOUT_REST -> "विश्राम समाप्त • अगला व्यायाम शुरू करें ⏱️"
                        ActiveTimerKind.MEDITATION -> "ध्यान सत्र पूर्ण हुआ 🧘"
                    }
                    NotificationHelper.showTimerFinishedAlert(
                        context = this@TimerForegroundService,
                        title = doneTitle,
                        body = curr.title,
                        openRoute = curr.kind.route
                    )
                    TimerStateHolder.update(
                        updated.copy(
                            isRunning = false,
                            isPaused = false,
                            finishedEventTick = System.currentTimeMillis()
                        )
                    )
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
            }
        }
    }

    private fun buildNotification(state: ActiveTimerState) =
        NotificationCompat.Builder(this, NotificationHelper.CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("${state.kind.hindiLabel}: ${state.title}")
            .setContentText(
                if (state.isPaused) "विराम पर • शेष ${formatSeconds(state.remainingSeconds)}"
                else "शेष समय: ${formatSeconds(state.remainingSeconds)}"
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(NotificationHelper.mainActivityPendingIntent(this, state.kind.route))
            .build()

    private fun startForegroundWithNotification(state: ActiveTimerState) {
        startForeground(NotificationHelper.NOTIF_ID_ACTIVE_TIMER, buildNotification(state))
    }

    private fun updateNotification(state: ActiveTimerState) {
        val manager = getSystemService(android.app.NotificationManager::class.java)
        manager?.notify(NotificationHelper.NOTIF_ID_ACTIVE_TIMER, buildNotification(state))
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.action.TIMER_START"
        const val ACTION_PAUSE = "com.example.action.TIMER_PAUSE"
        const val ACTION_RESUME = "com.example.action.TIMER_RESUME"
        const val ACTION_STOP = "com.example.action.TIMER_STOP"

        fun formatSeconds(totalSeconds: Int): String {
            val mins = totalSeconds / 60
            val secs = totalSeconds % 60
            return String.format("%02d:%02d", mins, secs)
        }
    }
}
