package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SubjectType
import com.example.data.local.UserProfileEntity
import com.example.ui.components.Life60Card
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: UserProfileEntity? = null,
    isEditingExisting: Boolean = false,
    onCancelEdit: (() -> Unit)? = null,
    onComplete: (UserProfileEntity) -> Unit
) {
    val totalSteps = 25 // 0 = Welcome, 1..24 = 24 Interview questions, 25 = Summary
    var step by rememberSaveable { mutableIntStateOf(if (isEditingExisting) 1 else 0) }

    var fullName by rememberSaveable { mutableStateOf(initialProfile?.fullName ?: "") }
    var ageText by rememberSaveable { mutableStateOf((initialProfile?.age ?: 17).toString()) }
    var classAndBoard by rememberSaveable { mutableStateOf(initialProfile?.classAndBoard ?: "कक्षा 12 (RBSE)") }
    var sessionExam by rememberSaveable { mutableStateOf(initialProfile?.sessionAndExamYear ?: "सत्र 2026-27 • बोर्ड परीक्षा 2027-28") }
    var selectedSubjects by rememberSaveable {
        mutableStateOf(
            initialProfile?.subjectsCsv?.split(",")?.filter { it.isNotBlank() }?.toSet()
                ?: SubjectType.entries.map { it.key }.toSet()
        )
    }
    var schoolTiming by rememberSaveable { mutableStateOf(initialProfile?.schoolTiming ?: "07:30 - 13:00") }
    var coachingTiming by rememberSaveable { mutableStateOf(initialProfile?.coachingTiming ?: "16:00 - 18:00") }
    var currentStudyHours by rememberSaveable { mutableFloatStateOf(initialProfile?.currentStudyHours ?: 2.0f) }
    var wakeUpTime by rememberSaveable { mutableStateOf(initialProfile?.wakeUpTime ?: "05:30") }
    var sleepTime by rememberSaveable { mutableStateOf(initialProfile?.sleepTime ?: "22:30") }
    var availableStudyHours by rememberSaveable { mutableFloatStateOf(initialProfile?.availableStudyHours ?: 5.0f) }
    var weakSubjects by rememberSaveable {
        mutableStateOf(
            initialProfile?.weakSubjectsCsv?.split(",")?.filter { it.isNotBlank() }?.toSet()
                ?: setOf("PHYSICS", "CHEMISTRY")
        )
    }
    var strongSubjects by rememberSaveable {
        mutableStateOf(
            initialProfile?.strongSubjectsCsv?.split(",")?.filter { it.isNotBlank() }?.toSet()
                ?: setOf("BIOLOGY", "HINDI")
        )
    }
    var prepPhysics by rememberSaveable { mutableIntStateOf(2) }
    var prepChemistry by rememberSaveable { mutableIntStateOf(2) }
    var prepBiology by rememberSaveable { mutableIntStateOf(3) }
    var prepHindi by rememberSaveable { mutableIntStateOf(3) }
    var prepEnglish by rememberSaveable { mutableIntStateOf(3) }

    var availableBooksNote by rememberSaveable {
        mutableStateOf(initialProfile?.availableBooksNote ?: "RBSE कक्षा 12 NCERT/पाठ्यपुस्तकें उपलब्ध हैं, आधिकारिक पाठ्यक्रम PDF अभी अपलोड करेंगे")
    }
    var exerciseExperience by rememberSaveable { mutableStateOf(initialProfile?.exerciseExperience ?: "शुरुआती (Beginner)") }
    var equipment by rememberSaveable { mutableStateOf(initialProfile?.equipmentCsv ?: "बिना उपकरण (No Equipment)") }
    var dailyExerciseMinutes by rememberSaveable { mutableIntStateOf(initialProfile?.dailyExerciseMinutes ?: 25) }
    var staminaLevel by rememberSaveable { mutableStateOf(initialProfile?.staminaLevel ?: "कम (Low)") }
    var meditationExperience by rememberSaveable { mutableStateOf(initialProfile?.meditationExperience ?: "शुरुआती (Beginner)") }
    var currentScreenTimeHours by rememberSaveable { mutableFloatStateOf(initialProfile?.currentScreenTimeHours ?: 4.0f) }
    var mainDistractions by rememberSaveable { mutableStateOf(initialProfile?.mainDistractions ?: "रील्स, शॉर्ट वीडियो और सोशल मीडिया") }
    var badHabitsToReduce by rememberSaveable { mutableStateOf(initialProfile?.badHabitsToReduce ?: "अनावश्यक मोबाइल स्क्रॉलिंग") }
    var desiredGoodHabits by rememberSaveable {
        mutableStateOf(initialProfile?.desiredGoodHabits ?: "समय पर उठना, पानी पीना, ध्यान, बिना भटकाव पढ़ाई")
    }
    var foodPreferences by rememberSaveable { mutableStateOf(initialProfile?.foodPreferences ?: "शाकाहारी घर का संतुलित भोजन") }
    var healthRestrictions by rememberSaveable { mutableStateOf(initialProfile?.healthRestrictions ?: "कोई विशेष चोट नहीं") }
    val preferredLanguage = "हिंदी"

    fun buildProfile(): UserProfileEntity {
        val prepStr = "PHYSICS:$prepPhysics,CHEMISTRY:$prepChemistry,BIOLOGY:$prepBiology,HINDI:$prepHindi,ENGLISH:$prepEnglish"
        return (initialProfile ?: UserProfileEntity()).copy(
            fullName = fullName.trim().ifBlank { "विद्यार्थी" },
            age = ageText.toIntOrNull()?.coerceIn(10, 99) ?: 17,
            classAndBoard = classAndBoard.trim(),
            sessionAndExamYear = sessionExam.trim(),
            subjectsCsv = selectedSubjects.joinToString(",").ifBlank { "PHYSICS,CHEMISTRY,BIOLOGY,HINDI,ENGLISH" },
            schoolTiming = schoolTiming.trim(),
            coachingTiming = coachingTiming.trim(),
            currentStudyHours = currentStudyHours,
            wakeUpTime = wakeUpTime.trim(),
            sleepTime = sleepTime.trim(),
            availableStudyHours = availableStudyHours,
            weakSubjectsCsv = weakSubjects.joinToString(","),
            strongSubjectsCsv = strongSubjects.joinToString(","),
            subjectPrepLevels = prepStr,
            availableBooksNote = availableBooksNote.trim(),
            exerciseExperience = exerciseExperience,
            equipmentCsv = equipment,
            dailyExerciseMinutes = dailyExerciseMinutes,
            staminaLevel = staminaLevel,
            meditationExperience = meditationExperience,
            currentScreenTimeHours = currentScreenTimeHours,
            mainDistractions = mainDistractions.trim(),
            badHabitsToReduce = badHabitsToReduce.trim(),
            desiredGoodHabits = desiredGoodHabits.trim(),
            foodPreferences = foodPreferences.trim(),
            healthRestrictions = healthRestrictions.trim(),
            preferredLanguage = preferredLanguage
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyDeep, Color(0xFF0A162D), NavyDeep)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            if (step > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (step <= 24) "साक्षात्कार • प्रश्न $step / 24" else "अंतिम समीक्षा",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanGlow
                    )
                    if (isEditingExisting && onCancelEdit != null) {
                        OutlinedButton(onClick = onCancelEdit) {
                            Text("बंद करें")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { step.toFloat() / totalSteps.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = ElectricBlue,
                    trackColor = NavyElevated
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "onboarding_step"
                ) { currentStep ->
                    when (currentStep) {
                        0 -> WelcomeHeroStep(onStart = { step = 1 })
                        1 -> QuestionCard(
                            title = "आपका पूरा नाम या पसंदीदा उपनाम क्या है?",
                            subtitle = "हम आपको इसी नाम से रोज़ प्रोत्साहित करेंगे।"
                        ) {
                            HindiTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = "नाम / उपनाम लिखें",
                                placeholder = "उदा. सूरज / आरव",
                                tag = "onboarding_name_input"
                            )
                        }
                        2 -> QuestionCard(
                            title = "आपकी आयु (उम्र) कितनी है?",
                            subtitle = "आयु के अनुसार सुरक्षित और सही व्यायाम योजना तैयार की जाएगी।"
                        ) {
                            HindiTextField(
                                value = ageText,
                                onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(2) },
                                label = "आयु (वर्ष में)",
                                placeholder = "17",
                                keyboardType = KeyboardType.Number,
                                tag = "onboarding_age_input"
                            )
                            QuickChips(
                                options = listOf("16", "17", "18", "19"),
                                selected = ageText,
                                onSelect = { ageText = it }
                            )
                        }
                        3 -> QuestionCard(
                            title = "आपकी कक्षा और शिक्षा बोर्ड कौन-सा है?",
                            subtitle = "आपकी कक्षा और बोर्ड के अनुरूप अध्ययन संरचना बनेगी।"
                        ) {
                            HindiTextField(
                                value = classAndBoard,
                                onValueChange = { classAndBoard = it },
                                label = "कक्षा व बोर्ड"
                            )
                            QuickChips(
                                options = listOf("कक्षा 12 (RBSE)", "कक्षा 12 (CBSE)"),
                                selected = classAndBoard,
                                onSelect = { classAndBoard = it }
                            )
                        }
                        4 -> QuestionCard(
                            title = "आपका शैक्षणिक सत्र और बोर्ड परीक्षा वर्ष क्या है?",
                            subtitle = "RBSE 2026-27 सत्र और 2027-28 बोर्ड परीक्षा लक्ष्य।"
                        ) {
                            HindiTextField(
                                value = sessionExam,
                                onValueChange = { sessionExam = it },
                                label = "सत्र व परीक्षा वर्ष"
                            )
                        }
                        5 -> QuestionCard(
                            title = "आपके सभी मुख्य विषय चुनें",
                            subtitle = "60-दिन की समय-सारिणी में इन विषयों को शामिल किया जाएगा।"
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SubjectType.entries.forEach { subj ->
                                    val active = subj.key in selectedSubjects
                                    FilterChip(
                                        selected = active,
                                        onClick = {
                                            selectedSubjects = if (active && selectedSubjects.size > 1) {
                                                selectedSubjects - subj.key
                                            } else {
                                                selectedSubjects + subj.key
                                            }
                                        },
                                        label = { Text("${subj.emoji} ${subj.hindiName}") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricBlue,
                                            selectedLabelColor = TextIce
                                        )
                                    )
                                }
                            }
                        }
                        6 -> QuestionCard(
                            title = "आपके स्कूल का समय क्या है?",
                            subtitle = "स्कूल के समय को छोड़कर आपकी पढ़ाई का स्लॉट तय होगा।"
                        ) {
                            HindiTextField(
                                value = schoolTiming,
                                onValueChange = { schoolTiming = it },
                                label = "स्कूल समय"
                            )
                            QuickChips(
                                options = listOf("07:30 - 13:00", "08:00 - 13:30", "10:00 - 16:00", "स्व-अध्ययन (No School)"),
                                selected = schoolTiming,
                                onSelect = { schoolTiming = it }
                            )
                        }
                        7 -> QuestionCard(
                            title = "आपकी कोचिंग या ट्यूशन का समय क्या है?",
                            subtitle = "कोचिंग के बाद थकान व समय का संतुलन बनाएंगे।"
                        ) {
                            HindiTextField(
                                value = coachingTiming,
                                onValueChange = { coachingTiming = it },
                                label = "कोचिंग समय"
                            )
                            QuickChips(
                                options = listOf("16:00 - 18:00", "15:30 - 17:30", "कोई कोचिंग नहीं"),
                                selected = coachingTiming,
                                onSelect = { coachingTiming = it }
                            )
                        }
                        8 -> QuestionCard(
                            title = "अभी आप रोज़ कितने घंटे सेल्फ-स्टडी कर पा रहे हैं?",
                            subtitle = "यह आपकी वर्तमान आदत समझने के लिए है।"
                        ) {
                            SliderValueDisplay("${(currentStudyHours * 10).roundToInt() / 10f} घंटे / दिन")
                            Slider(
                                value = currentStudyHours,
                                onValueChange = { currentStudyHours = (it * 2).roundToInt() / 2f },
                                valueRange = 0.5f..10f,
                                colors = SliderDefaults.colors(thumbColor = CyanGlow, activeTrackColor = ElectricBlue)
                            )
                        }
                        9 -> QuestionCard(
                            title = "सुबह जागने का समय क्या रखना चाहते हैं?",
                            subtitle = "सुबह की आदतें और व्यायाम इसी समय से जुड़ेंगे।"
                        ) {
                            HindiTextField(value = wakeUpTime, onValueChange = { wakeUpTime = it }, label = "जागने का समय (HH:MM)")
                            QuickChips(
                                options = listOf("04:30", "05:00", "05:30", "06:00", "06:30"),
                                selected = wakeUpTime,
                                onSelect = { wakeUpTime = it }
                            )
                        }
                        10 -> QuestionCard(
                            title = "रात को सोने का लक्ष्य समय क्या है?",
                            subtitle = "7-8 घंटे की अच्छी नींद पढ़ाई व मांसपेशियों की रिकवरी के लिए ज़रूरी है।"
                        ) {
                            HindiTextField(value = sleepTime, onValueChange = { sleepTime = it }, label = "सोने का समय (HH:MM)")
                            QuickChips(
                                options = listOf("21:30", "22:00", "22:30", "23:00", "23:30"),
                                selected = sleepTime,
                                onSelect = { sleepTime = it }
                            )
                        }
                        11 -> QuestionCard(
                            title = "आप प्रतिदिन कितने घंटे सेल्फ-स्टडी दे सकते हैं?",
                            subtitle = "इसी समय के अनुसार 60 दिनों का वास्तविक अध्ययन लक्ष्य बनेगा।"
                        ) {
                            SliderValueDisplay("${(availableStudyHours * 10).roundToInt() / 10f} घंटे / दिन")
                            Slider(
                                value = availableStudyHours,
                                onValueChange = { availableStudyHours = (it * 2).roundToInt() / 2f },
                                valueRange = 1.5f..12f,
                                colors = SliderDefaults.colors(thumbColor = CyanGlow, activeTrackColor = ElectricBlue)
                            )
                        }
                        12 -> QuestionCard(
                            title = "आपके कमज़ोर और मज़बूत विषय कौन-से हैं?",
                            subtitle = "कमज़ोर विषयों को हम थोड़ा अधिक समय व प्राथमिकता देंगे।"
                        ) {
                            Text("कमज़ोर विषय (अधिक अभ्यास चाहिए):", style = MaterialTheme.typography.labelLarge, color = CyanGlow)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SubjectType.entries.forEach { subj ->
                                    val selected = subj.key in weakSubjects
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            weakSubjects = if (selected) weakSubjects - subj.key else weakSubjects + subj.key
                                        },
                                        label = { Text(subj.shortName) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text("मज़बूत विषय:", style = MaterialTheme.typography.labelLarge, color = EmeraldOk)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SubjectType.entries.forEach { subj ->
                                    val selected = subj.key in strongSubjects
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            strongSubjects = if (selected) strongSubjects - subj.key else strongSubjects + subj.key
                                        },
                                        label = { Text(subj.shortName) }
                                    )
                                }
                            }
                        }
                        13 -> QuestionCard(
                            title = "प्रत्येक विषय में आपकी वर्तमान तैयारी कैसी है?",
                            subtitle = "1 = शुरुआत, 5 = बहुत अच्छी तैयारी"
                        ) {
                            PrepLevelRow("भौतिक विज्ञान", prepPhysics) { prepPhysics = it }
                            PrepLevelRow("रसायन विज्ञान", prepChemistry) { prepChemistry = it }
                            PrepLevelRow("जीव विज्ञान", prepBiology) { prepBiology = it }
                            PrepLevelRow("हिंदी", prepHindi) { prepHindi = it }
                            PrepLevelRow("अंग्रेज़ी", prepEnglish) { prepEnglish = it }
                        }
                        14 -> QuestionCard(
                            title = "आपके पास कौन-सी पुस्तकें और आधिकारिक पाठ्यक्रम PDF उपलब्ध हैं?",
                            subtitle = "अध्ययन टैब में आप कभी भी आधिकारिक RBSE PDF अपलोड कर सकेंगे। हम बिना प्रमाणित PDF के कोई नकली सिलेबस नहीं बनाएंगे।"
                        ) {
                            HindiTextField(
                                value = availableBooksNote,
                                onValueChange = { availableBooksNote = it },
                                label = "उपलब्ध पुस्तकें / PDF विवरण",
                                singleLine = false
                            )
                        }
                        15 -> QuestionCard(
                            title = "व्यायाम (Exercise) का आपका पिछला अनुभव कैसा है?",
                            subtitle = "आपकी क्षमता के अनुसार सुरक्षित शुरुआत करेंगे।"
                        ) {
                            QuickChips(
                                options = listOf("बिल्कुल नया (Zero Experience)", "शुरुआती (Beginner)", "थोड़ा अनुभव (1-3 माह)", "नियमित अभ्यास"),
                                selected = exerciseExperience,
                                onSelect = { exerciseExperience = it }
                            )
                        }
                        16 -> QuestionCard(
                            title = "व्यायाम के लिए आपके पास कौन-से उपकरण उपलब्ध हैं?",
                            subtitle = "बिना किसी उपकरण के भी शानदार बॉडीवेट वर्कआउट उपलब्ध है।"
                        ) {
                            QuickChips(
                                options = listOf("बिना उपकरण (No Equipment)", "डंबल (Dumbbells)", "रेजिस्टेंस बैंड (Resistance Bands)", "जिम (Gym)"),
                                selected = equipment,
                                onSelect = { equipment = it }
                            )
                        }
                        17 -> QuestionCard(
                            title = "आप रोज़ व्यायाम के लिए कितना समय दे सकते हैं?",
                            subtitle = "शुरुआत में 15-30 मिनट पर्याप्त और टिकाऊ होते हैं।"
                        ) {
                            SliderValueDisplay("$dailyExerciseMinutes मिनट / दिन")
                            Slider(
                                value = dailyExerciseMinutes.toFloat(),
                                onValueChange = { dailyExerciseMinutes = (it / 5).roundToInt() * 5 },
                                valueRange = 10f..60f,
                                colors = SliderDefaults.colors(thumbColor = CyanGlow, activeTrackColor = ElectricBlue)
                            )
                        }
                        18 -> QuestionCard(
                            title = "आपका वर्तमान स्टैमिना स्तर कैसा है?",
                            subtitle = "कम स्टैमिना होने पर हम धीरे-धीरे सहनशक्ति बढ़ाएंगे।"
                        ) {
                            QuickChips(
                                options = listOf("कम (Low)", "मध्यम (Moderate)", "अच्छा (Good)"),
                                selected = staminaLevel,
                                onSelect = { staminaLevel = it }
                            )
                        }
                        19 -> QuestionCard(
                            title = "ध्यान (Meditation) का आपका अनुभव कैसा है?",
                            subtitle = "हम 3-5 मिनट की शांत श्वास प्रक्रिया से शुरुआत करेंगे।"
                        ) {
                            QuickChips(
                                options = listOf("शुरुआती (Beginner)", "कभी-कभी किया है", "नियमित अभ्यास"),
                                selected = meditationExperience,
                                onSelect = { meditationExperience = it }
                            )
                        }
                        20 -> QuestionCard(
                            title = "अभी आपका दैनिक मोबाइल स्क्रीन-टाइम कितना है?",
                            subtitle = "इसे धीरे-धीरे कम करके पढ़ाई और नींद सुधारेंगे।"
                        ) {
                            SliderValueDisplay("${(currentScreenTimeHours * 10).roundToInt() / 10f} घंटे / दिन")
                            Slider(
                                value = currentScreenTimeHours,
                                onValueChange = { currentScreenTimeHours = (it * 2).roundToInt() / 2f },
                                valueRange = 0.5f..12f,
                                colors = SliderDefaults.colors(thumbColor = CyanGlow, activeTrackColor = ElectricBlue)
                            )
                        }
                        21 -> QuestionCard(
                            title = "आपका ध्यान भटकाने वाली मुख्य चीज़ें और कम करने योग्य आदतें क्या हैं?",
                            subtitle = "बिना किसी अपराधबोध के हम इन पर धीरे-धीरे नियंत्रण पाएंगे।"
                        ) {
                            HindiTextField(
                                value = mainDistractions,
                                onValueChange = { mainDistractions = it },
                                label = "मुख्य भटकाव (Distractions)",
                                singleLine = false
                            )
                            Spacer(Modifier.height(10.dp))
                            HindiTextField(
                                value = badHabitsToReduce,
                                onValueChange = { badHabitsToReduce = it },
                                label = "कम करने योग्य आदतें",
                                singleLine = false
                            )
                        }
                        22 -> QuestionCard(
                            title = "आप कौन-सी अच्छी आदतें बनाना चाहते हैं?",
                            subtitle = "आदत ट्रैकर में आपको 10 शुरुआती सुझाव भी मिलेंगे।"
                        ) {
                            HindiTextField(
                                value = desiredGoodHabits,
                                onValueChange = { desiredGoodHabits = it },
                                label = "वांछित अच्छी आदतें",
                                singleLine = false
                            )
                        }
                        23 -> QuestionCard(
                            title = "आपका खान-पान और कोई स्वास्थ्य / चोट संबंधी सावधानी?",
                            subtitle = "घुटने, कमर, कंधे या सांस से जुड़ी कोई परेशानी हो तो ज़रूर लिखें ताकि वर्कआउट सुरक्षित रहे।"
                        ) {
                            HindiTextField(
                                value = foodPreferences,
                                onValueChange = { foodPreferences = it },
                                label = "भोजन प्राथमिकता"
                            )
                            Spacer(Modifier.height(10.dp))
                            HindiTextField(
                                value = healthRestrictions,
                                onValueChange = { healthRestrictions = it },
                                label = "स्वास्थ्य / चोट संबंधी सावधानी",
                                singleLine = false
                            )
                            QuickChips(
                                options = listOf("कोई विशेष चोट नहीं", "घुटनों में हल्का दर्द", "कमर दर्द", "कंधे में खिंचाव"),
                                selected = healthRestrictions,
                                onSelect = { healthRestrictions = it }
                            )
                        }
                        24 -> QuestionCard(
                            title = "पसंदीदा भाषा की पुष्टि करें",
                            subtitle = "पूरे ऐप के निर्देश, बटन, टाइमर और दैनिक समीक्षा इसी भाषा में दिखेंगे।"
                        ) {
                            Surface(
                                color = ElectricBlue.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ElectricBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = CyanGlow)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "हिंदी (देवनागरी) — चयनित",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextIce
                                    )
                                }
                            }
                        }
                        25 -> {
                            val preview = buildProfile()
                            SummaryStep(profile = preview)
                        }
                    }
                }
            }

            if (step > 0) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (step > 0) step-- },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("onboarding_back_btn"),
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "पीछे")
                        Spacer(Modifier.width(6.dp))
                        Text("पीछे")
                    }

                    Button(
                        onClick = {
                            if (step < totalSteps) {
                                step++
                            } else {
                                onComplete(buildProfile())
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag("onboarding_next_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (step == totalSteps) EmeraldOk else ElectricBlue,
                            contentColor = if (step == totalSteps) NavyDeep else TextIce
                        )
                    ) {
                        Text(
                            text = if (step == totalSteps) "मेरी 60-दिन योजना शुरू करें" else "आगे बढ़ें",
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = if (step == totalSteps) Icons.Default.RocketLaunch else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeHeroStep(onStart: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        Image(
            painter = painterResource(id = R.drawable.img_welcome_hero_1797158915434),
            contentDescription = "LIFE 60 स्वागत बैनर",
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(22.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(22.dp))
        Text(
            text = "LIFE 60 में आपका स्वागत है",
            style = MaterialTheme.typography.headlineMedium,
            color = TextIce
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "कक्षा 12 RBSE बोर्ड तैयारी, फिटनेस, ध्यान, अच्छी आदतें और स्क्रीन-टाइम अनुशासन — एक साथ अगले 60 दिनों का व्यक्तिगत मार्गदर्शक।",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSlate
        )
        Spacer(Modifier.height(18.dp))
        Life60Card {
            Text(
                text = "शुरू करने से पहले एक छोटा सा परिचय साक्षात्कार होगा (24 छोटे प्रश्न) ताकि आपकी वास्तविक समय-सारिणी, स्वास्थ्य और लक्ष्यों के अनुसार सटीक योजना बने।",
                style = MaterialTheme.typography.bodyMedium,
                color = TextIce
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "• आप बाद में प्रोफ़ाइल से सभी उत्तर कभी भी बदल सकते हैं।\n• सारा डेटा आपके फ़ोन पर पूरी तरह सुरक्षित और ऑफ़लाइन रहेगा।",
                style = MaterialTheme.typography.bodySmall,
                color = CyanGlow
            )
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("welcome_start_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
        ) {
            Text("साक्षात्कार शुरू करें", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun QuestionCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Life60Card(
        containerColor = NavySurface,
        borderColor = NavyBorder
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall, color = TextIce)
        Spacer(Modifier.height(6.dp))
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSlate)
        Spacer(Modifier.height(18.dp))
        content()
    }
}

@Composable
private fun HindiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    tag: String = ""
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { if (placeholder.isNotBlank()) Text(placeholder) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyanGlow,
            unfocusedBorderColor = NavyBorder,
            focusedTextColor = TextIce,
            unfocusedTextColor = TextIce,
            focusedLabelColor = CyanGlow,
            unfocusedLabelColor = TextSlate
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickChips(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Spacer(Modifier.height(10.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = selected == option
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(option) },
                label = { Text(option) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricBlue,
                    selectedLabelColor = TextIce
                )
            )
        }
    }
}

@Composable
private fun SliderValueDisplay(text: String) {
    Surface(
        color = NavyElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CyanGlow.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            color = CyanGlow,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun PrepLevelRow(subjectName: String, level: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(subjectName, style = MaterialTheme.typography.bodyLarge, color = TextIce, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..5).forEach { value ->
                FilterChip(
                    selected = level == value,
                    onClick = { onChange(value) },
                    label = { Text("$value") }
                )
            }
        }
    }
}

@Composable
private fun SummaryStep(profile: UserProfileEntity) {
    Life60Card(borderColor = CyanGlow.copy(alpha = 0.6f)) {
        Text("आपकी प्रोफ़ाइल सारांश ✨", style = MaterialTheme.typography.headlineSmall, color = CyanGlow)
        Spacer(Modifier.height(12.dp))
        SummaryLine("नाम", profile.fullName)
        SummaryLine("आयु व कक्षा", "${profile.age} वर्ष • ${profile.classAndBoard}")
        SummaryLine("सत्र", profile.sessionAndExamYear)
        SummaryLine("स्कूल व कोचिंग", "${profile.schoolTiming} | ${profile.coachingTiming}")
        SummaryLine("जागना व सोना", "${profile.wakeUpTime} से ${profile.sleepTime}")
        SummaryLine("दैनिक अध्ययन लक्ष्य", "${profile.availableStudyHours} घंटे / दिन")
        SummaryLine("व्यायाम योजना", "${profile.dailyExerciseMinutes} मिनट (${profile.equipmentCsv})")
        SummaryLine("स्टैमिना व सावधानी", "${profile.staminaLevel} • ${profile.healthRestrictions}")
        SummaryLine("भाषा", profile.preferredLanguage)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "अब हम आपकी 60-दिन की आदत समय-सारिणी, सुरक्षित फिटनेस प्लान, ध्यान कार्यक्रम और RBSE अध्ययन डैशबोर्ड तैयार कर रहे हैं।",
            style = MaterialTheme.typography.bodySmall,
            color = EmeraldOk
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSlate)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextIce, fontWeight = FontWeight.Medium)
    }
}
