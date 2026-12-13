package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.UserProfileEntity
import com.example.system.NotificationHelper
import com.example.system.ReminderScheduler
import com.example.ui.components.Life60Card
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate
import com.example.ui.viewmodel.Life60UiState

@Composable
fun ProfileScreen(
    uiState: Life60UiState,
    onEditOnboarding: () -> Unit,
    onUpdateProfile: (UserProfileEntity) -> Unit,
    onExportBackup: (android.net.Uri) -> Unit,
    onImportBackup: (android.net.Uri) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val profile = uiState.profile ?: return

    var hasNotifPermission by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            ReminderScheduler.scheduleAllFromDatabase(context)
            onShowMessage("सूचना अनुमति मिल गई और सभी रिमाइंडर सक्रिय हो गए।")
        } else {
            onShowMessage("सूचना अनुमति अस्वीकार की गई — आप सेटिंग्स से कभी भी चालू कर सकते हैं।")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    var reviewTimeText by remember(profile.eveningReviewHour, profile.eveningReviewMinute) {
        mutableStateOf(String.format("%02d:%02d", profile.eveningReviewHour, profile.eveningReviewMinute))
    }
    var bedtimeEnabled by remember(profile.bedtimeReminderEnabled) {
        mutableStateOf(profile.bedtimeReminderEnabled)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        item {
            Life60Card(borderColor = CyanGlow.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = CyanGlow, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(profile.fullName, style = MaterialTheme.typography.headlineSmall, color = TextIce)
                        Text("${profile.age} वर्ष • ${profile.classAndBoard}", style = MaterialTheme.typography.bodySmall, color = TextSlate)
                        Text(profile.sessionAndExamYear, style = MaterialTheme.typography.bodySmall, color = CyanGlow)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("दैनिक अध्ययन लक्ष्य: ${profile.availableStudyHours} घंटे | व्यायाम: ${profile.dailyExerciseMinutes} मि (${profile.equipmentCsv})", style = MaterialTheme.typography.bodySmall, color = TextSlate)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onEditOnboarding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_onboarding_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("साक्षात्कार के सभी उत्तर संपादित करें")
                }
            }
        }

        // Notifications & Reminders
        item {
            Life60Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = CyanGlow)
                    Spacer(Modifier.width(8.dp))
                    Text("अनुस्मारक व सूचनाएं (Notifications)", style = MaterialTheme.typography.titleMedium, color = TextIce)
                }
                Spacer(Modifier.height(8.dp))
                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Text(
                        text = "अध्ययन, व्यायाम, ध्यान, आदत और शाम की समीक्षा अलर्ट के लिए सूचना अनुमति दें।",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSlate
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Text("सूचना अनुमति दें")
                    }
                    Spacer(Modifier.height(10.dp))
                } else {
                    Text("सूचना प्रणाली सक्रिय है ✓", style = MaterialTheme.typography.bodySmall, color = EmeraldOk)
                    Spacer(Modifier.height(10.dp))
                }

                OutlinedTextField(
                    value = reviewTimeText,
                    onValueChange = { reviewTimeText = it },
                    label = { Text("शाम की दैनिक समीक्षा समय (HH:MM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("सोने के समय (Bedtime) का अनुस्मारक", style = MaterialTheme.typography.bodyMedium, color = TextIce)
                    Switch(checked = bedtimeEnabled, onCheckedChange = { bedtimeEnabled = it })
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val parts = reviewTimeText.split(":")
                        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 21
                        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                        onUpdateProfile(
                            profile.copy(
                                eveningReviewHour = h,
                                eveningReviewMinute = m,
                                bedtimeReminderEnabled = bedtimeEnabled
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("रिमाइंडर समय सहेजें व री-शेड्यूल करें")
                }
            }
        }

        // Backup & Export
        item {
            Life60Card {
                Text("डेटा बैकअप व सुरक्षा (Offline Storage)", style = MaterialTheme.typography.titleMedium, color = TextIce)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "आपका पूरा पाठ्यक्रम, आदतें, समीक्षा और प्रगति केवल आपके डिवाइस पर सुरक्षित है। आप कभी भी JSON बैकअप निर्यात या पुनर्स्थापित कर सकते हैं।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { exportLauncher.launch("life60_backup_${uiState.currentDayNumber}.json") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_backup_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("निर्यात (Export)")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_backup_btn")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("पुनर्स्थापना")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
