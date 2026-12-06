package com.kvsuno.app.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalKVSunoPalette = compositionLocalOf { DarkKVSunoPalette }
val LocalReducedMotion = compositionLocalOf { false }

object KVSunoTheme {
    val colors: KVSunoPalette
        @Composable
        get() = LocalKVSunoPalette.current
}

private fun KVSunoPalette.toMaterialColorScheme() = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSoft,
        onPrimaryContainer = labelPrimary,
        secondary = accent,
        onSecondary = onAccent,
        background = bgPrimary,
        onBackground = labelPrimary,
        surface = bgSecondary,
        onSurface = labelPrimary,
        surfaceVariant = bgTertiary,
        onSurfaceVariant = labelSecondary,
        outline = separator,
        error = signalDestructive,
        onError = onAccent
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSoft,
        onPrimaryContainer = labelPrimary,
        secondary = accent,
        onSecondary = onAccent,
        background = bgPrimary,
        onBackground = labelPrimary,
        surface = bgSecondary,
        onSurface = labelPrimary,
        surfaceVariant = bgTertiary,
        onSurfaceVariant = labelSecondary,
        outline = separator,
        error = signalDestructive,
        onError = onAccent
    )
}

@Composable
fun KVSunoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotionOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkKVSunoPalette else LightKVSunoPalette
    val context = LocalContext.current
    val reducedMotion = reducedMotionOverride ?: remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalKVSunoPalette provides palette,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = palette.toMaterialColorScheme(),
            typography = KVSunoMaterialTypography,
            content = content
        )
    }
}
