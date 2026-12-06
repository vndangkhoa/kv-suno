package com.kvsuno.app.ui.adaptive

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.CancellationException

/**
 * Window Width Classes & Multi-Form-Factor Classification:
 * - Compact: < 600dp (phones, folded cover screens)
 * - Medium: 600..839dp (unfolded foldable portrait, compact tablets)
 * - Expanded: >= 840dp (tablets 840..1199dp, desktop >= 1200dp)
 */
enum class WidthClass {
    Compact, Medium, Expanded;

    val isCompact: Boolean get() = this == Compact
    val isWide: Boolean get() = this != Compact

    companion object {
        fun forWidthDp(dp: Int): WidthClass = when {
            dp < 600 -> Compact
            dp < 840 -> Medium
            else -> Expanded
        }
    }
}

enum class FoldPosture { Flat, Tabletop, Book }

enum class FormFactor { Mobile, Foldable, Tablet, Desktop }

data class WindowState(
    val widthClass: WidthClass = WidthClass.Compact,
    val widthDp: Int = 360,
    val heightDp: Int = 640,
    val foldPosture: FoldPosture = FoldPosture.Flat,
    val hingeTopDp: Float = 0f,
    val hingeHeightDp: Float = 0f,
    val hingeStartDp: Float = 0f,
    val hingeWidthDp: Float = 0f
) {
    val isCompact: Boolean get() = widthClass.isCompact
    val isWide: Boolean get() = widthClass.isWide
    val isLandscape: Boolean get() = widthDp > heightDp
    val isTabletop: Boolean get() = foldPosture == FoldPosture.Tabletop
    val isBook: Boolean get() = foldPosture == FoldPosture.Book

    val isDesktop: Boolean get() = widthDp >= 1200 && !isTabletop && !isBook
    val isTablet: Boolean get() = widthDp in 840..1199 && !isTabletop && !isBook
    val isFoldableUnfolded: Boolean get() = widthClass == WidthClass.Medium || isTabletop || isBook

    val formFactor: FormFactor
        get() = when {
            isDesktop -> FormFactor.Desktop
            isTabletop || isBook || widthClass == WidthClass.Medium -> FormFactor.Foldable
            widthClass == WidthClass.Expanded -> FormFactor.Tablet
            else -> FormFactor.Mobile
        }

    val useDesktopShell: Boolean get() = isDesktop
    val useSidebarNavigation: Boolean get() = widthDp >= 960 && !isTabletop
    val useNavigationRail: Boolean get() = (isWide && isLandscape) || widthClass == WidthClass.Expanded
    val isFoldablePortraitWatch: Boolean get() = isWide && !isLandscape && !isBook
    val isLandscapeTwoPaneWatch: Boolean
        get() = (isWide && isLandscape) || isBook || (isLandscape && widthDp >= 520 && heightDp < 480)
    val useSplitPane: Boolean
        get() = isLandscapeTwoPaneWatch || widthClass == WidthClass.Expanded || isBook

    /**
     * Always use an even column count on foldable / tablet / desktop so cards never straddle
     * a physical hinge crease (per designing-for-iphone-duo.md › Reserved regions).
     */
    val chartColumns: Int
        get() = when {
            isCompact -> 1
            else -> 2
        }

    val genreTileColumns: Int
        get() = when {
            widthDp >= 840 && !isBook -> 4
            else -> 2
        }
}

val LocalWidthClass = compositionLocalOf { WidthClass.Compact }
val LocalWindowState = compositionLocalOf { WindowState() }

fun computeWindowState(
    widthDp: Int,
    heightDp: Int,
    isHalfOpened: Boolean = false,
    isHorizontalHinge: Boolean = false,
    hingeTopDp: Float = 0f,
    hingeHeightDp: Float = 0f,
    hingeStartDp: Float = 0f,
    hingeWidthDp: Float = 0f
): WindowState {
    val posture = when {
        !isHalfOpened -> FoldPosture.Flat
        isHorizontalHinge -> FoldPosture.Tabletop
        else -> FoldPosture.Book
    }
    return WindowState(
        widthClass = WidthClass.forWidthDp(widthDp),
        widthDp = widthDp,
        heightDp = heightDp,
        foldPosture = posture,
        hingeTopDp = if (posture == FoldPosture.Tabletop) hingeTopDp else 0f,
        hingeHeightDp = if (posture == FoldPosture.Tabletop) hingeHeightDp else 0f,
        hingeStartDp = if (posture == FoldPosture.Book) hingeStartDp else 0f,
        hingeWidthDp = if (posture == FoldPosture.Book) hingeWidthDp else 0f
    )
}

private data class RawFoldInfo(
    val isHalfOpened: Boolean = false,
    val isHorizontalHinge: Boolean = false,
    val leftPx: Int = 0,
    val topPx: Int = 0,
    val widthPx: Int = 0,
    val heightPx: Int = 0
)

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun ProvideWindowState(
    overrideState: WindowState? = null,
    content: @Composable () -> Unit
) {
    if (overrideState != null) {
        CompositionLocalProvider(
            LocalWidthClass provides overrideState.widthClass,
            LocalWindowState provides overrideState
        ) {
            content()
        }
        return
    }

    val config = LocalConfiguration.current
    val widthDp = config.screenWidthDp
    val heightDp = config.screenHeightDp
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val activity = LocalContext.current.findActivity()
    var rawFold by remember(activity) { mutableStateOf(RawFoldInfo()) }

    LaunchedEffect(activity) {
        if (activity == null) return@LaunchedEffect
        try {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .collect { layoutInfo ->
                    val feature = layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull()
                    rawFold = if (feature != null) {
                        RawFoldInfo(
                            isHalfOpened = feature.state == FoldingFeature.State.HALF_OPENED,
                            isHorizontalHinge = feature.orientation == FoldingFeature.Orientation.HORIZONTAL,
                            leftPx = feature.bounds.left,
                            topPx = feature.bounds.top,
                            widthPx = feature.bounds.width(),
                            heightPx = feature.bounds.height()
                        )
                    } else {
                        RawFoldInfo()
                    }
                }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            rawFold = RawFoldInfo()
        }
    }

    val state = remember(widthDp, heightDp, rawFold, density) {
        computeWindowState(
            widthDp = widthDp,
            heightDp = heightDp,
            isHalfOpened = rawFold.isHalfOpened,
            isHorizontalHinge = rawFold.isHorizontalHinge,
            hingeTopDp = rawFold.topPx / density,
            hingeHeightDp = rawFold.heightPx / density,
            hingeStartDp = rawFold.leftPx / density,
            hingeWidthDp = rawFold.widthPx / density
        )
    }

    CompositionLocalProvider(
        LocalWidthClass provides state.widthClass,
        LocalWindowState provides state
    ) {
        content()
    }
}
