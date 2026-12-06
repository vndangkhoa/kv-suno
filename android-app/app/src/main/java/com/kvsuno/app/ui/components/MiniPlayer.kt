package com.kvsuno.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kvsuno.app.data.model.Track
import com.kvsuno.app.player.PlayerManager
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import kotlin.math.roundToInt

/**
 * Floating translucent MiniPlayer capsule (liquid-glass.md functional layer).
 * On Phone & Foldable Portrait it hovers directly above the floating Tab Bar;
 * on Tablet & Foldable Landscape it anchors cleanly at bottom-trailing.
 */
@Composable
fun MiniPlayer(
    track: Track?,
    isPlaying: Boolean,
    progressFraction: Float,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onClickExpand: () -> Unit,
    isFloatingWide: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = KVSunoTheme.colors

    AnimatedVisibility(
        visible = track != null,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
        modifier = modifier
    ) {
        if (track == null) return@AnimatedVisibility

        var isDragging by remember(track.id) { mutableStateOf(false) }
        var dragOffsetPx by remember(track.id) { mutableFloatStateOf(0f) }
        val animatedOffsetPx by animateFloatAsState(
            targetValue = dragOffsetPx,
            animationSpec = if (isDragging) snap() else tween(durationMillis = 180),
            label = "miniPlayerSwipeOffset"
        )
        val swipeThresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
        val capsuleShape = RoundedCornerShape(20.dp)

        GlassSurface(
            modifier = Modifier
                .then(
                    if (isFloatingWide) {
                        Modifier.widthIn(max = 540.dp).fillMaxWidth()
                    } else {
                        Modifier.padding(horizontal = 14.dp).widthIn(max = 560.dp).fillMaxWidth()
                    }
                )
                .height(64.dp)
                .appleHoverFocus(capsuleShape)
                .clickable { onClickExpand() },
            shape = capsuleShape,
            strong = true,
            elevation = 12.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clipToBounds()
                            .pointerInput(track.id) {
                                var totalDrag = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        isDragging = true
                                        totalDrag = 0f
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        totalDrag += dragAmount
                                        dragOffsetPx = (dragOffsetPx + dragAmount)
                                            .coerceIn(-swipeThresholdPx * 1.4f, swipeThresholdPx * 1.4f)
                                    },
                                    onDragEnd = {
                                        when {
                                            totalDrag <= -swipeThresholdPx -> onSkipNext()
                                            totalDrag >= swipeThresholdPx -> PlayerManager.playPrevious()
                                        }
                                        isDragging = false
                                        dragOffsetPx = 0f
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                        dragOffsetPx = 0f
                                    }
                                )
                            },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(animatedOffsetPx.roundToInt(), 0) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AcousticArtwork(
                                imageUrl = track.coverUrl,
                                title = track.title,
                                seedKey = track.id,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(44.dp)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = track.title,
                                    style = KVSunoType.subheadline.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isPlaying) colors.accent else colors.labelPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.displayArtistHandle,
                                    style = KVSunoType.caption1,
                                    color = colors.labelSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isFloatingWide && track.primaryGenreTag.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.accentSoft,
                                    modifier = Modifier
                                        .widthIn(max = 120.dp)
                                        .padding(end = 6.dp)
                                ) {
                                    Text(
                                        text = track.primaryGenreTag,
                                        style = KVSunoType.caption2,
                                        color = colors.accent,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .size(46.dp)
                            .appleHoverFocus(CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) YtmIcons.Pause24 else YtmIcons.Play24,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = colors.labelPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier
                            .size(46.dp)
                            .appleHoverFocus(CircleShape)
                    ) {
                        Icon(
                            imageVector = YtmIcons.SkipNext24,
                            contentDescription = "Next track",
                            tint = colors.labelPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Hairline playback progress cleanly inset inside the rounded capsule
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 3.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(colors.separator)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = progressFraction.coerceIn(0f, 1f))
                            .background(colors.accent)
                    )
                }
            }
        }
    }
}
