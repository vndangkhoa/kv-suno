package com.kvsuno.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kvsuno.app.data.model.LyricLine
import com.kvsuno.app.data.model.Track
import com.kvsuno.app.data.repository.MusicRepository
import com.kvsuno.app.player.PlayerManager
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import java.util.Locale

private fun formatDesktopTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

/**
 * Top Transport & Now Playing Bar for Desktop (>= 1200dp).
 * Adheres to layout.md › Desktop (macOS): critical transport controls live at the top,
 * never pinned to the bottom edge of a resizable desktop window.
 */
@Composable
fun DesktopTopTransportBar(
    track: Track?,
    isPlaying: Boolean,
    isShuffle: Boolean,
    isRepeat: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    isSidebarCollapsed: Boolean,
    isInspectorVisible: Boolean,
    onToggleSidebar: () -> Unit,
    onToggleInspector: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFullPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KVSunoTheme.colors
    val effectiveDuration = if (durationMs > 0L) durationMs else ((track?.duration ?: 0) * 1000L)
    val progress = if (effectiveDuration > 0L) {
        (currentPositionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.glassFillStrong,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Leading: Optional Sidebar expand + Transport controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isSidebarCollapsed) {
                        IconButton(
                            onClick = onToggleSidebar,
                            modifier = Modifier.size(38.dp).appleHoverFocus(CircleShape)
                        ) {
                            Icon(
                                imageVector = YtmIcons.Sidebar24,
                                contentDescription = "Show sidebar",
                                tint = colors.labelSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { PlayerManager.toggleShuffle() },
                        modifier = Modifier.size(36.dp).appleHoverFocus(CircleShape)
                    ) {
                        Icon(
                            imageVector = YtmIcons.Shuffle24,
                            contentDescription = "Shuffle",
                            tint = if (isShuffle) colors.accent else colors.labelSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = { PlayerManager.playPrevious() },
                        enabled = track != null,
                        modifier = Modifier.size(38.dp).appleHoverFocus(CircleShape)
                    ) {
                        Icon(
                            imageVector = YtmIcons.SkipPrevious36,
                            contentDescription = "Previous",
                            tint = if (track != null) colors.labelPrimary else colors.labelTertiary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Surface(
                        onClick = { if (track != null) PlayerManager.togglePlayPause() },
                        enabled = track != null,
                        shape = CircleShape,
                        color = if (track != null) colors.labelPrimary else colors.bgTertiary,
                        modifier = Modifier
                            .size(38.dp)
                            .appleHoverFocus(CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) YtmIcons.Pause24 else YtmIcons.Play24,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = if (track != null) colors.bgSecondary else colors.labelTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { PlayerManager.playNext() },
                        enabled = track != null,
                        modifier = Modifier.size(38.dp).appleHoverFocus(CircleShape)
                    ) {
                        Icon(
                            imageVector = YtmIcons.SkipNext24,
                            contentDescription = "Next",
                            tint = if (track != null) colors.labelPrimary else colors.labelTertiary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = { PlayerManager.toggleRepeat() },
                        modifier = Modifier.size(36.dp).appleHoverFocus(CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isRepeat) YtmIcons.RepeatOne24 else YtmIcons.Repeat24,
                            contentDescription = "Repeat",
                            tint = if (isRepeat) colors.accent else colors.labelSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Center: Compact Now Playing Display Pill
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        onClick = { if (track != null) onOpenFullPlayer() },
                        shape = RoundedCornerShape(12.dp),
                        color = colors.bgTertiary,
                        border = BorderStroke(0.5.dp, colors.separator),
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .height(46.dp)
                            .appleHoverFocus(RoundedCornerShape(12.dp))
                    ) {
                        if (track == null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                KvSunoBrandMark(modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "KV Suno Studio • Ready to Stream",
                                    style = KVSunoType.footnote,
                                    color = colors.labelSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AcousticArtwork(
                                        imageUrl = track.coverUrl,
                                        title = track.title,
                                        seedKey = track.id,
                                        shape = RoundedCornerShape(7.dp),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.labelPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.displayArtistHandle,
                                            style = KVSunoType.caption2,
                                            color = colors.labelSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "${formatDesktopTime(currentPositionMs)} / ${formatDesktopTime(effectiveDuration)}",
                                        style = KVSunoType.tabularTime,
                                        color = colors.labelTertiary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = colors.accent,
                                    trackColor = Color.Transparent,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(2.dp)
                                )
                            }
                        }
                    }
                }

                // Trailing: Quick Search + Inspector Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onOpenSearch,
                        shape = RoundedCornerShape(10.dp),
                        color = colors.bgTertiary,
                        border = BorderStroke(0.5.dp, colors.separator),
                        modifier = Modifier
                            .height(36.dp)
                            .appleHoverFocus(RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = YtmIcons.SearchOutline,
                                contentDescription = "Search",
                                tint = colors.labelSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Search",
                                style = KVSunoType.footnote,
                                color = colors.labelSecondary,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleInspector,
                        shape = RoundedCornerShape(10.dp),
                        color = if (isInspectorVisible) colors.accentSoft else colors.bgTertiary,
                        border = BorderStroke(
                            0.5.dp,
                            if (isInspectorVisible) colors.accent.copy(alpha = 0.4f) else colors.separator
                        ),
                        modifier = Modifier
                            .height(36.dp)
                            .appleHoverFocus(RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = YtmIcons.Inspector24,
                                contentDescription = "Toggle Now Playing Inspector",
                                tint = if (isInspectorVisible) colors.accent else colors.labelSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Inspector",
                                style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isInspectorVisible) colors.accent else colors.labelSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
        }
    }
}

/**
 * Right-hand Now Playing & Style DNA Inspector Pane for Desktop (>= 1200dp).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesktopInspectorPane(
    track: Track?,
    queue: List<Track>,
    queueIndex: Int,
    musicRepo: MusicRepository,
    onOpenFullPlayer: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KVSunoTheme.colors
    val context = LocalContext.current
    val likedIds by PlayerManager.likedTrackIds.collectAsState()
    val studioTags by musicRepo.studioTags.collectAsState()
    var selectedSegment by remember { mutableIntStateOf(0) } // 0=DNA, 1=Lyrics, 2=Queue
    var lyrics by remember(track?.id) { mutableStateOf<List<LyricLine>>(emptyList()) }

    LaunchedEffect(track?.id) {
        if (track != null) {
            val res = musicRepo.getLyrics(track.id, track.title, track.artist)
            lyrics = res.getOrNull()?.lyrics.orEmpty()
        } else {
            lyrics = emptyList()
        }
    }

    Row(
        modifier = modifier
            .width(328.dp)
            .fillMaxHeight()
            .background(colors.bgSecondary)
    ) {
        VerticalDivider(thickness = 0.5.dp, color = colors.separator)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(16.dp)
        ) {
            if (track == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        KvSunoBrandMark(modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Style DNA Inspector",
                            style = KVSunoType.title3,
                            color = colors.labelPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Play any track to inspect its Suno acoustic prompt tags, structure lyrics, and live queue.",
                            style = KVSunoType.subheadline,
                            color = colors.labelSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val isLiked = likedIds.contains(track.id)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleClickable(RoundedCornerShape(12.dp)) { onOpenFullPlayer() }
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AcousticArtwork(
                        imageUrl = track.coverUrl,
                        title = track.title,
                        seedKey = track.id,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = KVSunoType.headline,
                            color = colors.labelPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = track.displayArtistHandle,
                            style = KVSunoType.footnote,
                            color = colors.labelSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { PlayerManager.toggleLike(track.id) },
                        modifier = Modifier.size(40.dp).appleHoverFocus(CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isLiked) YtmIcons.ThumbUpFilled else YtmIcons.ThumbUpOutline,
                            contentDescription = if (isLiked) "Unlike" else "Like",
                            tint = if (isLiked) colors.accent else colors.labelSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Segmented Picker
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.bgTertiary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf("Style DNA", "Lyrics", "Up Next").forEachIndexed { idx, label ->
                            val selected = selectedSegment == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) colors.bgSecondary else Color.Transparent)
                                    .clickable { selectedSegment = idx }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = KVSunoType.caption1.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) colors.labelPrimary else colors.labelSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (selectedSegment) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Acoustic Prompt Tags",
                                    style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.labelSecondary
                                )
                                Surface(
                                    onClick = {
                                        if (track.tags.isNotBlank()) {
                                            musicRepo.loadFullStyle(track.tags)
                                            onOpenStudio()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.accent
                                ) {
                                    Text(
                                        text = "Open in Studio",
                                        style = KVSunoType.caption2,
                                        color = colors.onAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            val tags = track.styleTagList
                            if (tags.isEmpty()) {
                                Text(
                                    text = "No style metadata recorded for this track.",
                                    style = KVSunoType.subheadline,
                                    color = colors.labelSecondary
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    tags.forEach { tag ->
                                        val added = studioTags.any { it.equals(tag, ignoreCase = true) }
                                        Surface(
                                            onClick = {
                                                musicRepo.addStudioTag(tag)
                                                Toast.makeText(context, "Added '$tag' to Studio", Toast.LENGTH_SHORT).show()
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (added) colors.accentSoft else colors.bgTertiary,
                                            border = BorderStroke(
                                                0.5.dp,
                                                if (added) colors.accent.copy(alpha = 0.5f) else colors.separator
                                            )
                                        ) {
                                            Text(
                                                text = if (added) "✓ $tag" else "+ $tag",
                                                style = KVSunoType.caption1,
                                                color = if (added) colors.accent else colors.labelPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Lyrics & Structure",
                                    style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.labelSecondary
                                )
                                val raw = if (lyrics.isNotEmpty()) lyrics.joinToString("\n") { it.text } else track.promptLyrics
                                if (raw.isNotBlank()) {
                                    Surface(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Suno Lyrics", raw))
                                            Toast.makeText(context, "Copied lyrics", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.bgTertiary
                                    ) {
                                        Text(
                                            text = "Copy",
                                            style = KVSunoType.caption2,
                                            color = colors.accent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            if (lyrics.isNotEmpty()) {
                                lyrics.forEach { line ->
                                    if (line.isSectionHeader) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.accentSoft,
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            Text(
                                                text = line.text,
                                                style = KVSunoType.monoCode.copy(fontWeight = FontWeight.Bold),
                                                color = colors.accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = line.text,
                                            style = KVSunoType.subheadline,
                                            color = colors.labelPrimary
                                        )
                                    }
                                }
                            } else if (track.promptLyrics.isNotBlank()) {
                                Text(
                                    text = track.promptLyrics,
                                    style = KVSunoType.subheadline,
                                    color = colors.labelPrimary
                                )
                            } else {
                                Text(
                                    text = "Instrumental / no lyrics published.",
                                    style = KVSunoType.subheadline,
                                    color = colors.labelSecondary
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            itemsIndexed(queue, key = { i, t -> "${t.id}_$i" }) { idx, qTrack ->
                                val isCurrent = idx == queueIndex || qTrack.id == track.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isCurrent) colors.accentSoft else Color.Transparent)
                                        .appleClickable(RoundedCornerShape(10.dp)) {
                                            PlayerManager.playTrack(qTrack, queue)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AcousticArtwork(
                                        imageUrl = qTrack.coverUrl,
                                        title = qTrack.title,
                                        seedKey = qTrack.id,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = qTrack.title,
                                            style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isCurrent) colors.accent else colors.labelPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = qTrack.displayArtistHandle,
                                            style = KVSunoType.caption2,
                                            color = colors.labelSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
