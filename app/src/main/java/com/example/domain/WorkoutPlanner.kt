package com.example.domain

enum class WorkoutPhase(val hindiTitle: String) {
    WARM_UP("वॉर्म-अप (शरीर को तैयार करें)"),
    MAIN("मुख्य व्यायाम (ताकत व स्टैमिना)"),
    COOL_DOWN("कूल-डाउन व लचीलापन")
}

data class ExerciseStep(
    val id: String,
    val name: String,
    val phase: WorkoutPhase,
    val setsAndReps: String,
    val instructions: String,
    val durationSeconds: Int,
    val restAfterSeconds: Int,
    val breathingTip: String
)

data class DailyWorkoutPlan(
    val dayNumber: Int,
    val title: String,
    val focusArea: String,
    val isRestDay: Boolean,
    val safetyNote: String,
    val exercises: List<ExerciseStep>,
    val totalEstimatedMinutes: Int
)

object WorkoutPlanner {

    /**
     * Builds a safe, progressive beginner workout plan for a 17-year-old student
     * with low stamina, prioritizing bodyweight control, stamina, posture, and recovery.
     * Adapts safely to available equipment and reported health/injury restrictions.
     */
    fun generatePlanForDay(
        dayNumber: Int,
        equipmentCsv: String,
        dailyMinutesBudget: Int,
        staminaLevel: String,
        healthRestrictions: String
    ): DailyWorkoutPlan {
        val normalizedDay = dayNumber.coerceIn(1, 60)
        val hasKneeIssue = healthRestrictions.contains("घुटने", ignoreCase = true) ||
            healthRestrictions.contains("knee", ignoreCase = true)
        val hasBackIssue = healthRestrictions.contains("कमर", ignoreCase = true) ||
            healthRestrictions.contains("पीठ", ignoreCase = true) ||
            healthRestrictions.contains("back", ignoreCase = true)
        val hasShoulderIssue = healthRestrictions.contains("कंध", ignoreCase = true) ||
            healthRestrictions.contains("shoulder", ignoreCase = true)

        val hasDumbbells = equipmentCsv.contains("डंबल", ignoreCase = true) ||
            equipmentCsv.contains("dumbbell", ignoreCase = true)
        val hasBands = equipmentCsv.contains("बैंड", ignoreCase = true) ||
            equipmentCsv.contains("band", ignoreCase = true)

        // Progressive duration scaling gently across weeks 1..9
        val weekNumber = ((normalizedDay - 1) / 7) + 1
        val staminaBonusSec = when {
            staminaLevel.contains("कम") -> 0
            staminaLevel.contains("मध्यम") -> 5
            else -> 10
        }
        val progressionSec = ((weekNumber - 1) * 3).coerceAtMost(18) + staminaBonusSec
        val isRestDay = normalizedDay % 4 == 0 || normalizedDay % 7 == 0

        val safetyNote = buildString {
            append("17 वर्ष की आयु और शुरुआती स्टैमिना के लिए सुरक्षित योजना: केवल सही तकनीक और धीमी प्रगति पर ध्यान दें। किसी भी दर्द पर तुरंत रुकें।")
            if (healthRestrictions.isNotBlank() && !healthRestrictions.contains("कोई विशेष चोट नहीं")) {
                append(" आपकी स्वास्थ्य सीमा ('$healthRestrictions') के अनुसार हल्के विकल्प चुने गए हैं।")
            }
        }

        if (isRestDay) {
            val recoveryExercises = listOf(
                ExerciseStep(
                    id = "rec_1",
                    name = "गहरी श्वास और कंधे घुमाना",
                    phase = WorkoutPhase.WARM_UP,
                    setsAndReps = "2 मिनट धीमी गति",
                    instructions = "सीधे खड़े होकर नाक से गहरी साँस लें और कंधों को धीरे-धीरे गोल घुमाएं।",
                    durationSeconds = 90,
                    restAfterSeconds = 15,
                    breathingTip = "साँस अंदर लेते समय कंधे ऊपर उठाएं।"
                ),
                ExerciseStep(
                    id = "rec_2",
                    name = "बिल्ली-गाय पीठ स्ट्रेच (Cat-Cow Stretch)",
                    phase = WorkoutPhase.COOL_DOWN,
                    setsAndReps = "8-10 धीमे दोहराव",
                    instructions = "मैट पर घुटनों व हाथों के बल आएं। साँस छोड़ते हुए पीठ को गोल करें और साँस लेते हुए धीरे से सीधा करें।",
                    durationSeconds = 90,
                    restAfterSeconds = 15,
                    breathingTip = "हर गति को साँस के साथ जोड़ें।"
                ),
                ExerciseStep(
                    id = "rec_3",
                    name = "चाइल्ड पोज़ विश्राम (Child's Pose)",
                    phase = WorkoutPhase.COOL_DOWN,
                    setsAndReps = "2 मिनट आराम",
                    instructions = "एड़ियों पर बैठकर हाथों को आगे फैलाएं और माथे को मैट पर टिकाकर रीढ़ को आराम दें।",
                    durationSeconds = 120,
                    restAfterSeconds = 0,
                    breathingTip = "पेट से धीमी और गहरी साँस लें।"
                )
            )
            return DailyWorkoutPlan(
                dayNumber = normalizedDay,
                title = "दिन $normalizedDay: रिकवरी और लचीलापन दिवस",
                focusArea = "मांसपेशियों का आराम व स्ट्रेचिंग",
                isRestDay = true,
                safetyNote = safetyNote,
                exercises = recoveryExercises,
                totalEstimatedMinutes = 8
            )
        }

        val warmUp = listOf(
            ExerciseStep(
                id = "wu_march",
                name = if (hasKneeIssue) "हल्का आर्म स्विंग व हील टैप" else "जगह पर धीमी मार्चिंग (Spot Marching)",
                phase = WorkoutPhase.WARM_UP,
                setsAndReps = "1 सेट • लयबद्ध गति",
                instructions = if (hasKneeIssue) "बिना झटके के पैरों की एड़ी आगे टिकाएं और हाथों को सहजता से हिलाएं।" else "पीठ सीधी रखें, घुटने आराम से कमर की ऊँचाई से नीचे उठाएं और हाथों को साथ चलाएं।",
                durationSeconds = 45 + progressionSec,
                restAfterSeconds = 15,
                breathingTip = "सामान्य लय में नाक से साँस लें।"
            ),
            ExerciseStep(
                id = "wu_arm",
                name = "आर्म सर्कल्स और चेस्ट ओपनर",
                phase = WorkoutPhase.WARM_UP,
                setsAndReps = "10 आगे + 10 पीछे",
                instructions = if (hasShoulderIssue) "हाथों को कंधे से नीचे रखकर छोटे और सुरक्षित गोले बनाएं।" else "दोनों हाथों को साइड में फैलाकर धीरे-धीरे छोटे से बड़े गोले बनाएं।",
                durationSeconds = 40,
                restAfterSeconds = 15,
                breathingTip = "सीना खोलते समय साँस अंदर लें।"
            )
        )

        val cycle = normalizedDay % 3
        val mainList = mutableListOf<ExerciseStep>()

        when (cycle) {
            1 -> {
                // Upper body & posture focus
                mainList.add(
                    ExerciseStep(
                        id = "m_pushup",
                        name = if (weekNumber <= 2 || hasShoulderIssue) "दीवार पुश-अप्स (Wall Push-ups)" else "इंक्लाइन / नी पुश-अप्स",
                        phase = WorkoutPhase.MAIN,
                        setsAndReps = "2 सेट × ${8 + weekNumber} दोहराव",
                        instructions = "हथेलियाँ कंधों की चौड़ाई पर रखें, शरीर को एक सीधी रेखा में रखते हुए धीरे-धीरे झुकें और ऊपर आएं।",
                        durationSeconds = 45 + progressionSec,
                        restAfterSeconds = 35,
                        breathingTip = "नीचे जाते समय साँस लें, ऊपर धकेलते समय साँस छोड़ें।"
                    )
                )
                if (hasDumbbells) {
                    mainList.add(
                        ExerciseStep(
                            id = "m_db_curl",
                            name = "हल्के डंबल बाइसेप कर्ल व शोल्डर श्रग्स",
                            phase = WorkoutPhase.MAIN,
                            setsAndReps = "2 सेट × 10 दोहराव",
                            instructions = "कोहनियाँ शरीर के पास स्थिर रखें और बिना कमर झुकाए हल्के डंबल धीरे ऊपर उठाएं।",
                            durationSeconds = 45 + progressionSec,
                            restAfterSeconds = 30,
                            breathingTip = "वजन उठाते समय साँस छोड़ें।"
                        )
                    )
                } else if (hasBands) {
                    mainList.add(
                        ExerciseStep(
                            id = "m_band_row",
                            name = "रेजिस्टेंस बैंड पुल-अपार्ट (पीठ व कंधे)",
                            phase = WorkoutPhase.MAIN,
                            setsAndReps = "2 सेट × 12 दोहराव",
                            instructions = "सीने के सामने बैंड पकड़कर कंधों की ब्लेड्स को पीछे मिलाते हुए बैंड को धीरे फैलाएं।",
                            durationSeconds = 45 + progressionSec,
                            restAfterSeconds = 30,
                            breathingTip = "खींचते समय साँस छोड़ें।"
                        )
                    )
                } else {
                    mainList.add(
                        ExerciseStep(
                            id = "m_superman_pull",
                            name = "स्टैंडिंग बैक स्क्वीज़ (W-Y रेज़)",
                            phase = WorkoutPhase.MAIN,
                            setsAndReps = "2 सेट × 12 दोहराव",
                            instructions = "पीठ सीधी रखकर कोहनियों को पसलियों की ओर लाते हुए पीठ की मांसपेशियों को कसें।",
                            durationSeconds = 40 + progressionSec,
                            restAfterSeconds = 30,
                            breathingTip = "पीठ कसते समय साँस बाहर छोड़ें।"
                        )
                    )
                }
            }
            2 -> {
                // Lower body & stamina focus
                mainList.add(
                    ExerciseStep(
                        id = "m_squat",
                        name = if (hasKneeIssue) "चेयर सपोर्ट हाफ स्क्वाट" else "बॉडीवेट बॉक्स/फ्री स्क्वाट",
                        phase = WorkoutPhase.MAIN,
                        setsAndReps = "2 सेट × ${10 + weekNumber} दोहराव",
                        instructions = "पैर कंधों के बराबर खोलें, कमर पीछे ले जाते हुए आराम से बैठने की मुद्रा में आएं। घुटने पंजों से आगे न जाएं।",
                        durationSeconds = 45 + progressionSec,
                        restAfterSeconds = 35,
                        breathingTip = "नीचे बैठते समय साँस लें, खड़े होते समय छोड़ें।"
                    )
                )
                mainList.add(
                    ExerciseStep(
                        id = "m_glute",
                        name = if (hasBackIssue) "स्टैंडिंग काफ रेज़ (पिंडली व संतुलन)" else "ग्लूट ब्रिज (Glute Bridge)",
                        phase = WorkoutPhase.MAIN,
                        setsAndReps = "2 सेट × 12 दोहराव",
                        instructions = if (hasBackIssue) "दीवार का हल्का सहारा लेकर पंजों पर ऊपर उठें और 2 सेकंड रुकें।" else "पीठ के बल लेटकर घुटने मोड़ें और कूल्हों को धीरे से ऊपर उठाकर 2 सेकंड रोकें।",
                        durationSeconds = 45 + progressionSec,
                        restAfterSeconds = 30,
                        breathingTip = "ऊपर उठाते समय साँस छोड़ें।"
                    )
                )
            }
            else -> {
                // Core, stamina & full-body coordination
                mainList.add(
                    ExerciseStep(
                        id = "m_plank",
                        name = if (hasBackIssue) "दीवार या टेबल पर हाई प्लैंक होल्ड" else "मॉडिफाइड / फोरआर्म प्लैंक",
                        phase = WorkoutPhase.MAIN,
                        setsAndReps = "2 सेट • स्थिर होल्ड",
                        instructions = "पेट की मांसपेशियों को हल्का कसें और कमर को नीचे झुकने न दें। सिर से एड़ी तक सीधी रेखा रखें।",
                        durationSeconds = (25 + weekNumber * 4).coerceAtMost(50),
                        restAfterSeconds = 35,
                        breathingTip = "साँस रोकें नहीं, धीमी साँस जारी रखें।"
                    )
                )
                mainList.add(
                    ExerciseStep(
                        id = "m_stepjacks",
                        name = "लो-इम्पैक्ट स्टेप जैक्स (स्टैमिना बूस्टर)",
                        phase = WorkoutPhase.MAIN,
                        setsAndReps = "2 सेट • सहज गति",
                        instructions = "बिना कूदे एक-एक पैर को बारी-बारी से बगल में रखें और दोनों हाथ ऊपर ले जाएं। हृदय गति धीरे बढ़ाएं।",
                        durationSeconds = 45 + progressionSec,
                        restAfterSeconds = 30,
                        breathingTip = "लयबद्ध तरीके से नाक से साँस लें।"
                    )
                )
            }
        }

        // Add one more stamina finisher if user chose >= 20 min
        if (dailyMinutesBudget >= 20) {
            mainList.add(
                ExerciseStep(
                    id = "m_bird_dog",
                    name = "बर्ड-डॉग संतुलन (Core व Posture)",
                    phase = WorkoutPhase.MAIN,
                    setsAndReps = "2 सेट × 8 प्रति पक्ष",
                    instructions = "हाथों व घुटनों के बल आकर दायां हाथ और बायां पैर धीरे से एक साथ सीधा करें, फिर बदलें।",
                    durationSeconds = 45 + progressionSec,
                    restAfterSeconds = 25,
                    breathingTip = "संतुलन बनाते समय धीमी साँस लें।"
                )
            )
        }

        val coolDown = listOf(
            ExerciseStep(
                id = "cd_stretch",
                name = "हैमस्ट्रिंग और क्वाड हल्का स्ट्रेच",
                phase = WorkoutPhase.COOL_DOWN,
                setsAndReps = "30 सेकंड प्रति पक्ष",
                instructions = "बिना झटका दिए जांघों के आगे और पीछे की मांसपेशियों को आराम से खींचें।",
                durationSeconds = 50,
                restAfterSeconds = 10,
                breathingTip = "साँस छोड़ते हुए शरीर को ढीला छोड़ें।"
            ),
            ExerciseStep(
                id = "cd_breath",
                name = "गहरी रिकवरी साँस (4-4-6 श्वास)",
                phase = WorkoutPhase.COOL_DOWN,
                setsAndReps = "5 शांत चक्र",
                instructions = "आँखें बंद करके 4 सेकंड साँस लें और 6 सेकंड में धीरे से छोड़ें ताकि हृदय गति सामान्य हो।",
                durationSeconds = 60,
                restAfterSeconds = 0,
                breathingTip = "मन और शरीर दोनों को शांत करें।"
            )
        )

        val all = warmUp + mainList + coolDown
        val totalSec = all.sumOf { it.durationSeconds + it.restAfterSeconds }
        val focusName = when (cycle) {
            1 -> "ऊपरी शरीर, मुद्रा और बुनियादी ताकत"
            2 -> "निचला शरीर, संतुलन और स्टैमिना"
            else -> "कोर मजबूती और कार्डियो स्टैमिना"
        }

        return DailyWorkoutPlan(
            dayNumber = normalizedDay,
            title = "दिन $normalizedDay: शुरुआती फिटनेस सत्र",
            focusArea = focusName,
            isRestDay = false,
            safetyNote = safetyNote,
            exercises = all,
            totalEstimatedMinutes = ((totalSec + 59) / 60).coerceAtLeast(10)
        )
    }
}
