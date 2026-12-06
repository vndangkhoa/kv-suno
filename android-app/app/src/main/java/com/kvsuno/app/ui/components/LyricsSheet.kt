package com.kvsuno.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvsuno.app.data.model.LyricLine
import com.kvsuno.app.player.PlayerManager
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import com.kvsuno.app.ui.theme.LocalReducedMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsSheet(
    lyrics: List<LyricLine>,
    currentPositionMs: Long,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KVSunoTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val listState = rememberLazyListState()
    val isSynced = lyrics.any { it.time > 0.0 }
    val currentPositionSeconds = currentPositionMs / 1000.0
    val activeIndex = if (isSynced) {
        lyrics.indexOfLast { it.time <= currentPositionSeconds }.coerceAtLeast(0)
    } else -1

    LaunchedEffect(activeIndex, isSynced) {
        if (isSynced && lyrics.isNotEmpty() && activeIndex in lyrics.indices) {
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.bgSecondary,
        contentColor = colors.labelPrimary,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.labelTertiary.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lyrics & Structure",
                    style = KVSunoType.title2,
                    color = colors.labelPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (lyrics.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                val raw = lyrics.joinToString("\n") { it.text }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Suno Lyrics", raw))
                                Toast.makeText(context, "Copied full lyrics", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text(
                                text = "Copy",
                                style = KVSunoType.headline,
                                color = colors.accent
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = YtmIcons.CloseX24,
                            contentDescription = "Close lyrics",
                            tint = colors.labelPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = colors.separator)

            if (lyrics.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "Loading Suno prompt lyrics...",
                        style = KVSunoType.body,
                        color = colors.labelSecondary
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        itemsIndexed(lyrics) { index, line ->
                            if (line.isSectionHeader) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.accentSoft
                                ) {
                                    Text(
                                        text = line.text,
                                        style = KVSunoType.monoCode.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            } else {
                                val isActive = isSynced && index == activeIndex
                                val targetColor = when {
                                    !isSynced -> colors.labelPrimary
                                    isActive -> colors.accent
                                    else -> colors.labelSecondary
                                }
                                val lineColor by animateColorAsState(
                                    targetValue = targetColor,
                                    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 180),
                                    label = "lyricLineColor"
                                )

                                Text(
                                    text = line.text,
                                    style = if (isActive) {
                                        KVSunoType.title2.copy(lineHeight = 28.sp)
                                    } else {
                                        KVSunoType.title3.copy(fontWeight = FontWeight.Medium, lineHeight = 25.sp)
                                    },
                                    color = lineColor,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = isSynced && line.time > 0.0) {
                                            PlayerManager.seekTo((line.time * 1000).toLong().coerceAtLeast(0L))
                                        }
                                        .padding(vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(16.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(colors.bgSecondary, Color.Transparent)
                                )
                            )
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(24.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, colors.bgSecondary)
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Source: Suno Prompt DNA • KV Suno",
                    style = KVSunoType.caption1,
                    color = colors.labelTertiary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }
    }
}
