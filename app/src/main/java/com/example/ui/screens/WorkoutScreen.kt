package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DailyWorkoutPlan
import com.example.domain.ExerciseStep
import com.example.system.ActiveTimerKind
import com.example.system.TimerForegroundService
import com.example.ui.components.Life60Card
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate
import com.example.ui.viewmodel.Life60UiState
import java.time.LocalDate

@Composable
fun WorkoutScreen(
    uiState: Life60UiState,
    onStartExerciseTimer: (Long, String, Int) -> Unit,
    onStartRestTimer: (Long, String, Int) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onConfirmWorkoutCompleted: (DailyWorkoutPlan, Int, Int, String) -> Unit
) {
    val plan = uiState.workoutPlanToday
    if (plan == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("व्यायाम योजना लोड हो रही है...", color = TextSlate)
        }
        return
    }

    var activeExerciseIdx by rememberSaveable(plan.dayNumber) { mutableIntStateOf(0) }
    var isWorkoutPlayerOpen by rememberSaveable(plan.dayNumber) { mutableStateOf(false) }
    var completedIndices by remember { mutableStateOf(setOf<Int>()) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var lastHandledFinishTick by remember { mutableStateOf(0L) }

    val todayEpoch = LocalDate.now().toEpochDay()
    val todayAlreadyLogged = uiState.workoutLogs.any { it.epochDay == todayEpoch && it.userConfirmedComplete }

    val timer = uiState.timerState
    LaunchedEffect(timer.finishedEventTick) {
        if (timer.finishedEventTick > 0L && timer.finishedEventTick != lastHandledFinishTick) {
            lastHandledFinishTick = timer.finishedEventTick
            if (timer.kind == ActiveTimerKind.WORKOUT_EXERCISE && isWorkoutPlayerOpen) {
                completedIndices = completedIndices + activeExerciseIdx
                val currEx = plan.exercises.getOrNull(activeExerciseIdx)
                val nextEx = plan.exercises.getOrNull(activeExerciseIdx + 1)
                if (currEx != null && currEx.restAfterSeconds > 0 && nextEx != null) {
                    onStartRestTimer(
                        nextEx.id.hashCode().toLong(),
                        nextEx.name,
                        currEx.restAfterSeconds
                    )
                }
            } else if (timer.kind == ActiveTimerKind.WORKOUT_REST && isWorkoutPlayerOpen) {
                if (activeExerciseIdx < plan.exercises.lastIndex) {
                    activeExerciseIdx++
                    val nextEx = plan.exercises[activeExerciseIdx]
                    onStartExerciseTimer(
                        nextEx.id.hashCode().toLong(),
                        nextEx.name,
                        nextEx.durationSeconds
                    )
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_workout_strength_1797158917940),
                    contentDescription = "व्यायाम बैनर",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    color = NavyDeep.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(plan.title, style = MaterialTheme.typography.titleMedium, color = CyanGlow)
                        Text(
                            text = "${plan.focusArea} • लगभग ${plan.totalEstimatedMinutes} मिनट",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextIce
                        )
                    }
                }
            }
        }

        item {
            Life60Card(borderColor = if (plan.isRestDay) EmeraldOk.copy(alpha = 0.5f) else NavyBorder) {
                Text(
                    text = plan.safetyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            isWorkoutPlayerOpen = true
                            val ex = plan.exercises.getOrNull(activeExerciseIdx)
                            if (ex != null) {
                                onStartExerciseTimer(ex.id.hashCode().toLong(), ex.name, ex.durationSeconds)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("start_workout_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isWorkoutPlayerOpen) "व्यायाम जारी है" else "व्यायाम शुरू करें")
                    }

                    Button(
                        onClick = { showConfirmDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_workout_done_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (todayAlreadyLogged) EmeraldOk else NavyElevated,
                            contentColor = if (todayAlreadyLogged) NavyDeep else TextIce
                        )
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (todayAlreadyLogged) "पुष्ट ✓" else "पूर्ण पुष्टि करें")
                    }
                }
            }
        }

        if (isWorkoutPlayerOpen) {
            item {
                val currentExercise = plan.exercises.getOrNull(activeExerciseIdx)
                if (currentExercise != null) {
                    ActiveWorkoutPlayerCard(
                        exercise = currentExercise,
                        index = activeExerciseIdx,
                        total = plan.exercises.size,
                        timerState = timer,
                        onPause = onPauseTimer,
                        onResume = onResumeTimer,
                        onStartThis = {
                            onStartExerciseTimer(
                                currentExercise.id.hashCode().toLong(),
                                currentExercise.name,
                                currentExercise.durationSeconds
                            )
                        },
                        onSkipToNext = {
                            onStopTimer()
                            if (activeExerciseIdx < plan.exercises.lastIndex) {
                                activeExerciseIdx++
                                val next = plan.exercises[activeExerciseIdx]
                                onStartExerciseTimer(next.id.hashCode().toLong(), next.name, next.durationSeconds)
                            } else {
                                isWorkoutPlayerOpen = false
                                showConfirmDialog = true
                            }
                        },
                        onStartRest = {
                            if (currentExercise.restAfterSeconds > 0) {
                                val nextName = plan.exercises.getOrNull(activeExerciseIdx + 1)?.name ?: "समापन"
                                onStartRestTimer(
                                    currentExercise.id.hashCode().toLong(),
                                    nextName,
                                    currentExercise.restAfterSeconds
                                )
                            }
                        }
                    )
                }
            }
        }

        itemsIndexed(plan.exercises) { idx, exercise ->
            val isDone = idx in completedIndices
            val isActive = isWorkoutPlayerOpen && activeExerciseIdx == idx
            Life60Card(
                borderColor = when {
                    isActive -> CyanGlow
                    isDone -> EmeraldOk.copy(alpha = 0.5f)
                    else -> NavyBorder
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = NavyElevated, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = exercise.phase.hindiTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanGlow,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "${exercise.durationSeconds} से • विश्राम ${exercise.restAfterSeconds} से",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSlate
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("${idx + 1}. ${exercise.name}", style = MaterialTheme.typography.titleMedium, color = TextIce)
                Text(exercise.setsAndReps, style = MaterialTheme.typography.labelMedium, color = EmeraldOk)
                Spacer(Modifier.height(4.dp))
                Text(exercise.instructions, style = MaterialTheme.typography.bodySmall, color = TextSlate)
                Spacer(Modifier.height(4.dp))
                Text("साँस तकनीक: ${exercise.breathingTip}", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            activeExerciseIdx = idx
                            isWorkoutPlayerOpen = true
                            onStartExerciseTimer(exercise.id.hashCode().toLong(), exercise.name, exercise.durationSeconds)
                        }
                    ) {
                        Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("यहाँ से शुरू")
                    }
                    OutlinedButton(
                        onClick = {
                            completedIndices = if (isDone) completedIndices - idx else completedIndices + idx
                        }
                    ) {
                        Text(if (isDone) "पूर्ण ✓" else "हो गया")
                    }
                }
            }
        }

        if (uiState.workoutLogs.isNotEmpty()) {
            item {
                Life60Card {
                    Text("पिछला व्यायाम इतिहास (${uiState.workoutLogs.size})", style = MaterialTheme.typography.titleMedium, color = TextIce)
                    Spacer(Modifier.height(8.dp))
                    uiState.workoutLogs.take(5).forEach { log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(log.planTitle, style = MaterialTheme.typography.bodySmall, color = TextIce)
                            Text("${log.actualMinutes} मिनट • ✓", style = MaterialTheme.typography.labelSmall, color = EmeraldOk)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showConfirmDialog) {
        var note by remember { mutableStateOf("") }
        var minsText by remember { mutableStateOf(plan.totalEstimatedMinutes.toString()) }
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = NavySurface,
            title = { Text("व्यायाम पूर्ण करने की पुष्टि", color = CyanGlow) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "LIFE 60 कभी भी अपने आप व्यायाम को पूर्ण नहीं मानता। कृपया पुष्टि करें कि आपने सुरक्षित रूप से सत्र पूरा किया है।",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSlate
                    )
                    OutlinedTextField(
                        value = minsText,
                        onValueChange = { minsText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("वास्तविक समय (मिनट)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("ऊर्जा / अनुभव नोट (वैकल्पिक)") },
                        placeholder = { Text("उदा. आज स्टैमिना बेहतर लगा") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmWorkoutCompleted(
                            plan,
                            completedIndices.size.coerceAtLeast(plan.exercises.size),
                            minsText.toIntOrNull() ?: plan.totalEstimatedMinutes,
                            note
                        )
                        isWorkoutPlayerOpen = false
                        showConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk, contentColor = NavyDeep)
                ) {
                    Text("हाँ, व्यायाम पूर्ण हुआ", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text("रद्द करें") }
            }
        )
    }
}

@Composable
private fun ActiveWorkoutPlayerCard(
    exercise: ExerciseStep,
    index: Int,
    total: Int,
    timerState: com.example.system.ActiveTimerState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStartThis: () -> Unit,
    onSkipToNext: () -> Unit,
    onStartRest: () -> Unit
) {
    val isRest = timerState.kind == ActiveTimerKind.WORKOUT_REST && timerState.isRunning
    val isExActive = timerState.kind == ActiveTimerKind.WORKOUT_EXERCISE && timerState.isRunning

    Life60Card(
        containerColor = NavyElevated,
        borderColor = CyanGlow
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = CyanGlow)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isRest) "विश्राम अंतराल चल रहा है" else "व्यायाम ${index + 1} / $total",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanGlow
                )
            }
            Text(
                text = if (isRest || isExActive) TimerForegroundService.formatSeconds(timerState.remainingSeconds)
                else TimerForegroundService.formatSeconds(exercise.durationSeconds),
                style = MaterialTheme.typography.headlineMedium,
                color = TextIce,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(exercise.name, style = MaterialTheme.typography.titleLarge, color = TextIce)
        Spacer(Modifier.height(4.dp))
        Text(exercise.instructions, style = MaterialTheme.typography.bodyMedium, color = TextSlate)
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isExActive || isRest) {
                Button(
                    onClick = if (timerState.isPaused) onResume else onPause,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Icon(if (timerState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (timerState.isPaused) "जारी रखें" else "रोकें")
                }
            } else {
                Button(
                    onClick = onStartThis,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("टाइमर चलाएं")
                }
            }

            if (!isRest && exercise.restAfterSeconds > 0) {
                OutlinedButton(onClick = onStartRest) {
                    Text("विश्राम (${exercise.restAfterSeconds}से)")
                }
            }

            OutlinedButton(onClick = onSkipToNext) {
                Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (index < total - 1) "अगला" else "समाप्त")
            }
        }
    }
}
