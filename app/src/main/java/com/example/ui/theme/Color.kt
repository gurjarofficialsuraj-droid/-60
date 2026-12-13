package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.local.SubjectType

val NavyDeep = Color(0xFF070D1A)
val NavySurface = Color(0xFF0F1A2E)
val NavyElevated = Color(0xFF162440)
val NavyBorder = Color(0xFF23375E)

val ElectricBlue = Color(0xFF3B82F6)
val ElectricBlueSoft = Color(0xFF60A5FA)
val CyanGlow = Color(0xFF22D3EE)
val IndigoAccent = Color(0xFF6366F1)

val EmeraldOk = Color(0xFF10B981)
val AmberWarn = Color(0xFFF59E0B)
val RoseAlert = Color(0xFFF43F5E)
val VioletSoft = Color(0xFFA78BFA)

val TextIce = Color(0xFFF1F5F9)
val TextSlate = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

fun SubjectType.accentColor(): Color = when (this) {
    SubjectType.PHYSICS -> Color(0xFF38BDF8)
    SubjectType.CHEMISTRY -> Color(0xFFA78BFA)
    SubjectType.BIOLOGY -> Color(0xFF34D399)
    SubjectType.HINDI -> Color(0xFFFBBF24)
    SubjectType.ENGLISH -> Color(0xFFFB7185)
}
