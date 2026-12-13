package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DailyReviewEntity
import com.example.data.local.SubjectType
import com.example.domain.HabitWindowStatus
import com.example.ui.components.AnimatedProgressRing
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
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    uiState: Life60UiState,
    openReviewImmediately: Boolean = false,
    onConsumeOpenReview: () -> Unit = {},
    onNavigateToTab: (String) -> Unit,
    onSaveDailyReview: (DailyReviewEntity) -> Unit
) {
    val profile = uiState.profile
    val todayEpoch = LocalDate.now().toEpochDay()
    val hour = uiState.now.hour
    val greeting = when {
        hour < 12 -> "सुप्रभात"
        hour < 17 -> "नमस्ते"
        else -> "शुभ संध्या"
    }

    val todayStudyTotal = uiState.todayTopics.size
    val todayStudyDone = uiState.todayTopics.count { it.isCompleted }
    val workoutDoneToday = uiState.workoutLogs.any { it.epochDay == todayEpoch && it.userConfirmedComplete }
    val meditationDoneToday = uiState.meditationSessions.any { it.epochDay == todayEpoch }

    val scheduledHabitsToday = uiState.evaluatedGoodHabits.filter {
        it.status != HabitWindowStatus.NOT_SCHEDULED_TODAY
    }
    val habitsDoneToday = scheduledHabitsToday.count { it.status == HabitWindowStatus.COMPLETED }

    // Real daily completion percentage across scheduled components (never fake)
    val totalDailyUnits = todayStudyTotal + 1 + 1 + scheduledHabitsToday.size
    val completedDailyUnits = todayStudyDone + (if (workoutDoneToday) 1 else 0) +
        (if (meditationDoneToday) 1 else 0) + habitsDoneToday
    val completionRatio = if (totalDailyUnits > 0) completedDailyUnits.toFloat() / totalDailyUnits else 0f
    val completionPct = (completionRatio * 100f).roundToInt()
    val remainingCount = (totalDailyUnits - completedDailyUnits).coerceAtLeast(0)

    val existingTodayReview = uiState.dailyReviews.firstOrNull { it.epochDay == todayEpoch }
    var showReviewDialog by remember(openReviewImmediately) { mutableStateOf(openReviewImmediately) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        // Hero Greeting & Challenge Progress Ring
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(NavyElevated, Color(0xFF102A52))))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_welcome_hero_1797158915434),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    alpha = 0.24f,
                    contentScale = ContentScale.Crop
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = ElectricBlue.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CyanGlow.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "दिन ${uiState.currentDayNumber} / 60",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanGlow,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "$greeting, ${profile?.fullName?.ifBlank { "विद्यार्थी" } ?: "विद्यार्थी"}!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextIce
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "आज के शेष कार्य: $remainingCount  •  कक्षा 12 RBSE",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    AnimatedProgressRing(
                        progress = completionRatio,
                        size = 92.dp,
                        centerLabel = "$completionPct%",
                        subLabel = "पूर्ण"
                    )
                }
            }
        }

        // Evening Daily Review Card
        item {
            Life60Card(
                borderColor = if (existingTodayReview != null) EmeraldOk.copy(alpha = 0.6f) else CyanGlow.copy(alpha = 0.6f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (existingTodayReview != null) "आज की दैनिक समीक्षा पूर्ण ✓" else "शाम की दैनिक समीक्षा (Daily Review)",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (existingTodayReview != null) EmeraldOk else CyanGlow
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (existingTodayReview != null) {
                                "कल का सुधार: ${existingTodayReview.tomorrowImprovement.ifBlank { "निरंतर प्रगति" }}"
                            } else {
                                "9 प्रश्नों का उत्तर दें और कल की योजना स्वतः तैयार करें।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { showReviewDialog = true },
                        modifier = Modifier.testTag("open_daily_review_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (existingTodayReview != null) "संपादित" else "समीक्षा")
                    }
                }
            }
        }

        // Today's Study Tasks Card
        item {
            DashboardSectionCard(
                icon = Icons.Default.MenuBook,
                title = "आज के अध्ययन कार्य",
                badge = if (todayStudyTotal == 0) "पाठ्यक्रम जोड़ें" else "$todayStudyDone / $todayStudyTotal पूर्ण",
                accent = CyanGlow,
                onClick = { onNavigateToTab("study") }
            ) {
                if (uiState.topics.isEmpty()) {
                    Text(
                        text = "अभी आधिकारिक RBSE पाठ्यक्रम अपलोड नहीं हुआ है। अध्ययन टैब में PDF अपलोड करें या टॉपिक जोड़ें।",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberWarn
                    )
                } else if (uiState.todayTopics.isEmpty()) {
                    Text(
                        text = "आज के निर्धारित सभी टॉपिक पूर्ण हो चुके हैं!",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldOk
                    )
                } else {
                    uiState.todayTopics.take(3).forEach { t ->
                        val subj = SubjectType.fromKey(t.subjectKey)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${subj.emoji} ${t.subtopicName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (t.isCompleted) EmeraldOk else TextIce,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (t.isCompleted) "✓" else "${t.estimatedMinutes} मि",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSlate
                            )
                        }
                    }
                    if (uiState.todayTopics.size > 3) {
                        Text(
                            text = "+ ${uiState.todayTopics.size - 3} और टॉपिक देखें...",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanGlow
                        )
                    }
                }
            }
        }

        // Workout & Meditation row cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val workoutPlan = uiState.workoutPlanToday
                Life60Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab("workout") },
                    borderColor = if (workoutDoneToday) EmeraldOk.copy(alpha = 0.6f) else NavyBorder
                ) {
                    Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = CyanGlow)
                    Spacer(Modifier.height(6.dp))
                    Text("आज का व्यायाम", style = MaterialTheme.typography.titleSmall, color = TextIce)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (workoutDoneToday) "पूर्ण ✓" else "${workoutPlan?.totalEstimatedMinutes ?: 20} मिनट • शुरुआती",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (workoutDoneToday) EmeraldOk else TextSlate
                    )
                }

                Life60Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab("meditation") },
                    borderColor = if (meditationDoneToday) EmeraldOk.copy(alpha = 0.6f) else NavyBorder
                ) {
                    Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = CyanGlow)
                    Spacer(Modifier.height(6.dp))
                    Text("ध्यान (Meditation)", style = MaterialTheme.typography.titleSmall, color = TextIce)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (meditationDoneToday) "पूर्ण ✓" else "3-5 मिनट श्वास शांति",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (meditationDoneToday) EmeraldOk else TextSlate
                    )
                }
            }
        }

        // Habits Snapshot
        item {
            DashboardSectionCard(
                icon = Icons.Default.TrackChanges,
                title = "आज की आदतें",
                badge = "$habitsDoneToday / ${scheduledHabitsToday.size} पूर्ण",
                accent = EmeraldOk,
                onClick = { onNavigateToTab("habits") }
            ) {
                scheduledHabitsToday.take(4).forEach { eval ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${eval.habit.emoji} ${eval.habit.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextIce,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = eval.status.hindiLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (eval.status) {
                                HabitWindowStatus.COMPLETED -> EmeraldOk
                                HabitWindowStatus.IN_PROGRESS -> CyanGlow
                                HabitWindowStatus.LOCKED_BEFORE_WINDOW -> AmberWarn
                                else -> TextSlate
                            }
                        )
                    }
                }
            }
        }

        // Daily Schedule Timeline
        item {
            Life60Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = CyanGlow)
                    Spacer(Modifier.width(8.dp))
                    Text("आपकी दैनिक दिनचर्या", style = MaterialTheme.typography.titleMedium, color = TextIce)
                }
                Spacer(Modifier.height(10.dp))
                ScheduleRow("🌅 जागना व पानी", profile?.wakeUpTime ?: "05:30")
                ScheduleRow("🧘 ध्यान व व्यायाम", "सुबह 06:00 - 06:45")
                ScheduleRow("🏫 स्कूल समय", profile?.schoolTiming ?: "07:30 - 13:00")
                ScheduleRow("📖 कोचिंग समय", profile?.coachingTiming ?: "16:00 - 18:00")
                ScheduleRow("📚 सेल्फ-स्टडी लक्ष्य", "${profile?.availableStudyHours ?: 5.0f} घंटे / दिन")
                ScheduleRow("📝 शाम की समीक्षा", String.format("%02d:%02d", profile?.eveningReviewHour ?: 21, profile?.eveningReviewMinute ?: 0))
                ScheduleRow("😴 सोने का समय", profile?.sleepTime ?: "22:30")
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showReviewDialog) {
        val completedTopicNames = uiState.todayTopics.filter { it.isCompleted }.joinToString(", ") { it.subtopicName }
        val actualStudyMinsToday = uiState.studySessions.filter { it.epochDay == todayEpoch }.sumOf { it.durationSeconds } / 60
        val completedHabitNames = scheduledHabitsToday.filter { it.status == HabitWindowStatus.COMPLETED }.joinToString(", ") { it.habit.name }
        val missedHabitNames = scheduledHabitsToday.filter { it.status == HabitWindowStatus.MISSED }.joinToString(", ") { it.habit.name }

        EveningDailyReviewDialog(
            initial = existingTodayReview ?: DailyReviewEntity(
                epochDay = todayEpoch,
                completedTopicsSummary = completedTopicNames,
                studyTimeMinutes = actualStudyMinsToday,
                exercised = workoutDoneToday,
                meditated = meditationDoneToday,
                completedHabitsSummary = completedHabitNames,
                missedHabitsSummary = missedHabitNames,
                scrollingMinutes = uiState.screenTimeLogs.firstOrNull { it.epochDay == todayEpoch }?.manualScrollingMinutes ?: 0
            ),
            onDismiss = {
                showReviewDialog = false
                onConsumeOpenReview()
            },
            onSave = { review ->
                onSaveDailyReview(review)
                showReviewDialog = false
                onConsumeOpenReview()
            }
        )
    }
}

@Composable
private fun DashboardSectionCard(
    icon: ImageVector,
    title: String,
    badge: String,
    accent: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Life60Card(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextIce)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(badge, style = MaterialTheme.typography.labelMedium, color = accent)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "खोलें", tint = TextSlate, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun ScheduleRow(label: String, timeText: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSlate)
        Text(timeText, style = MaterialTheme.typography.bodySmall, color = TextIce, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun EveningDailyReviewDialog(
    initial: DailyReviewEntity,
    onDismiss: () -> Unit,
    onSave: (DailyReviewEntity) -> Unit
) {
    var q1Topics by remember { mutableStateOf(initial.completedTopicsSummary) }
    var q2StudyMins by remember { mutableStateOf(initial.studyTimeMinutes.toString()) }
    var q3Exercised by remember { mutableStateOf(initial.exercised) }
    var q4Meditated by remember { mutableStateOf(initial.meditated) }
    var q5DoneHabits by remember { mutableStateOf(initial.completedHabitsSummary) }
    var q6MissedHabits by remember { mutableStateOf(initial.missedHabitsSummary) }
    var q7ScrollingMins by remember { mutableStateOf(initial.scrollingMinutes.toString()) }
    var q8Distraction by remember { mutableStateOf(initial.biggestDistraction) }
    var q9Tomorrow by remember { mutableStateOf(initial.tomorrowImprovement) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavySurface,
        title = { Text("शाम की दैनिक समीक्षा (9 प्रश्न)", color = CyanGlow) },
        text = {
            Column(
                modifier = Modifier
                    .height(400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = q1Topics,
                    onValueChange = { q1Topics = it },
                    label = { Text("1. आज आपने कौन-से अध्ययन टॉपिक पूरे किए?") }
                )
                OutlinedTextField(
                    value = q2StudyMins,
                    onValueChange = { q2StudyMins = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("2. आज कुल कितना समय पढ़ाई की? (मिनट)") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("3. क्या आपने आज व्यायाम किया?", style = MaterialTheme.typography.bodyMedium, color = TextIce)
                    Switch(checked = q3Exercised, onCheckedChange = { q3Exercised = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("4. क्या आपने आज ध्यान (Meditation) किया?", style = MaterialTheme.typography.bodyMedium, color = TextIce)
                    Switch(checked = q4Meditated, onCheckedChange = { q4Meditated = it })
                }
                OutlinedTextField(
                    value = q5DoneHabits,
                    onValueChange = { q5DoneHabits = it },
                    label = { Text("5. आज आपने कौन-सी अच्छी आदतें पूरी कीं?") }
                )
                OutlinedTextField(
                    value = q6MissedHabits,
                    onValueChange = { q6MissedHabits = it },
                    label = { Text("6. कौन-सी आदतें आज छूट गईं?") }
                )
                OutlinedTextField(
                    value = q7ScrollingMins,
                    onValueChange = { q7ScrollingMins = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("7. आज आपने स्क्रॉलिंग में कितना समय बिताया? (मिनट)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = q8Distraction,
                    onValueChange = { q8Distraction = it },
                    label = { Text("8. आज आपका सबसे बड़ा भटकाव क्या था?") }
                )
                OutlinedTextField(
                    value = q9Tomorrow,
                    onValueChange = { q9Tomorrow = it },
                    label = { Text("9. कल आप किस चीज़ में सुधार करना चाहते हैं?") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            completedTopicsSummary = q1Topics.trim(),
                            studyTimeMinutes = q2StudyMins.toIntOrNull() ?: 0,
                            exercised = q3Exercised,
                            meditated = q4Meditated,
                            completedHabitsSummary = q5DoneHabits.trim(),
                            missedHabitsSummary = q6MissedHabits.trim(),
                            scrollingMinutes = q7ScrollingMins.toIntOrNull() ?: 0,
                            biggestDistraction = q8Distraction.trim(),
                            tomorrowImprovement = q9Tomorrow.trim(),
                            savedAtMillis = System.currentTimeMillis()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk, contentColor = NavyDeep),
                modifier = Modifier.testTag("save_daily_review_btn")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("सहेजें व कल की योजना बनाएं")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        }
    )
}
