package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Primary Solar Heating Red Scale
val SolarRed = Color(0xFFD92014)
val SolarRedDark = Color(0xFFB91C1C)
val SolarRedGlow = Color(0xFFE11D18)
val FlameOrange = Color(0xFFF97316)
val SolarRedSoft = Color(0xFFFFF1F0)

// Primary Obsidian Dark Scale
val Obsidian900 = Color(0xFF111827)
val Obsidian950 = Color(0xFF0F172A)
val Slate700 = Color(0xFF334155)
val Slate600 = Color(0xFF475569)
val Slate500 = Color(0xFF64748B)
val Slate300 = Color(0xFFCBD5E1)
val Slate200 = Color(0xFFE2E8F0)
val Slate100 = Color(0xFFF1F5F9)

// Infinity Azure Cooling Blue Scale
val Azure50 = Color(0xFFEFF8FF)
val Azure100 = Color(0xFFDFF0FF)
val Azure200 = Color(0xFFB8E0FF)
val Azure300 = Color(0xFF7CC7FF)
val Azure400 = Color(0xFF36ABFF)
val Azure500 = Color(0xFF008CFF)
val Azure600 = Color(0xFF0074E0)
val Azure700 = Color(0xFF0062C4)
val Azure800 = Color(0xFF004E9E)
val Azure900 = Color(0xFF003C7A)
val Azure950 = Color(0xFF00244D)
val AzureElectric = Color(0xFF0095FF)
val AzureDeep = Color(0xFF0055FF)

// Status Semantic Tokens
val StatusEmerald = Color(0xFF059669)
val StatusEmeraldBg = Color(0xFFECFDF5)
val StatusAmber = Color(0xFFD97706)
val StatusAmberBg = Color(0xFFFFFBEB)
val StatusDanger = Color(0xFFDC2626)
val StatusDangerBg = Color(0xFFFEF2F2)

// Progressive Dual-Color Background Wash Tokens
val WashTopCoral = Color(0xFFFFFAF9)
val WashTopAzure = Color(0xFFFBFDFF)
val WashMidBlend = Color(0xFFF8F4F9)
val WashDeepRose = Color(0xFFF6E9EE)
val WashDeepAzure = Color(0xFFE6EFFC)
val CardWashLeft = Color(0xFFFFF8F7)
val CardWashRight = Color(0xFFE6F3FF)

// Thermal Hairline Accent Gradient Stops
val ThermalAccentColors = listOf(
    SolarRedGlow,   // 0%
    FlameOrange,    // 22%
    Obsidian900,    // 50%
    AzureElectric,  // 78%
    AzureDeep       // 100%
)
