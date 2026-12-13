package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.domain.EvaluatedHabit
import com.example.domain.HabitWindowEvaluator
import com.example.domain.HabitWindowStatus
import com.example.ui.components.Life60Card
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate
import com.example.ui.viewmodel.Life60UiState
import java.time.LocalDate

@Composable
fun HabitsScreen(
    uiState: Life60UiState,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onCompleteHabit: (HabitEntity) -> Unit,
    onLogBadHabitOccurrence: (HabitEntity, Int, String) -> Unit
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = ElectricBlue,
                contentColor = TextIce,
                modifier = Modifier.testTag("add_habit_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "नई आदत जोड़ें")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = selectedSubTab,
                containerColor = NavySurface,
                contentColor = CyanGlow
            ) {
                Tab(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    text = { Text("मेरी अच्छी आदतें (${uiState.evaluatedGoodHabits.size})") }
                )
                Tab(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    text = { Text("बुरी आदत नियंत्रण (${uiState.badHabits.size})") }
                )
            }

            when (selectedSubTab) {
                0 -> GoodHabitsList(
                    evaluatedHabits = uiState.evaluatedGoodHabits,
                    currentTimeFormatted = String.format("%02d:%02d", uiState.now.hour, uiState.now.minute),
                    onComplete = onCompleteHabit,
                    onEdit = { editingHabit = it },
                    onDelete = onDeleteHabit
                )
                1 -> BadHabitsReductionList(
                    badHabits = uiState.badHabits,
                    allLogs = uiState.habitLogs,
                    onAdjustCount = onLogBadHabitOccurrence,
                    onEdit = { editingHabit = it },
                    onDelete = onDeleteHabit
                )
            }
        }
    }

    if (showAddDialog || editingHabit != null) {
        HabitEditorDialog(
            existing = editingHabit,
            defaultBadMode = selectedSubTab == 1,
            onDismiss = {
                showAddDialog = false
                editingHabit = null
            },
            onSave = { habit ->
                onSaveHabit(habit)
                showAddDialog = false
                editingHabit = null
            }
        )
    }
}

@Composable
private fun GoodHabitsList(
    evaluatedHabits: List<EvaluatedHabit>,
    currentTimeFormatted: String,
    onComplete: (HabitEntity) -> Unit,
    onEdit: (HabitEntity) -> Unit,
    onDelete: (HabitEntity) -> Unit
) {
    val completedCount = evaluatedHabits.count { it.status == HabitWindowStatus.COMPLETED }
    val activeCount = evaluatedHabits.count { it.status == HabitWindowStatus.IN_PROGRESS }
    val lockedCount = evaluatedHabits.count { it.status == HabitWindowStatus.LOCKED_BEFORE_WINDOW }
    val missedCount = evaluatedHabits.count { it.status == HabitWindowStatus.MISSED }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        item {
            Life60Card(borderColor = CyanGlow.copy(alpha = 0.45f)) {
                Text("समय-सीमा लॉकिंग सिस्टम • अभी समय: $currentTimeFormatted", style = MaterialTheme.typography.titleSmall, color = CyanGlow)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "आदत तय समय-सीमा से पहले लॉक रहती है ताकि ईमानदार अनुशासन बने। समय निकलने पर वह 'चूक गया' दिखती है।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("पूर्ण: $completedCount", color = EmeraldOk, style = MaterialTheme.typography.labelMedium)
                    Text("सक्रिय: $activeCount", color = CyanGlow, style = MaterialTheme.typography.labelMedium)
                    Text("लॉक: $lockedCount", color = AmberWarn, style = MaterialTheme.typography.labelMedium)
                    Text("चूक: $missedCount", color = RoseAlert, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (evaluatedHabits.isEmpty()) {
            item {
                Life60Card {
                    Text("कोई आदत नहीं मिली। नीचे '+' बटन दबाकर अपनी पहली आदत जोड़ें।", color = TextSlate)
                }
            }
        } else {
            items(evaluatedHabits, key = { it.habit.id }) { item ->
                val statusColor = when (item.status) {
                    HabitWindowStatus.COMPLETED -> EmeraldOk
                    HabitWindowStatus.IN_PROGRESS -> CyanGlow
                    HabitWindowStatus.LOCKED_BEFORE_WINDOW -> AmberWarn
                    HabitWindowStatus.MISSED -> RoseAlert
                    HabitWindowStatus.NOT_SCHEDULED_TODAY -> TextSlate
                }

                Life60Card(borderColor = statusColor.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Text(item.habit.emoji, style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(item.habit.name, style = MaterialTheme.typography.titleMedium, color = TextIce)
                                Text(
                                    text = "${item.habit.category} • समय: ${item.windowText}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSlate
                                )
                            }
                        }
                        IconButton(onClick = { onEdit(item.habit) }) {
                            Icon(Icons.Default.Edit, contentDescription = "संपादित करें", tint = CyanGlow)
                        }
                        IconButton(onClick = { onDelete(item.habit) }) {
                            Icon(Icons.Default.Delete, contentDescription = "हटाएं", tint = RoseAlert)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = statusColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${item.status.hindiLabel} • ${item.statusHelperText}",
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onComplete(item.habit) },
                        enabled = item.isDoneButtonEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("habit_done_${item.habit.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (item.status == HabitWindowStatus.COMPLETED) EmeraldOk else ElectricBlue,
                            disabledContainerColor = NavyElevated,
                            disabledContentColor = TextSlate
                        )
                    ) {
                        Icon(
                            imageVector = when (item.status) {
                                HabitWindowStatus.COMPLETED -> Icons.Default.CheckCircle
                                HabitWindowStatus.IN_PROGRESS -> Icons.Default.CheckCircle
                                HabitWindowStatus.LOCKED_BEFORE_WINDOW -> Icons.Default.Lock
                                else -> Icons.Default.Schedule
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when (item.status) {
                                HabitWindowStatus.COMPLETED -> "आज पूर्ण हुआ ✓"
                                HabitWindowStatus.IN_PROGRESS -> "पूर्ण चिह्नित करें"
                                HabitWindowStatus.LOCKED_BEFORE_WINDOW -> "समय से पहले लॉक है"
                                HabitWindowStatus.MISSED -> "समय समाप्त — चूक गया"
                                HabitWindowStatus.NOT_SCHEDULED_TODAY -> "आज निर्धारित नहीं"
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun BadHabitsReductionList(
    badHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onAdjustCount: (HabitEntity, Int, String) -> Unit,
    onEdit: (HabitEntity) -> Unit,
    onDelete: (HabitEntity) -> Unit
) {
    val todayEpoch = LocalDate.now().toEpochDay()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        item {
            Life60Card(borderColor = EmeraldOk.copy(alpha = 0.45f)) {
                Text("सकारात्मक सुधार क्षेत्र 🌱", style = MaterialTheme.typography.titleMedium, color = EmeraldOk)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "खुद पर कठोर हुए बिना अपनी प्रगति देखें। हर बार जब आप ट्रिगर को पहचानते हैं, आप अपने नियंत्रण को और मजबूत बनाते हैं।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
            }
        }

        if (badHabits.isEmpty()) {
            item {
                Life60Card {
                    Text(
                        text = "कोई कम करने योग्य आदत अभी नहीं जुड़ी है। '+' दबाकर 'बुरी आदत कम करें' विकल्प के साथ जोड़ें।",
                        color = TextSlate
                    )
                }
            }
        } else {
            items(badHabits, key = { it.id }) { habit ->
                val habitLogs = allLogs.filter { it.habitId == habit.id }
                val todayLog = habitLogs.firstOrNull { it.epochDay == todayEpoch }
                val todayCount = todayLog?.occurrenceCount ?: 0

                // Weekly stats (last 7 days)
                val last7DaysTotal = (0..6).sumOf { offset ->
                    val day = todayEpoch - offset
                    habitLogs.firstOrNull { it.epochDay == day }?.occurrenceCount ?: 0
                }
                // Clean streak: consecutive days ending yesterday (or today if 0) with occurrenceCount == 0
                var cleanStreak = 0
                for (offset in 0..30) {
                    val day = todayEpoch - offset
                    if (day < habit.createdEpochDay) break
                    val log = habitLogs.firstOrNull { it.epochDay == day }
                    if ((log?.occurrenceCount ?: 0) == 0) cleanStreak++ else break
                }

                var triggerInput by remember(habit.id, todayLog?.triggerReason) {
                    mutableStateOf(todayLog?.triggerReason ?: "")
                }

                Life60Card(borderColor = if (todayCount == 0) EmeraldOk.copy(alpha = 0.5f) else AmberWarn.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Text(habit.emoji, style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(habit.name, style = MaterialTheme.typography.titleMedium, color = TextIce)
                                Text(
                                    text = "नियंत्रण स्ट्रीक: $cleanStreak दिन • सप्ताह कुल: $last7DaysTotal बार",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyanGlow
                                )
                            }
                        }
                        IconButton(onClick = { onEdit(habit) }) {
                            Icon(Icons.Default.Edit, contentDescription = "संपादित करें", tint = CyanGlow)
                        }
                        IconButton(onClick = { onDelete(habit) }) {
                            Icon(Icons.Default.Delete, contentDescription = "हटाएं", tint = RoseAlert)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (todayCount == 0) "आज 0 बार • शानदार नियंत्रण!" else "आज की संख्या: $todayCount बार",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (todayCount == 0) EmeraldOk else AmberWarn
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onAdjustCount(habit, -1, triggerInput) },
                                enabled = todayCount > 0
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "कम करें", modifier = Modifier.size(18.dp))
                            }
                            Button(
                                onClick = { onAdjustCount(habit, +1, triggerInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyElevated)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "दर्ज करें", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("दर्ज करें")
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = triggerInput,
                        onValueChange = { triggerInput = it },
                        label = { Text("ट्रिगर या कारण (उदा. बोरियत, तनाव, ब्रेक के बाद)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { onAdjustCount(habit, 0, triggerInput) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("कारण सहेजें")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitEditorDialog(
    existing: HabitEntity?,
    defaultBadMode: Boolean,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var emojiManual by remember { mutableStateOf(existing?.emoji ?: "") }
    val effectiveEmoji = emojiManual.ifBlank { HabitWindowEvaluator.suggestEmoji(name) }
    var category by remember { mutableStateOf(existing?.category ?: "अध्ययन") }
    var isBadReduction by remember { mutableStateOf(existing?.isBadHabitReduction ?: defaultBadMode) }
    var reminderTime by remember {
        mutableStateOf(
            if (existing != null) String.format("%02d:%02d", existing.reminderHour, existing.reminderMinute) else "07:00"
        )
    }
    var windowStart by remember {
        mutableStateOf(
            if (existing != null) HabitWindowEvaluator.formatMinutes24(existing.windowStartMinutes) else "07:00"
        )
    }
    var windowEnd by remember {
        mutableStateOf(
            if (existing != null) HabitWindowEvaluator.formatMinutes24(existing.windowEndMinutes) else "08:00"
        )
    }
    var isDaily by remember { mutableStateOf((existing?.frequencyType ?: "DAILY") == "DAILY") }
    var weekdaysMask by remember { mutableIntStateOf(existing?.weekdaysMask ?: 127) }
    var targetLabel by remember { mutableStateOf(existing?.targetLabel ?: "1 बार प्रतिदिन") }

    val dayLabels = listOf("सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि", "रवि")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavySurface,
        title = { Text(if (existing == null) "नई आदत जोड़ें" else "आदत संपादित करें", color = TextIce) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = NavyElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanGlow.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = effectiveEmoji,
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("आदत का नाम") },
                        placeholder = { Text("उदा. सुबह 5:30 उठना") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("habit_name_input")
                    )
                }

                OutlinedTextField(
                    value = emojiManual,
                    onValueChange = { emojiManual = it.take(4) },
                    label = { Text("इमोजी (खाली छोड़ें तो स्वतः सुझाव मिलेगा: $effectiveEmoji)") },
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("बुरी आदत कम करने का लक्ष्य?", style = MaterialTheme.typography.bodyMedium, color = TextIce)
                    Switch(checked = isBadReduction, onCheckedChange = { isBadReduction = it })
                }

                Text("श्रेणी चुनें:", style = MaterialTheme.typography.labelMedium, color = TextSlate)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("सुबह की दिनचर्या", "अध्ययन", "स्वास्थ्य", "फिटनेस", "मानसिक शांति", "डिजिटल अनुशासन", "नींद व विश्राम").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }

                OutlinedTextField(
                    value = reminderTime,
                    onValueChange = { reminderTime = it },
                    label = { Text("अनुस्मारक समय (HH:MM)") },
                    singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = windowStart,
                        onValueChange = { windowStart = it },
                        label = { Text("समय-सीमा प्रारंभ") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = windowEnd,
                        onValueChange = { windowEnd = it },
                        label = { Text("समय-सीमा समाप्त") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = isDaily, onClick = { isDaily = true }, label = { Text("प्रतिदिन") })
                    FilterChip(selected = !isDaily, onClick = { isDaily = false }, label = { Text("चयनित दिन") })
                }

                if (!isDaily) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dayLabels.forEachIndexed { index, label ->
                            val bit = 1 shl index
                            val active = (weekdaysMask and bit) != 0
                            FilterChip(
                                selected = active,
                                onClick = {
                                    weekdaysMask = if (active) weekdaysMask and bit.inv() else weekdaysMask or bit
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = targetLabel,
                    onValueChange = { targetLabel = it },
                    label = { Text("लक्ष्य विवरण") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val remMins = HabitWindowEvaluator.parseTimeToMinutes(reminderTime, 7 * 60)
                    val startMins = HabitWindowEvaluator.parseTimeToMinutes(windowStart, 7 * 60)
                    val endMins = HabitWindowEvaluator.parseTimeToMinutes(windowEnd, 8 * 60)
                        .coerceAtLeast(startMins + 5)

                    val entity = (existing ?: HabitEntity(name = name.trim(), emoji = effectiveEmoji, category = category)).copy(
                        name = name.trim(),
                        emoji = effectiveEmoji,
                        category = category,
                        isBadHabitReduction = isBadReduction,
                        reminderHour = remMins / 60,
                        reminderMinute = remMins % 60,
                        windowStartMinutes = startMins,
                        windowEndMinutes = endMins,
                        frequencyType = if (isDaily) "DAILY" else "WEEKDAYS",
                        weekdaysMask = if (weekdaysMask == 0) 127 else weekdaysMask,
                        targetLabel = targetLabel.trim().ifBlank { "1 बार प्रतिदिन" }
                    )
                    onSave(entity)
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_habit_btn")
            ) {
                Text("सहेजें")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        }
    )
}
