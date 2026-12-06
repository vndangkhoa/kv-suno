package com.kvsuno.app.ui.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kvsuno.app.data.model.Track
import com.kvsuno.app.player.PlayerManager
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import java.util.Locale

internal fun formatDuration(durationSeconds: Int): String {
    if (durationSeconds <= 0) return ""
    val hours = durationSeconds / 3600
    val minutes = (durationSeconds % 3600) / 60
    val seconds = durationSeconds % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}

internal fun formatCompactNumber(value: Long?): String {
    val n = value ?: 0L
    return when {
        n >= 1_000_000L -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
        n >= 1_000L -> String.format(Locale.US, "%.1fK", n / 1_000.0)
        n > 0L -> n.toString()
        else -> ""
    }
}

private fun shareTrack(context: Context, track: Track) {
    val shareUrl = "https://suno.com/song/${track.id}"
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        putExtra(
            Intent.EXTRA_TEXT,
            "Listen to '${track.title}' by ${track.displayArtistHandle} on KV Suno:\n$shareUrl"
        )
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share Suno Track"))
}

@Composable
fun TrackListItem(
    track: Track,
    onTrackClick: () -> Unit,
    rankNumber: Int? = null,
    isLiked: Boolean = false,
    onLikeClick: (() -> Unit)? = null,
    onAddStyleToStudio: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
    queue: List<Track> = emptyList(),
    onPlayNext: (() -> Unit)? = null,
    showDivider: Boolean = true
) {
    val context = LocalContext.current
    val colors = KVSunoTheme.colors
    val currentTrack by PlayerManager.currentTrack.collectAsState()
    val isPlayerPlaying by PlayerManager.isPlaying.collectAsState()
    val downloadedIds by PlayerManager.downloadedTrackIds.collectAsState()
    val downloadProgress by PlayerManager.downloadProgress.collectAsState()
    val likedIds by PlayerManager.likedTrackIds.collectAsState()

    val isCurrent = currentTrack?.id == track.id
    val isCurrentPlaying = isCurrent && isPlayerPlaying
    val isDownloaded = downloadedIds.contains(track.id)
    val trackDownloadProgress = downloadProgress[track.id]

    var likedOverride by remember(track.id, isLiked) { mutableStateOf<Boolean?>(null) }
    val effectiveLiked = likedOverride ?: (isLiked || likedIds.contains(track.id))

    var showMenuSheet by remember { mutableStateOf(false) }

    val formattedDuration = formatDuration(track.duration)
    val playsStr = formatCompactNumber(track.viewCount)
    val subtitleText = buildString {
        append(track.displayArtistHandle)
        if (playsStr.isNotEmpty()) {
            append(" • ")
            append(playsStr)
        }
        if (formattedDuration.isNotEmpty()) {
            append(" • ")
            append(formattedDuration)
        }
    }

    val toggleLikeAction: () -> Unit = {
        val nextLiked = !effectiveLiked
        if (onLikeClick != null) {
            onLikeClick()
        } else {
            PlayerManager.toggleLike(track.id)
        }
        likedOverride = nextLiked
        Toast.makeText(
            context,
            if (nextLiked) "Saved '${track.title}' to Liked Songs" else "Removed '${track.title}' from Liked Songs",
            Toast.LENGTH_SHORT
        ).show()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .appleClickable(RoundedCornerShape(12.dp)) { onTrackClick() }
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (rankNumber != null) {
                val rankColor = when (rankNumber) {
                    1 -> colors.signalWarning
                    2 -> colors.chartSilver
                    3 -> colors.chartBronze
                    else -> colors.labelTertiary
                }
                Text(
                    text = "$rankNumber",
                    style = KVSunoType.subheadline.copy(
                        fontWeight = if (rankNumber <= 3) FontWeight.Bold else FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = rankColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Box(
                modifier = Modifier.size(50.dp),
                contentAlignment = Alignment.Center
            ) {
                AcousticArtwork(
                    imageUrl = track.coverUrl,
                    title = track.title,
                    seedKey = track.id,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxSize()
                )
                if (isCurrentPlaying) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.scrimDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = YtmIcons.WaveformMusic18,
                            contentDescription = "Playing",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 6.dp)
            ) {
                Text(
                    text = track.title,
                    style = KVSunoType.headline,
                    color = if (isCurrent) colors.accent else colors.labelPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (trackDownloadProgress != null) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 1.5.dp,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    } else if (isDownloaded) {
                        Icon(
                            imageVector = YtmIcons.Downloaded24,
                            contentDescription = "Downloaded",
                            tint = colors.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = subtitleText,
                        style = KVSunoType.subheadline,
                        color = colors.labelSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (onAddStyleToStudio != null && track.tags.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onAddStyleToStudio(track.tags)
                            Toast.makeText(context, "Loaded Style DNA into Prompt Studio", Toast.LENGTH_SHORT).show()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.accentSoft
                    ) {
                        Text(
                            text = "+ DNA",
                            style = KVSunoType.caption2,
                            color = colors.accent,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = { showMenuSheet = true },
                modifier = Modifier
                    .size(48.dp)
                    .appleHoverFocus(CircleShape)
            ) {
                Icon(
                    imageVector = YtmIcons.OverflowVertical24,
                    contentDescription = "Track options",
                    tint = colors.labelSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = colors.separator,
                modifier = Modifier.padding(start = if (rankNumber != null) 112.dp else 78.dp, end = 16.dp)
            )
        }
    }

    if (showMenuSheet) {
        TrackMenuBottomSheet(
            track = track,
            isLiked = effectiveLiked,
            isDownloaded = isDownloaded,
            downloadProgress = trackDownloadProgress,
            onDismiss = { showMenuSheet = false },
            onPlayNext = {
                if (onPlayNext != null) {
                    onPlayNext()
                } else {
                    val baseQueue = queue.ifEmpty { PlayerManager.queue.value }
                    val nextQueue = if (baseQueue.isEmpty()) {
                        listOf(track)
                    } else {
                        listOf(track) + baseQueue.filterNot { it.id == track.id }
                    }
                    PlayerManager.playTrack(track, nextQueue)
                }
                showMenuSheet = false
            },
            onSendStyleToStudio = if (onAddStyleToStudio != null && track.tags.isNotBlank()) {
                {
                    onAddStyleToStudio(track.tags)
                    Toast.makeText(context, "Style DNA loaded into Prompt Studio", Toast.LENGTH_SHORT).show()
                    showMenuSheet = false
                }
            } else null,
            onToggleLike = toggleLikeAction,
            onToggleDownload = {
                PlayerManager.toggleDownload(context, track)
                showMenuSheet = false
            },
            onShare = {
                shareTrack(context, track)
                showMenuSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackMenuBottomSheet(
    track: Track,
    isLiked: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onSendStyleToStudio: (() -> Unit)?,
    onToggleLike: () -> Unit,
    onToggleDownload: () -> Unit,
    onShare: () -> Unit
) {
    val colors = KVSunoTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.bgElevated,
        contentColor = colors.labelPrimary,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.labelTertiary.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AcousticArtwork(
                    imageUrl = track.coverUrl,
                    title = track.title,
                    seedKey = track.id,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(48.dp)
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
                    Text(
                        text = track.displayArtistHandle,
                        style = KVSunoType.subheadline,
                        color = colors.labelSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) YtmIcons.ThumbUpFilled else YtmIcons.ThumbUpOutline,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) colors.accent else colors.labelPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = colors.separator)

            TrackMenuItem(
                icon = YtmIcons.QueueNext24,
                label = "Play Next",
                onClick = onPlayNext
            )
            if (onSendStyleToStudio != null) {
                TrackMenuItem(
                    icon = YtmIcons.Spark24,
                    label = "Load Style DNA into Studio",
                    iconTint = colors.accent,
                    onClick = onSendStyleToStudio
                )
            }
            TrackMenuItem(
                icon = if (isLiked) YtmIcons.CheckCircle24 else YtmIcons.PlaylistAdd24,
                label = if (isLiked) "Remove from Liked Songs" else "Save to Liked Songs",
                onClick = {
                    onToggleLike()
                    onDismiss()
                }
            )
            TrackMenuItem(
                icon = if (isDownloaded) YtmIcons.Downloaded24 else YtmIcons.Download24,
                label = when {
                    downloadProgress != null -> "Downloading ${(downloadProgress * 100).toInt().coerceIn(1, 99)}% (tap to cancel)"
                    isDownloaded -> "Remove Offline Download"
                    else -> "Save Offline (.m4a)"
                },
                onClick = onToggleDownload
            )
            TrackMenuItem(
                icon = YtmIcons.Share24,
                label = "Share Track Link",
                onClick = onShare
            )
        }
    }
}

@Composable
private fun TrackMenuItem(
    icon: ImageVector,
    label: String,
    iconTint: Color = KVSunoTheme.colors.labelPrimary,
    onClick: () -> Unit
) {
    val colors = KVSunoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = label,
            style = KVSunoType.body,
            color = colors.labelPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TrackCardSquare(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KVSunoTheme.colors
    val currentTrack by PlayerManager.currentTrack.collectAsState()
    val isPlayerPlaying by PlayerManager.isPlaying.collectAsState()
    val isCurrent = currentTrack?.id == track.id
    val isCurrentPlaying = isCurrent && isPlayerPlaying

    Column(
        modifier = modifier
            .width(160.dp)
            .appleClickable(RoundedCornerShape(14.dp)) { onClick() }
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(152.dp)
        ) {
            AcousticArtwork(
                imageUrl = track.coverUrl,
                title = track.title,
                seedKey = track.id,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxSize()
            )
            GlassSurface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(34.dp),
                shape = CircleShape,
                elevation = 4.dp
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isCurrentPlaying) YtmIcons.Pause24 else YtmIcons.Play24,
                        contentDescription = if (isCurrentPlaying) "Pause" else "Play",
                        tint = if (isCurrent) colors.accent else colors.labelPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = track.title,
            style = KVSunoType.headline,
            color = if (isCurrent) colors.accent else colors.labelPrimary,
            maxLines = 1,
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

        if (track.primaryGenreTag.isNotBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = colors.bgTertiary
            ) {
                Text(
                    text = track.primaryGenreTag,
                    style = KVSunoType.caption1,
                    color = colors.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}
