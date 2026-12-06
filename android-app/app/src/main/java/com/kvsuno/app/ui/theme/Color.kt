package com.kvsuno.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Semantic Apple-HIG-inspired palette for KV Suno.
 * Two-layer model (liquid-glass.md):
 *  - Content layer uses bgPrimary / bgSecondary / bgTertiary (never glass).
 *  - Functional floating layer uses glassFill / glassFillStrong / glassBorder.
 * Every text/surface pair meets WCAG AA (>= 4.5:1 body, >= 7:1 primary).
 */
@Immutable
data class KVSunoPalette(
    val isDark: Boolean,
    val bgPrimary: Color,
    val bgSecondary: Color,
    val bgTertiary: Color,
    val bgElevated: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassBorder: Color,
    val labelPrimary: Color,
    val labelSecondary: Color,
    val labelTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val signalWarning: Color,
    val signalDestructive: Color,
    val separator: Color,
    val hoverFill: Color,
    val focusRing: Color,
    val scrimDark: Color,
    val chartSilver: Color,
    val chartBronze: Color
)

val LightKVSunoPalette = KVSunoPalette(
    isDark = false,
    bgPrimary = Color(0xFFF5F5F7),
    bgSecondary = Color(0xFFFFFFFF),
    bgTertiary = Color(0xFFEBEBF0),
    bgElevated = Color(0xFFFFFFFF),
    glassFill = Color(0xEBFFFFFF),
    glassFillStrong = Color(0xF7FFFFFF),
    glassBorder = Color(0x1F000000),
    labelPrimary = Color(0xFF111114),
    labelSecondary = Color(0xFF515158),
    labelTertiary = Color(0xFF63636C),
    accent = Color(0xFF0A7B3E),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0x1A0A7B3E),
    signalWarning = Color(0xFFB25E09),
    signalDestructive = Color(0xFFD70015),
    separator = Color(0x1A111114),
    hoverFill = Color(0x0F111114),
    focusRing = Color(0xFF0A7B3E),
    scrimDark = Color(0x73000000),
    chartSilver = Color(0xFF6E737D),
    chartBronze = Color(0xFF9A5B25)
)

val DarkKVSunoPalette = KVSunoPalette(
    isDark = true,
    bgPrimary = Color(0xFF0C0C0E),
    bgSecondary = Color(0xFF161619),
    bgTertiary = Color(0xFF222226),
    bgElevated = Color(0xFF1D1D21),
    glassFill = Color(0xE01B1B1F),
    glassFillStrong = Color(0xF218181C),
    glassBorder = Color(0x24FFFFFF),
    labelPrimary = Color(0xFFF5F5F7),
    labelSecondary = Color(0xFFA1A1AA),
    labelTertiary = Color(0xFF8E8E98),
    accent = Color(0xFF30D158),
    onAccent = Color(0xFF08140C),
    accentSoft = Color(0x2430D158),
    signalWarning = Color(0xFFFF9F0A),
    signalDestructive = Color(0xFFFF453A),
    separator = Color(0x1FF5F5F7),
    hoverFill = Color(0x14FFFFFF),
    focusRing = Color(0xFF30D158),
    scrimDark = Color(0x99000000),
    chartSilver = Color(0xFFC0C4CC),
    chartBronze = Color(0xFFD4884E)
)
