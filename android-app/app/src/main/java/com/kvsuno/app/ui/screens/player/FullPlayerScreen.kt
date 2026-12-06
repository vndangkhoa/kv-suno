package com.kvsuno.app.ui.screens.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kvsuno.app.data.model.LyricLine
import com.kvsuno.app.data.model.Track
import com.kvsuno.app.data.repository.MusicRepository
import com.kvsuno.app.player.PlayerManager
import com.kvsuno.app.ui.adaptive.LocalWindowState
import com.kvsuno.app.ui.components.AcousticArtwork
import com.kvsuno.app.ui.components.GlassSurface
import com.kvsuno.app.ui.components.KvSunoBrandMark
import com.kvsuno.app.ui.components.LyricsSheet
import com.kvsuno.app.ui.components.StudioSectionCard
import com.kvsuno.app.ui.components.TrackListItem
import com.kvsuno.app.ui.components.YtmIcons
import com.kvsuno.app.ui.components.appleHoverFocus
import com.kvsuno.app.ui.components.formatCompactNumber
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import com.kvsuno.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerScreen(
    musicRepo: MusicRepository,
    onCollapse: () -> Unit,
    onNavigateStudio: () -> Unit = {},
    onArtistClick: (name: String, avatarUrl: String, subtitle: String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KVSunoTheme.colors
    val windowState = LocalWindowState.current

    val track by PlayerManager.currentTrack.collectAsState()
    val isPlaying by PlayerManager.isPlaying.collectAsState()
    val currentPosMs by PlayerManager.currentPosition.collectAsState()
    val durationMs by PlayerManager.duration.collectAsState()
    val waveformBars by PlayerManager.waveformBars.collectAsState()
    val isShuffle by PlayerManager.isShuffle.collectAsState()
    val isRepeat by PlayerManager.isRepeat.collectAsState()
    val queue by PlayerManager.queue.collectAsState()
    val queueIndex by PlayerManager.queueIndex.collectAsState()
    val likedIds by PlayerManager.likedTrackIds.collectAsState()
    val downloadedIds by PlayerManager.downloadedTrackIds.collectAsState()
    val downloadProgress by PlayerManager.downloadProgress.collectAsState()
    val lastLoadLatencyMs by PlayerManager.lastLoadLatencyMs.collectAsState()
    val studioTags by musicRepo.studioTags.collectAsState()

    val activeTrack = track ?: return

    var isVisualizerMode by remember { mutableStateOf(false) }
    var selectedDockTab by remember { mutableIntStateOf(1) } // 0=Up Next, 1=Lyrics, 2=Style DNA
    var showCompactBottomSheet by remember { mutableStateOf(false) }
    var showLyricsModalSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var sleepTimerMinutesLeft by remember { mutableIntStateOf(0) }

    var lyrics by remember(activeTrack.id) { mutableStateOf<List<LyricLine>>(emptyList()) }
    var isLoadingLyrics by remember(activeTrack.id) { mutableStateOf(false) }
    var relatedTracks by remember(activeTrack.id) { mutableStateOf<List<Track>>(emptyList()) }
    var isLoadingRelated by remember(activeTrack.id) { mutableStateOf(false) }
    var styleExplanation by remember(activeTrack.id) { mutableStateOf<String?>(null) }

    var isSeeking by remember { mutableStateOf(false) }
    var seekSliderFraction by remember { mutableFloatStateOf(0f) }

    BackHandler(onBack = onCollapse)

    LaunchedEffect(activeTrack.id) {
        isLoadingLyrics = true
        val res = musicRepo.getLyrics(activeTrack.id, activeTrack.title, activeTrack.artist)
        lyrics = res.getOrNull()?.lyrics.orEmpty()
        isLoadingLyrics = false

        isLoadingRelated = true
        relatedTracks = musicRepo.getRecommendations(activeTrack.id).getOrDefault(emptyList())
        isLoadingRelated = false

        if (activeTrack.tags.isNotBlank()) {
            styleExplanation = musicRepo.explainStyle(activeTrack.title, activeTrack.tags, "vi").explanation
        }
    }

    LaunchedEffect(sleepTimerMinutesLeft) {
        if (sleepTimerMinutesLeft > 0) {
            delay(60_000L)
            sleepTimerMinutesLeft -= 1
            if (sleepTimerMinutesLeft == 0 && PlayerManager.isPlaying.value) {
                PlayerManager.togglePlayPause()
                Toast.makeText(context, "Sleep timer paused playback", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val totalDurationMs = if (durationMs > 0L) durationMs else (activeTrack.duration * 1000L).coerceAtLeast(1_000L)
    val liveFraction = (currentPosMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
    val sliderValue = if (isSeeking) seekSliderFraction else liveFraction
    val displayedPosMs = if (isSeeking) (seekSliderFraction * totalDurationMs).toLong() else currentPosMs

    val isLiked = likedIds.contains(activeTrack.id)
    val isDownloaded = downloadedIds.contains(activeTrack.id)
    val dlProgress = downloadProgress[activeTrack.id]

    val shareTrackAction: () -> Unit = {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(
                Intent.EXTRA_TEXT,
                "Listen to '${activeTrack.title}' by ${activeTrack.displayArtistHandle} on KV Suno:\nhttps://suno.com/song/${activeTrack.id}"
            )
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Suno Track"))
    }

    val loadFullStyleAction: () -> Unit = {
        if (activeTrack.tags.isNotBlank()) {
            musicRepo.loadFullStyle(activeTrack.tags)
            Toast.makeText(context, "Loaded Style DNA into Prompt Studio", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "No style tags on this track", Toast.LENGTH_SHORT).show()
        }
    }

    val artistClickAction: () -> Unit = {
        val cleanHandle = activeTrack.handle.ifBlank { activeTrack.artist }.removePrefix("@").trim()
        if (cleanHandle.isNotBlank()) {
            onCollapse()
            onArtistClick(cleanHandle, activeTrack.coverUrl, activeTrack.primaryGenreTag)
        }
    }

    val backgroundBrush = if (colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF0E2219), colors.bgSecondary, colors.bgPrimary)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFE6F0EA), colors.bgPrimary, colors.bgPrimary)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        when {
            windowState.isTabletop -> {
                val topHeightDp = if (windowState.hingeTopDp > 120f) {
                    (windowState.hingeTopDp - 36f).coerceAtLeast(160f)
                } else 0f

                Column(modifier = Modifier.fillMaxSize()) {
                    // Top pane above fold hinge: Header + Artwork/Visualizer
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (topHeightDp > 0f) Modifier.height(topHeightDp.dp)
                                else Modifier.weight(0.45f)
                            )
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PlayerTopHeader(
                            isVisualizerMode = isVisualizerMode,
                            onToggleVisualizer = { isVisualizerMode = it },
                            onCollapse = onCollapse,
                            showMenu = showOverflowMenu,
                            onDismissMenu = { showOverflowMenu = false },
                            onOpenMenu = { showOverflowMenu = true },
                            onLoadStyle = loadFullStyleAction,
                            onShare = shareTrackAction,
                            onDownload = { PlayerManager.toggleDownload(context, activeTrack) },
                            onOpenSleepTimer = { showSleepTimerDialog = true },
                            isDownloaded = isDownloaded
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PlayerVisualStage(
                                track = activeTrack,
                                isPlaying = isPlaying,
                                isVisualizerMode = isVisualizerMode,
                                waveformBars = waveformBars,
                                loadLatencyMs = lastLoadLatencyMs,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                            )
                        }
                    }

                    // Clean physical hinge clearance (no debug text)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(windowState.hingeHeightDp.coerceIn(12f, 28f).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
                    }

                    // Bottom pane below fold hinge: Controls + Docked Queue/Lyrics/DNA
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        TrackMetaHeaderRow(
                            track = activeTrack,
                            isLiked = isLiked,
                            onToggleLike = { PlayerManager.toggleLike(activeTrack.id) },
                            onArtistClick = artistClickAction,
                            onQuickStudio = {
                                loadFullStyleAction()
                                onCollapse()
                                onNavigateStudio()
                            }
                        )
                        PlayerSeekBar(
                            sliderValue = sliderValue,
                            displayedPosMs = displayedPosMs,
                            totalDurationMs = totalDurationMs,
                            onValueChange = {
                                isSeeking = true
                                seekSliderFraction = it
                            },
                            onValueChangeFinished = {
                                isSeeking = false
                                PlayerManager.seekTo((seekSliderFraction * totalDurationMs).toLong())
                            }
                        )
                        PlayerTransportRow(
                            isPlaying = isPlaying,
                            isShuffle = isShuffle,
                            isRepeat = isRepeat,
                            playButtonSize = 58,
                            onToggleShuffle = { PlayerManager.toggleShuffle() },
                            onPrev = { PlayerManager.playPrevious() },
                            onTogglePlay = { PlayerManager.togglePlayPause() },
                            onNext = { PlayerManager.playNext() },
                            onToggleRepeat = { PlayerManager.toggleRepeat() }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        DockedPanelTabsContent(
                            selectedTab = selectedDockTab,
                            onSelectTab = { selectedDockTab = it },
                            track = activeTrack,
                            queue = queue,
                            queueIndex = queueIndex,
                            lyrics = lyrics,
                            isLoadingLyrics = isLoadingLyrics,
                            currentPosMs = currentPosMs,
                            relatedTracks = relatedTracks,
                            isLoadingRelated = isLoadingRelated,
                            styleExplanation = styleExplanation,
                            studioTags = studioTags,
                            onAddStudioTag = { tag ->
                                musicRepo.addStudioTag(tag)
                                Toast.makeText(context, "Added '$tag' to Prompt Studio", Toast.LENGTH_SHORT).show()
                            },
                            onLoadFullStyle = {
                                loadFullStyleAction()
                                onCollapse()
                                onNavigateStudio()
                            },
                            onOpenFullLyrics = { showLyricsModalSheet = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            windowState.useSplitPane -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    val leftPaneModifier = if (windowState.isBook && windowState.hingeStartDp > 220f) {
                        Modifier
                            .width(windowState.hingeStartDp.dp)
                            .fillMaxHeight()
                    } else {
                        Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                    }
                    Column(
                        modifier = leftPaneModifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PlayerTopHeader(
                            isVisualizerMode = isVisualizerMode,
                            onToggleVisualizer = { isVisualizerMode = it },
                            onCollapse = onCollapse,
                            showMenu = showOverflowMenu,
                            onDismissMenu = { showOverflowMenu = false },
                            onOpenMenu = { showOverflowMenu = true },
                            onLoadStyle = loadFullStyleAction,
                            onShare = shareTrackAction,
                            onDownload = { PlayerManager.toggleDownload(context, activeTrack) },
                            onOpenSleepTimer = { showSleepTimerDialog = true },
                            isDownloaded = isDownloaded
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PlayerVisualStage(
                            track = activeTrack,
                            isPlaying = isPlaying,
                            isVisualizerMode = isVisualizerMode,
                            waveformBars = waveformBars,
                            loadLatencyMs = lastLoadLatencyMs,
                            modifier = Modifier
                                .sizeIn(maxWidth = 280.dp, maxHeight = 280.dp)
                                .fillMaxWidth(0.78f)
                                .aspectRatio(1f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        TrackMetaHeaderRow(
                            track = activeTrack,
                            isLiked = isLiked,
                            onToggleLike = { PlayerManager.toggleLike(activeTrack.id) },
                            onArtistClick = artistClickAction,
                            onQuickStudio = {
                                loadFullStyleAction()
                                onCollapse()
                                onNavigateStudio()
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PlayerActionPillsRow(
                            isLiked = isLiked,
                            isDownloaded = isDownloaded,
                            dlProgress = dlProgress,
                            sleepTimerMinutes = sleepTimerMinutesLeft,
                            onToggleLike = { PlayerManager.toggleLike(activeTrack.id) },
                            onLoadStyle = {
                                loadFullStyleAction()
                                onCollapse()
                                onNavigateStudio()
                            },
                            onShowLyrics = { showLyricsModalSheet = true },
                            onDownload = { PlayerManager.toggleDownload(context, activeTrack) },
                            onShare = shareTrackAction,
                            onSleepTimer = { showSleepTimerDialog = true }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PlayerSeekBar(
                            sliderValue = sliderValue,
                            displayedPosMs = displayedPosMs,
                            totalDurationMs = totalDurationMs,
                            onValueChange = {
                                isSeeking = true
                                seekSliderFraction = it
                            },
                            onValueChangeFinished = {
                                isSeeking = false
                                PlayerManager.seekTo((seekSliderFraction * totalDurationMs).toLong())
                            }
                        )
                        PlayerTransportRow(
                            isPlaying = isPlaying,
                            isShuffle = isShuffle,
                            isRepeat = isRepeat,
                            playButtonSize = 64,
                            onToggleShuffle = { PlayerManager.toggleShuffle() },
                            onPrev = { PlayerManager.playPrevious() },
                            onTogglePlay = { PlayerManager.togglePlayPause() },
                            onNext = { PlayerManager.playNext() },
                            onToggleRepeat = { PlayerManager.toggleRepeat() }
                        )
                    }

                    if (windowState.isBook && windowState.hingeWidthDp > 0f) {
                        Spacer(modifier = Modifier.width(windowState.hingeWidthDp.dp))
                    } else {
                        VerticalDivider(thickness = 0.5.dp, color = colors.separator)
                    }

                    DockedPanelTabsContent(
                        selectedTab = selectedDockTab,
                        onSelectTab = { selectedDockTab = it },
                        track = activeTrack,
                        queue = queue,
                        queueIndex = queueIndex,
                        lyrics = lyrics,
                        isLoadingLyrics = isLoadingLyrics,
                        currentPosMs = currentPosMs,
                        relatedTracks = relatedTracks,
                        isLoadingRelated = isLoadingRelated,
                        styleExplanation = styleExplanation,
                        studioTags = studioTags,
                        onAddStudioTag = { tag ->
                            musicRepo.addStudioTag(tag)
                            Toast.makeText(context, "Added '$tag' to Prompt Studio", Toast.LENGTH_SHORT).show()
                        },
                        onLoadFullStyle = {
                            loadFullStyleAction()
                            onCollapse()
                            onNavigateStudio()
                        },
                        onOpenFullLyrics = { showLyricsModalSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            }

            windowState.isFoldablePortraitWatch -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    PlayerTopHeader(
                        isVisualizerMode = isVisualizerMode,
                        onToggleVisualizer = { isVisualizerMode = it },
                        onCollapse = onCollapse,
                        showMenu = showOverflowMenu,
                        onDismissMenu = { showOverflowMenu = false },
                        onOpenMenu = { showOverflowMenu = true },
                        onLoadStyle = loadFullStyleAction,
                        onShare = shareTrackAction,
                        onDownload = { PlayerManager.toggleDownload(context, activeTrack) },
                        onOpenSleepTimer = { showSleepTimerDialog = true },
                        isDownloaded = isDownloaded
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerVisualStage(
                            track = activeTrack,
                            isPlaying = isPlaying,
                            isVisualizerMode = isVisualizerMode,
                            waveformBars = waveformBars,
                            loadLatencyMs = lastLoadLatencyMs,
                            modifier = Modifier.size(164.dp)
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            TrackMetaHeaderRow(
                                track = activeTrack,
                                isLiked = isLiked,
                                onToggleLike = { PlayerManager.toggleLike(activeTrack.id) },
                                onArtistClick = artistClickAction,
                                onQuickStudio = {
                                    loadFullStyleAction()
                                    onCollapse()
                                    onNavigateStudio()
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            PlayerActionPillsRow(
                                isLiked = isLiked,
                                isDownloaded = isDownloaded,
                                dlProgress = dlProgress,
                                sleepTimerMinutes = sleepTimerMinutesLeft,
                                onToggleLike = { PlayerManager.toggleLike(activeTrack.id) },
                                onLoadStyle = {
                                    loadFullStyleAction()
                                    onCollapse()
                                    onNavigateStudio()
                                },
                                onShowLyrics = { showLyricsModalSheet = true },
                                onDownload = { PlayerManager.toggleDownload(context, activeTrack) },
                                onShare = shareTrackAction,
                                onSleepTimer = { showSleepTimerDialog = true }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            PlayerSeekBar(
                                sliderValue = sliderValue,
                                displayedPosMs = displayedPosMs,
                                totalDurationMs = totalDurationMs,
                                onValueChange = {
                                    isSeeking = true
                                    seekSliderFraction = it
                                },
                                onValueChangeFinished = {
                                    isSeeking = false
                                    PlayerManager.seekTo((seekSliderFraction * totalDurationMs).toLong())
                                }
                            )
                            PlayerTransportRow(
                                isPlaying = isPlaying,
                                isShuffle = isShuffle,
                                isRepeat = isRepeat,
                                playButtonSize = 60,
                                onToggleShuffle = { PlayerManager.toggleShuffle() },
                                onPrev = { PlayerManager.playPrevious() },
                                onTogglePlay = { PlayerManager.togglePlayPause() },
                                onNext = { PlayerManager.playNext() },
                                onToggleRepeat = { PlayerManager.toggleRepeat() }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    DockedPanelTabsContent(
                        selectedTab = selectedDockTab,
                        onSelectTab = { selectedDockTab = it },
                        track = activeTrack,
                        queue = queue,
                        queueIndex = queueIndex,
                        lyrics = lyrics,
                        isLoadingLyrics = isLoadingLyrics,
                        currentPosMs = currentPosMs,
                        relatedTracks = relatedTracks,
                        isLoadingRelated = isLoadingRelated,
                        styleExplanation = styleExplanation,
                        studioTags = studioTags,
                        onAddStudioTag = { tag ->
                            musicRepo.addStudioTag(tag)
                            Toast.makeText(context, "Added '$tag' to Prompt Studio", Toast.LENGTH_SHORT).show()
                        },
                        onLoadFullStyle = {
                            loadFullStyleAction()
                            onCollapse()
                            onNavigateStudio()
                        },
                        onOpenFullLyrics = { showLyricsModalSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            else -> {
                // Compact Phone Fullscreen Player + Floating Translucent Bottom Dock
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PlayerTopHeader(
                        isVisualizerMode = isVisualizerMode,
                        onToggleVisualizer = { isVisualizerMode = it },
                        onCollapse = onCollapse,
                        showMenu = showOverflowMenu,
                        onDismissMenu = { showOverflowMenu = false },
                        onOpenMenu = { showOverflowMenu = true },
                        onLoadStyle = loadFullStyleAction,
                        onShare = shareTrackAction,
                        onDownload = { PlayerManager.toggleDownload(context, activeTrack) },
                        onOpenSleepTimer = { showSleepTimerDialog = true },
                        isDownloaded = isDownloaded
                    )

                    Spacer(modifier = Modifier.weight(0.25f))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PlayerVisualStage(
                            track = activeTrack,
                            isPlaying = isPlaying,
                            isVisualizerMode = isVisualizerMode,
                            waveformBars = waveformBars,
                            loadLatencyMs = lastLoadLatencyMs,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                                .sizeIn(maxWidth = 330.dp, maxHeight = 330.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TrackMetaHeaderRow(
                        track = activeTrack,
                        isLiked = isLiked,
                        onToggleLike = { PlayerManager.toggleLike(activeTrack.id) },
                        onArtistClick = artistClickAction,
                        onQuickStudio = {
                            loadFullStyleAction()
                            onCollapse()
                            onNavigateStudio()
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    PlayerActionPillsRow(
                        isLiked = isLiked,
                        isDownloaded = isDownloaded,
                        dlProgress = dlProgress,
                        sleepTimerMinutes = sleepTimerMinutesLeft,
                        onToggleLike = { PlayerManager.toggleLike(activeTrack.id) },
                        onLoadStyle = {
                            loadFullStyleAction()
                            onCollapse()
                            onNavigateStudio()
                        },
                        onShowLyrics = {
                            selectedDockTab = 1
                            showCompactBottomSheet = true
                        },
                        onDownload = { PlayerManager.toggleDownload(context, activeTrack) },
                        onShare = shareTrackAction,
                        onSleepTimer = { showSleepTimerDialog = true }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    PlayerSeekBar(
                        sliderValue = sliderValue,
                        displayedPosMs = displayedPosMs,
                        totalDurationMs = totalDurationMs,
                        onValueChange = {
                            isSeeking = true
                            seekSliderFraction = it
                        },
                        onValueChangeFinished = {
                            isSeeking = false
                            PlayerManager.seekTo((seekSliderFraction * totalDurationMs).toLong())
                        }
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    PlayerTransportRow(
                        isPlaying = isPlaying,
                        isShuffle = isShuffle,
                        isRepeat = isRepeat,
                        playButtonSize = 68,
                        onToggleShuffle = { PlayerManager.toggleShuffle() },
                        onPrev = { PlayerManager.playPrevious() },
                        onTogglePlay = { PlayerManager.togglePlayPause() },
                        onNext = { PlayerManager.playNext() },
                        onToggleRepeat = { PlayerManager.toggleRepeat() }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Floating Translucent Bottom Dock Bar (UP NEXT | LYRICS | STYLE DNA)
                    GlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        strong = true,
                        elevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .pointerInput(Unit) {
                                detectVerticalDragGestures { _, dragAmount ->
                                    if (dragAmount < -18f) showCompactBottomSheet = true
                                }
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colors.labelTertiary.copy(alpha = 0.4f))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                listOf("Up Next", "Lyrics", "Style DNA").forEachIndexed { idx, label ->
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedDockTab = idx
                                                showCompactBottomSheet = true
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selectedDockTab == idx) colors.accent else colors.labelSecondary,
                                            maxLines = 1,
                                            softWrap = false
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

    if (showCompactBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCompactBottomSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.bgSecondary,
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
            DockedPanelTabsContent(
                selectedTab = selectedDockTab,
                onSelectTab = { selectedDockTab = it },
                track = activeTrack,
                queue = queue,
                queueIndex = queueIndex,
                lyrics = lyrics,
                isLoadingLyrics = isLoadingLyrics,
                currentPosMs = currentPosMs,
                relatedTracks = relatedTracks,
                isLoadingRelated = isLoadingRelated,
                styleExplanation = styleExplanation,
                studioTags = studioTags,
                onAddStudioTag = { tag ->
                    musicRepo.addStudioTag(tag)
                    Toast.makeText(context, "Added '$tag' to Prompt Studio", Toast.LENGTH_SHORT).show()
                },
                onLoadFullStyle = {
                    showCompactBottomSheet = false
                    loadFullStyleAction()
                    onCollapse()
                    onNavigateStudio()
                },
                onOpenFullLyrics = {
                    showCompactBottomSheet = false
                    showLyricsModalSheet = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 420.dp, max = 640.dp)
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
            )
        }
    }

    if (showLyricsModalSheet) {
        LyricsSheet(
            lyrics = lyrics,
            currentPositionMs = currentPosMs,
            onDismiss = { showLyricsModalSheet = false }
        )
    }

    if (showSleepTimerDialog) {
        AlertDialog(
            onDismissRequest = { showSleepTimerDialog = false },
            containerColor = colors.bgElevated,
            titleContentColor = colors.labelPrimary,
            textContentColor = colors.labelSecondary,
            title = { Text("Sleep Timer", style = KVSunoType.title3) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 60 to "60 minutes").forEach { (mins, label) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sleepTimerMinutesLeft == mins && mins > 0) colors.accentSoft else colors.bgTertiary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .clickable {
                                    sleepTimerMinutesLeft = mins
                                    showSleepTimerDialog = false
                                    Toast.makeText(
                                        context,
                                        if (mins == 0) "Sleep timer off" else "Playback stops in $mins min",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        ) {
                            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                Text(
                                    text = label,
                                    style = KVSunoType.body,
                                    color = if (sleepTimerMinutesLeft == mins && mins > 0) colors.accent else colors.labelPrimary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepTimerDialog = false }) {
                    Text("Close", style = KVSunoType.headline, color = colors.accent)
                }
            }
        )
    }
}

@Composable
private fun PlayerTopHeader(
    isVisualizerMode: Boolean,
    onToggleVisualizer: (Boolean) -> Unit,
    onCollapse: () -> Unit,
    showMenu: Boolean,
    onDismissMenu: () -> Unit,
    onOpenMenu: () -> Unit,
    onLoadStyle: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    isDownloaded: Boolean
) {
    val colors = KVSunoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onCollapse,
            modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
        ) {
            Icon(
                imageVector = YtmIcons.ChevronDown24,
                contentDescription = "Collapse Player",
                tint = colors.labelPrimary
            )
        }

        // Artwork | Visualizer Segmented Capsule
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.bgTertiary,
            border = BorderStroke(0.5.dp, colors.separator)
        ) {
            Row(modifier = Modifier.padding(3.dp)) {
                listOf(false to "Artwork", true to "Visualizer").forEach { (viz, label) ->
                    val active = isVisualizerMode == viz
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(17.dp))
                            .background(if (active) colors.bgSecondary else Color.Transparent)
                            .clickable { onToggleVisualizer(viz) }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = KVSunoType.caption1.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (active) colors.labelPrimary else colors.labelSecondary
                        )
                    }
                }
            }
        }

        Box {
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
            ) {
                Icon(
                    imageVector = YtmIcons.OverflowVertical24,
                    contentDescription = "More options",
                    tint = colors.labelPrimary
                )
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = onDismissMenu,
                modifier = Modifier.background(colors.bgElevated)
            ) {
                DropdownMenuItem(
                    text = { Text("Load Style DNA into Studio", style = KVSunoType.subheadline, color = colors.labelPrimary) },
                    onClick = {
                        onDismissMenu()
                        onLoadStyle()
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (isDownloaded) "Remove Offline Download" else "Download Offline", style = KVSunoType.subheadline, color = colors.labelPrimary) },
                    onClick = {
                        onDismissMenu()
                        onDownload()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Share Suno Track Link", style = KVSunoType.subheadline, color = colors.labelPrimary) },
                    onClick = {
                        onDismissMenu()
                        onShare()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Sleep Timer", style = KVSunoType.subheadline, color = colors.labelPrimary) },
                    onClick = {
                        onDismissMenu()
                        onOpenSleepTimer()
                    }
                )
            }
        }
    }
}

@Composable
private fun PlayerVisualStage(
    track: Track,
    isPlaying: Boolean,
    isVisualizerMode: Boolean,
    waveformBars: List<Float>,
    loadLatencyMs: Long?,
    modifier: Modifier = Modifier
) {
    val colors = KVSunoTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (isPlaying || reducedMotion) 1.0f else 0.94f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 280),
        label = "artworkPlayScale"
    )
    val eqPhase = if (reducedMotion) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "eqPhase")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "eqPhaseValue"
        ).value
    }

    val stageShape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(elevation = if (colors.isDark) 20.dp else 14.dp, shape = stageShape)
            .clip(stageShape)
            .background(Color(0xFF0E1813))
    ) {
        if (!isVisualizerMode) {
            AcousticArtwork(
                imageUrl = track.coverUrl,
                title = track.title,
                seedKey = track.id,
                shape = stageShape,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(colors.accent.copy(alpha = 0.28f), Color(0xFF0A100D))
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 22.dp)) {
                    val bars = if (waveformBars.isNotEmpty()) waveformBars else List(36) { 0.45f }
                    val sampleCount = 28
                    val step = (bars.size / sampleCount).coerceAtLeast(1)
                    val totalW = size.width
                    val barW = totalW / (sampleCount * 1.6f)
                    val gap = (totalW - barW * sampleCount) / (sampleCount - 1).coerceAtLeast(1)
                    val centerY = size.height * 0.58f

                    for (i in 0 until sampleCount) {
                        val baseAmp = bars[(i * step).coerceAtMost(bars.lastIndex)]
                        val wave = if (isPlaying && !reducedMotion) (0.65f + 0.35f * sin(eqPhase + i * 0.42f)) else 0.55f
                        val h = (size.height * 0.54f * baseAmp * wave).coerceAtLeast(10f)
                        val x = i * (barW + gap)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF30D158), Color(0xFF0A7B3E))
                            ),
                            topLeft = Offset(x, centerY - h / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    KvSunoBrandMark(modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = track.primaryGenreTag.uppercase(Locale.US),
                        style = KVSunoType.caption2,
                        color = Color(0xFF30D158)
                    )
                }
            }
        }

        // Translucent functional badge (>= 11sp)
        GlassSurface(
            shape = RoundedCornerShape(10.dp),
            elevation = 2.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            val badge = buildString {
                append("SUNO AI")
                if (track.modelName.isNotBlank()) append(" • ${track.modelName}")
                append(" • HD")
                if (loadLatencyMs != null && loadLatencyMs in 1L..5000L) {
                    append(" (${loadLatencyMs}ms)")
                }
            }
            Text(
                text = badge,
                style = KVSunoType.caption2,
                color = colors.labelPrimary,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun TrackMetaHeaderRow(
    track: Track,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onArtistClick: () -> Unit,
    onQuickStudio: () -> Unit
) {
    val colors = KVSunoTheme.colors
    val plays = formatCompactNumber(track.viewCount)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title.ifBlank { "Untitled Track" },
                style = KVSunoType.title2,
                color = colors.labelPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onArtistClick)
            ) {
                Text(
                    text = track.displayArtistHandle + if (plays.isNotEmpty()) " • $plays plays" else "",
                    style = KVSunoType.subheadline,
                    color = colors.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onQuickStudio,
            modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
        ) {
            Icon(
                imageVector = YtmIcons.Spark24,
                contentDescription = "Open in Prompt Studio",
                tint = colors.accent
            )
        }
        IconButton(
            onClick = onToggleLike,
            modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
        ) {
            Icon(
                imageVector = if (isLiked) YtmIcons.ThumbUpFilled else YtmIcons.ThumbUpOutline,
                contentDescription = "Like",
                tint = if (isLiked) colors.accent else colors.labelPrimary
            )
        }
    }
}

@Composable
private fun PlayerActionPillsRow(
    isLiked: Boolean,
    isDownloaded: Boolean,
    dlProgress: Float?,
    sleepTimerMinutes: Int,
    onToggleLike: () -> Unit,
    onLoadStyle: () -> Unit,
    onShowLyrics: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onSleepTimer: () -> Unit
) {
    val colors = KVSunoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActionPill(
            icon = if (isLiked) YtmIcons.ThumbUpFilled else YtmIcons.ThumbUpOutline,
            label = if (isLiked) "Liked" else "Like",
            highlighted = isLiked,
            onClick = onToggleLike
        )
        ActionPill(
            icon = YtmIcons.Spark24,
            label = "Studio DNA",
            highlighted = true,
            onClick = onLoadStyle
        )
        ActionPill(
            icon = YtmIcons.LyricsBubble24,
            label = "Lyrics",
            highlighted = false,
            onClick = onShowLyrics
        )
        Surface(
            onClick = onDownload,
            shape = RoundedCornerShape(18.dp),
            color = if (isDownloaded) colors.accentSoft else colors.bgTertiary,
            border = BorderStroke(0.5.dp, if (isDownloaded) colors.accent.copy(alpha = 0.45f) else colors.separator),
            modifier = Modifier.heightIn(min = 38.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
            ) {
                val dlFraction = dlProgress?.let { if (it > 1f) it / 100f else it }?.coerceIn(0f, 1f)
                val dlPercent = dlFraction?.let { (it * 100f).toInt() }
                if (dlFraction != null) {
                    CircularProgressIndicator(
                        progress = { dlFraction },
                        color = colors.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (isDownloaded) YtmIcons.Downloaded24 else YtmIcons.Download24,
                        contentDescription = null,
                        tint = if (isDownloaded) colors.accent else colors.labelPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        dlPercent != null -> "$dlPercent%"
                        isDownloaded -> "Saved"
                        else -> "Save"
                    },
                    style = KVSunoType.caption1.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isDownloaded) colors.accent else colors.labelPrimary
                )
            }
        }
        ActionPill(
            icon = YtmIcons.Share24,
            label = "Share",
            highlighted = false,
            onClick = onShare
        )
        ActionPill(
            icon = YtmIcons.SleepTimer24,
            label = if (sleepTimerMinutes > 0) "${sleepTimerMinutes}m" else "Timer",
            highlighted = sleepTimerMinutes > 0,
            onClick = onSleepTimer
        )
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val colors = KVSunoTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (highlighted) colors.accentSoft else colors.bgTertiary,
        border = BorderStroke(0.5.dp, if (highlighted) colors.accent.copy(alpha = 0.45f) else colors.separator),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .appleHoverFocus(RoundedCornerShape(18.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) colors.accent else colors.labelPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = KVSunoType.caption1.copy(fontWeight = FontWeight.SemiBold),
                color = if (highlighted) colors.accent else colors.labelPrimary
            )
        }
    }
}

@Composable
private fun PlayerSeekBar(
    sliderValue: Float,
    displayedPosMs: Long,
    totalDurationMs: Long,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    val colors = KVSunoTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = sliderValue,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            colors = SliderDefaults.colors(
                thumbColor = colors.labelPrimary,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.separator
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatTimeMs(displayedPosMs),
                style = KVSunoType.tabularTime,
                color = colors.labelSecondary
            )
            Text(
                text = formatTimeMs(totalDurationMs),
                style = KVSunoType.tabularTime,
                color = colors.labelSecondary
            )
        }
    }
}

@Composable
private fun PlayerTransportRow(
    isPlaying: Boolean,
    isShuffle: Boolean,
    isRepeat: Boolean,
    playButtonSize: Int,
    onToggleShuffle: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onToggleRepeat: () -> Unit
) {
    val colors = KVSunoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        IconButton(
            onClick = onToggleShuffle,
            modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
        ) {
            Icon(
                imageVector = YtmIcons.Shuffle24,
                contentDescription = "Shuffle",
                tint = if (isShuffle) colors.accent else colors.labelSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
        IconButton(
            onClick = onPrev,
            modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
        ) {
            Icon(
                imageVector = YtmIcons.SkipPrevious36,
                contentDescription = "Previous",
                tint = colors.labelPrimary,
                modifier = Modifier.size(32.dp)
            )
        }
        Surface(
            onClick = onTogglePlay,
            shape = CircleShape,
            color = colors.labelPrimary,
            modifier = Modifier
                .size(playButtonSize.dp)
                .appleHoverFocus(CircleShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) YtmIcons.Pause36 else YtmIcons.Play36,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = colors.bgSecondary,
                    modifier = Modifier.size((playButtonSize / 2).dp)
                )
            }
        }
        IconButton(
            onClick = onNext,
            modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
        ) {
            Icon(
                imageVector = YtmIcons.SkipNext36,
                contentDescription = "Next",
                tint = colors.labelPrimary,
                modifier = Modifier.size(32.dp)
            )
        }
        IconButton(
            onClick = onToggleRepeat,
            modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
        ) {
            Icon(
                imageVector = if (isRepeat) YtmIcons.RepeatOne24 else YtmIcons.Repeat24,
                contentDescription = "Repeat",
                tint = if (isRepeat) colors.accent else colors.labelSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DockedPanelTabsContent(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    track: Track,
    queue: List<Track>,
    queueIndex: Int,
    lyrics: List<LyricLine>,
    isLoadingLyrics: Boolean,
    currentPosMs: Long,
    relatedTracks: List<Track>,
    isLoadingRelated: Boolean,
    styleExplanation: String?,
    studioTags: List<String>,
    onAddStudioTag: (String) -> Unit,
    onLoadFullStyle: () -> Unit,
    onOpenFullLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KVSunoTheme.colors

    Column(modifier = modifier) {
        // Segmented Apple-style tab bar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.bgTertiary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            Row(modifier = Modifier.padding(3.dp)) {
                listOf(
                    0 to "Up Next (${queue.size})",
                    1 to "Lyrics",
                    2 to "Style DNA"
                ).forEach { (idx, title) ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) colors.bgSecondary else Color.Transparent)
                            .clickable { onSelectTab(idx) }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            style = KVSunoType.caption1.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (active) colors.labelPrimary else colors.labelSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    itemsIndexed(queue, key = { i, t -> "${t.id}_$i" }) { idx, qTrack ->
                        val isActive = idx == queueIndex || qTrack.id == track.id
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isActive) colors.accentSoft else Color.Transparent, RoundedCornerShape(12.dp))
                        ) {
                            TrackListItem(
                                track = qTrack,
                                rankNumber = idx + 1,
                                onTrackClick = { PlayerManager.playTrack(qTrack, queue) },
                                onAddStyleToStudio = onAddStudioTag,
                                queue = queue,
                                showDivider = idx < queue.lastIndex
                            )
                        }
                    }
                    if (queue.isEmpty()) {
                        item {
                            Text(
                                text = "Queue is empty. Play a chart or search result to build your queue.",
                                style = KVSunoType.body,
                                color = colors.labelSecondary,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                }
            }

            1 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lyrics.any { it.time > 0.0 }) "Synced Lyrics" else "Song Lyrics",
                            style = KVSunoType.title3,
                            color = colors.labelPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = {
                                    val copyText = if (lyrics.isNotEmpty()) {
                                        lyrics.joinToString("\n") { it.text }
                                    } else track.promptLyrics
                                    if (copyText.isNotBlank()) {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Suno Lyrics", copyText))
                                        Toast.makeText(context, "Copied lyrics", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = colors.bgTertiary,
                                modifier = Modifier.heightIn(min = 34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "Copy",
                                        style = KVSunoType.caption1.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.labelPrimary
                                    )
                                }
                            }
                            Surface(
                                onClick = onOpenFullLyrics,
                                shape = RoundedCornerShape(14.dp),
                                color = colors.accentSoft,
                                modifier = Modifier.heightIn(min = 34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "Expand",
                                        style = KVSunoType.caption1.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.accent
                                    )
                                }
                            }
                        }
                    }

                    if (isLoadingLyrics) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(28.dp))
                        }
                    } else if (lyrics.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 12.dp)
                        ) {
                            if (track.promptLyrics.isNotBlank()) {
                                Text(
                                    text = track.promptLyrics,
                                    style = KVSunoType.body,
                                    color = colors.labelPrimary
                                )
                            } else {
                                Text(
                                    text = "Instrumental / no prompt lyrics published for this Suno generation.",
                                    style = KVSunoType.body,
                                    color = colors.labelSecondary
                                )
                            }
                        }
                    } else {
                        val isSynced = lyrics.any { it.time > 0.0 }
                        val posSec = currentPosMs / 1000.0
                        val activeIdx = if (isSynced) lyrics.indexOfLast { it.time <= posSec } else -1
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(lyrics) { idx, line ->
                                if (line.isSectionHeader) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.accentSoft,
                                        modifier = Modifier.padding(top = 6.dp)
                                    ) {
                                        Text(
                                            text = line.text,
                                            style = KVSunoType.monoCode.copy(fontWeight = FontWeight.Bold),
                                            color = colors.accent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                } else {
                                    val highlighted = isSynced && idx == activeIdx
                                    Text(
                                        text = line.text,
                                        style = if (highlighted) KVSunoType.title3 else KVSunoType.body,
                                        color = when {
                                            highlighted -> colors.accent
                                            isSynced && abs(idx - activeIdx) <= 2 -> colors.labelPrimary
                                            isSynced -> colors.labelSecondary
                                            else -> colors.labelPrimary
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (line.time > 0.0) {
                                                    Modifier.clickable {
                                                        PlayerManager.seekTo((line.time * 1000.0).toLong())
                                                    }
                                                } else Modifier
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        StudioSectionCard(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Style DNA Inspector",
                                    style = KVSunoType.title3,
                                    color = colors.labelPrimary
                                )
                                Surface(
                                    onClick = onLoadFullStyle,
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.accent,
                                    modifier = Modifier.heightIn(min = 34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                        Text(
                                            text = "Load Full Style",
                                            style = KVSunoType.caption2,
                                            color = colors.onAccent
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val tags = track.styleTagList
                            if (tags.isEmpty()) {
                                Text(
                                    text = "No style descriptors recorded on this track.",
                                    style = KVSunoType.subheadline,
                                    color = colors.labelSecondary
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    tags.forEach { tag ->
                                        val alreadyInStudio = studioTags.any { it.equals(tag, ignoreCase = true) }
                                        Surface(
                                            onClick = { onAddStudioTag(tag) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (alreadyInStudio) colors.accentSoft else colors.bgTertiary,
                                            border = BorderStroke(
                                                0.5.dp,
                                                if (alreadyInStudio) colors.accent.copy(alpha = 0.5f) else colors.separator
                                            ),
                                            modifier = Modifier.heightIn(min = 34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)) {
                                                Text(
                                                    text = if (alreadyInStudio) "✓ $tag" else "+ $tag",
                                                    style = KVSunoType.caption1,
                                                    color = if (alreadyInStudio) colors.accent else colors.labelPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (!styleExplanation.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = styleExplanation,
                                    style = KVSunoType.footnote,
                                    color = colors.labelSecondary
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Similar Suno Tracks",
                            style = KVSunoType.title3,
                            color = colors.labelPrimary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (isLoadingRelated) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(24.dp))
                            }
                        }
                    } else {
                        itemsIndexed(relatedTracks, key = { i, t -> "${t.id}_$i" }) { idx, rel ->
                            TrackListItem(
                                track = rel,
                                onTrackClick = { PlayerManager.playTrack(rel, relatedTracks) },
                                onAddStyleToStudio = onAddStudioTag,
                                queue = relatedTracks,
                                showDivider = idx < relatedTracks.lastIndex
                            )
                        }
                    }
                }
            }
        }
    }
}
