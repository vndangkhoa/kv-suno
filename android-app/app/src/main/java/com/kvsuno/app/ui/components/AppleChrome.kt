package com.kvsuno.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import kotlin.math.abs

val LocalBottomChromePadding = compositionLocalOf { 28.dp }

/**
 * Functional-layer-only translucent glass surface (liquid-glass.md).
 * Never use inside the content layer (cards, list rows, backgrounds).
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    strong: Boolean = false,
    elevation: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = KVSunoTheme.colors
    val fill = if (strong) colors.glassFillStrong else colors.glassFill
    Box(
        modifier = modifier
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(fill)
            .border(width = 0.75.dp, color = colors.glassBorder, shape = shape),
        content = content
    )
}

/**
 * Content-layer opaque grouped card (bgSecondary + subtle hairline separator).
 */
@Composable
fun StudioSectionCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = KVSunoTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = colors.bgSecondary,
        border = BorderStroke(0.5.dp, colors.separator),
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Clean monochrome/jade capsule filter chip with >= 44dp touch ergonomics on compact screens
 * and crisp hover/focus feedback on desktop.
 */
@Composable
fun AppleFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KVSunoTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val bgColor = if (isSelected) colors.labelPrimary else colors.bgTertiary
    val textColor = if (isSelected) colors.bgSecondary else colors.labelPrimary

    Surface(
        onClick = onClick,
        shape = shape,
        color = bgColor,
        border = if (isSelected) null else BorderStroke(0.5.dp, colors.separator),
        modifier = modifier
            .heightIn(min = 38.dp)
            .appleHoverFocus(shape = shape)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = KVSunoType.subheadline.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = textColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Editorial section header with optional eyebrow & trailing action link.
 */
@Composable
fun AppleSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val colors = KVSunoTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (!eyebrow.isNullOrBlank()) {
                Text(
                    text = eyebrow,
                    style = KVSunoType.caption1.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = title,
                style = KVSunoType.title2,
                color = colors.labelPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Surface(
                onClick = onActionClick,
                shape = RoundedCornerShape(18.dp),
                color = colors.accentSoft,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .appleHoverFocus(RoundedCornerShape(18.dp))
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Deterministic studio-grade artwork container. Layers AsyncImage over a rich tonal
 * gradient + acoustic groove rings so loading states, offline files, and headless renders
 * always display cohesive art rather than blank boxes.
 */
private val artworkPalettes = listOf(
    Color(0xFF0A7B3E) to Color(0xFF0E3B2E),
    Color(0xFF1E4E79) to Color(0xFF10253B),
    Color(0xFF6B3FA0) to Color(0xFF281845),
    Color(0xFFA04B2D) to Color(0xFF3E1C11),
    Color(0xFF176B6B) to Color(0xFF0C2E33),
    Color(0xFF8C4A6E) to Color(0xFF36192B)
)

@Composable
fun AcousticArtwork(
    imageUrl: String,
    title: String,
    seedKey: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    showMonogramOverlay: Boolean = true
) {
    val pair = remember(seedKey, title) {
        val idx = abs((seedKey.ifBlank { title }).hashCode()) % artworkPalettes.size
        artworkPalettes[idx]
    }
    val initial = remember(title) {
        title.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "S"
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(pair.first, pair.second)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val minDim = size.minDimension
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = minDim * 0.36f,
                center = c,
                style = Stroke(width = (minDim * 0.02f).coerceAtLeast(1f))
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = minDim * 0.22f,
                center = c,
                style = Stroke(width = (minDim * 0.015f).coerceAtLeast(1f))
            )
        }
        if (showMonogramOverlay) {
            Text(
                text = initial,
                style = KVSunoType.title3.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
        if (imageUrl.isNotBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Scroll-edge fade band so content scrolling beneath floating glass bars softens cleanly
 * instead of colliding abruptly (liquid-glass.md › Review checklist #6).
 */
@Composable
fun ScrollEdgeFade(
    atBottom: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp
) {
    val bg = KVSunoTheme.colors.bgPrimary
    val colors = if (atBottom) {
        listOf(Color.Transparent, bg.copy(alpha = 0.88f), bg)
    } else {
        listOf(bg, bg.copy(alpha = 0.88f), Color.Transparent)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(Brush.verticalGradient(colors = colors))
    )
}

/**
 * Adds desktop pointer hover wash + keyboard focus ring without disturbing touch behavior.
 */
fun Modifier.appleHoverFocus(
    shape: Shape = RoundedCornerShape(12.dp),
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    val colors = KVSunoTheme.colors
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isHovered by source.collectIsHoveredAsState()
    val isFocused by source.collectIsFocusedAsState()

    this
        .hoverable(interactionSource = source)
        .focusable(interactionSource = source)
        .then(
            if (isHovered) Modifier.background(colors.hoverFill, shape)
            else Modifier
        )
        .then(
            if (isFocused) Modifier.border(2.dp, colors.focusRing, shape)
            else Modifier
        )
}

/**
 * Clickable helper with hover/focus states for desktop and accessible role semantics.
 */
fun Modifier.appleClickable(
    shape: Shape = RoundedCornerShape(12.dp),
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    this
        .clip(shape)
        .appleHoverFocus(shape = shape, interactionSource = source)
        .clickable(
            interactionSource = source,
            indication = null,
            role = role,
            onClick = onClick
        )
}
