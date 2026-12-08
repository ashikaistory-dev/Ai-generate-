package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Dark Navy & Purple Gradient Theme Tokens
val MidnightNavy = Color(0xFF070B1A)
val DeepNavy = Color(0xFF0D132B)
val CardNavy = Color(0xFF151E3F)
val ElevatedNavy = Color(0xFF1E2A54)
val OutlineNavy = Color(0xFF2B3A70)

val ElectricPurple = Color(0xFF8B5CF6)
val LuminousViolet = Color(0xFFA855F7)
val DeepViolet = Color(0xFF5B21B6)
val SkyCyan = Color(0xFF38BDF8)
val DeepCyan = Color(0xFF0284C7)

val TextWhite = Color(0xFFF8FAFC)
val TextMutedSlate = Color(0xFF94A3B8)

// Light Mode Tokens
val LightBackground = Color(0xFFF3F5FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE9EEFA)
val LightOutline = Color(0xFFCBD5E1)
val LightPrimaryPurple = Color(0xFF6D28D9)
val LightSecondaryCyan = Color(0xFF0284C7)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)

// Semantic Status Colors
val PriorityHigh = Color(0xFFF43F5E)
val PriorityMedium = Color(0xFFF59E0B)
val PriorityLow = Color(0xFF10B981)
val SuccessMint = Color(0xFF10B981)
val WarningAmber = Color(0xFFF59E0B)
val ErrorRose = Color(0xFFFB7185)

object StudyFlowBrushes {
    val primaryGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF6D28D9), Color(0xFF9333EA), Color(0xFF3B82F6))
    )
    val accentGradient = Brush.horizontalGradient(
        colors = listOf(ElectricPurple, SkyCyan)
    )
    val darkHeroScrim = Brush.verticalGradient(
        colors = listOf(Color(0x66070B1A), Color(0xE60D132B))
    )
}
