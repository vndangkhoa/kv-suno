package com.kvsuno.app.ui.screens.home

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.kvsuno.app.data.model.Track
import com.kvsuno.app.data.repository.MusicRepository
import com.kvsuno.app.player.AudioCacheManager
import com.kvsuno.app.player.PlayerManager
import com.kvsuno.app.ui.adaptive.LocalWindowState
import com.kvsuno.app.ui.components.AcousticArtwork
import com.kvsuno.app.ui.components.AppleFilterChip
import com.kvsuno.app.ui.components.AppleSectionHeader
import com.kvsuno.app.ui.components.KvSunoBrandMark
import com.kvsuno.app.ui.components.LocalBottomChromePadding
import com.kvsuno.app.ui.components.StudioSectionCard
import com.kvsuno.app.ui.components.TrackCardSquare
import com.kvsuno.app.ui.components.TrackListItem
import com.kvsuno.app.ui.components.YtmIcons
import com.kvsuno.app.ui.components.appleClickable
import com.kvsuno.app.ui.components.appleHoverFocus
import com.kvsuno.app.ui.components.formatCompactNumber
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import kotlinx.coroutines.launch

private val sunoHomeChips = listOf(
    "Hot Hits",
    "Nhạc Việt",
    "V-Pop",
    "Ballad",
    "Folk Trap",
    "Bolero",
    "Lo-Fi",
    "Vinahouse",
    "Cinematic"
)

private val creatorSortOptions = listOf(
    "hot" to "Hot Score",
    "plays" to "Most Played",
    "tracks" to "Most Tracks"
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    musicRepo: MusicRepository,
    onNavigateSettings: () -> Unit = {},
    onNavigateStudio: () -> Unit = {},
    onArtistClick: (name: String, avatarUrl: String, subtitle: String) -> Unit = { _, _, _ -> },
    onNavigateSearch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KVSunoTheme.colors
    val windowState = LocalWindowState.current
    val bottomPadding = LocalBottomChromePadding.current

    var chartTracks by remember { mutableStateOf(musicRepo.getCachedSongsChart("hot", false)) }
    var vnChartTracks by remember { mutableStateOf(musicRepo.getCachedSongsChart("hot", true)) }
    var topCreators by remember { mutableStateOf(musicRepo.getCachedCreatorsRanking("hot")) }

    var selectedChip by remember { mutableStateOf<String?>("Hot Hits") }
    val chipTrackCache = remember { mutableStateMapOf<String, List<Track>>() }
    var isFilterLoading by remember { mutableStateOf(false) }

    var selectedCreatorSort by remember { mutableStateOf("hot") }
    var isCreatorsLoading by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(chartTracks.isEmpty()) }
    var showCastDialog by remember { mutableStateOf(false) }

    val likedIds by PlayerManager.likedTrackIds.collectAsState()
    val listState = rememberLazyListState()
    val quickPicksCarouselState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    fun loadCreators(sort: String) {
        coroutineScope.launch {
            isCreatorsLoading = true
            val res = musicRepo.getCreatorsRanking(sort)
            if (res.isSuccess) {
                topCreators = res.getOrDefault(emptyList())
            }
            isCreatorsLoading = false
        }
    }

    fun selectChip(chip: String) {
        if (selectedChip == chip) {
            selectedChip = null
            return
        }
        selectedChip = chip
        if (chip == "Hot Hits" || chip == "Nhạc Việt" || chipTrackCache.containsKey(chip)) {
            return
        }
        coroutineScope.launch {
            isFilterLoading = true
            val res = musicRepo.search(chip)
            if (res.isSuccess) {
                chipTrackCache[chip] = res.getOrDefault(emptyList())
            }
            isFilterLoading = false
        }
    }

    LaunchedEffect(Unit) {
        if (chartTracks.isEmpty()) isLoading = true
        val chartJob = launch {
            val res = musicRepo.getSongsChart(sortBy = "hot", vnOnly = false, limit = 80)
            if (res.isSuccess) {
                val list = res.getOrDefault(emptyList())
                if (list.isNotEmpty()) chartTracks = list
            }
            isLoading = false
        }
        val vnJob = launch {
            val res = musicRepo.getSongsChart(sortBy = "hot", vnOnly = true, limit = 60)
            if (res.isSuccess) {
                val list = res.getOrDefault(emptyList())
                if (list.isNotEmpty()) vnChartTracks = list
            }
        }
        val creatorsJob = launch {
            val res = musicRepo.getCreatorsRanking("hot")
            if (res.isSuccess) {
                val list = res.getOrDefault(emptyList())
                if (list.isNotEmpty()) topCreators = list
            }
        }
        chartJob.join()
        vnJob.join()
        creatorsJob.join()
        isLoading = false
    }

    val activeFilteredTracks = remember(selectedChip, chipTrackCache.toMap(), chartTracks, vnChartTracks) {
        when (selectedChip) {
            null, "Hot Hits" -> chartTracks
            "Nhạc Việt" -> vnChartTracks.ifEmpty { chartTracks.filter { it.isVietnamese } }.ifEmpty { chartTracks }
            else -> {
                val cached = chipTrackCache[selectedChip].orEmpty()
                if (cached.isNotEmpty()) {
                    cached
                } else {
                    val q = selectedChip!!.lowercase()
                    chartTracks.filter {
                        it.tags.lowercase().contains(q) || it.title.lowercase().contains(q)
                    }.ifEmpty { chartTracks }
                }
            }
        }
    }

    val heroTrack = activeFilteredTracks.firstOrNull()
    val quickPicks = remember(activeFilteredTracks) { activeFilteredTracks.drop(1).take(12).ifEmpty { activeFilteredTracks.take(8) } }
    val featuredMixes = remember(vnChartTracks, activeFilteredTracks) {
        (vnChartTracks + activeFilteredTracks).distinctBy { it.id }.take(14)
    }
    val topChartList = remember(activeFilteredTracks) { activeFilteredTracks.take(30) }

    LaunchedEffect(quickPicks) {
        if (quickPicks.isNotEmpty()) {
            AudioCacheManager.preloadTracks(context, quickPicks, maxCount = 4)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
    ) {
        if (isLoading && chartTracks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (windowState.useDesktopShell) Modifier else Modifier.statusBarsPadding())
            ) {
                HomeHeaderBar(
                    showBrandMark = !windowState.useNavigationRail,
                    onCastClick = { showCastDialog = true }
                )
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp)
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                // 1. Clean Large Title Header
                item {
                    Box(
                        modifier = if (windowState.useDesktopShell) Modifier else Modifier.statusBarsPadding()
                    ) {
                        HomeHeaderBar(
                            showBrandMark = !windowState.useNavigationRail,
                            onCastClick = { showCastDialog = true }
                        )
                    }
                }

                // 2. Clean Filter Chips
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sunoHomeChips) { chip ->
                            AppleFilterChip(
                                label = chip,
                                isSelected = selectedChip == chip,
                                onClick = { selectChip(chip) }
                            )
                        }
                    }

                    if (isFilterLoading) {
                        LinearProgressIndicator(
                            color = colors.accent,
                            trackColor = colors.separator,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                                .height(2.dp)
                        )
                    }
                }

                // 3. Editorial Hero Spotlight Card
                if (heroTrack != null) {
                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        HeroSpotlightCard(
                            track = heroTrack,
                            isWide = windowState.isWide,
                            onPlay = { PlayerManager.playTrack(heroTrack, activeFilteredTracks) },
                            onLoadStyle = {
                                if (heroTrack.tags.isNotBlank()) {
                                    musicRepo.loadFullStyle(heroTrack.tags)
                                    Toast.makeText(context, "Loaded Style DNA into Studio", Toast.LENGTH_SHORT).show()
                                }
                                onNavigateStudio()
                            },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }

                // 4. Shelf 1 — Quick Picks (Adaptive: 4-row snap carousel on Phone, 2-col grid on Wide)
                if (quickPicks.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        AppleSectionHeader(
                            eyebrow = selectedChip ?: "Featured Stream",
                            title = "Quick Picks",
                            actionLabel = "Play All",
                            onActionClick = {
                                quickPicks.firstOrNull()?.let { first ->
                                    PlayerManager.playTrack(first, quickPicks)
                                }
                            },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                        )
                    }

                    if (!windowState.isWide) {
                        item {
                            val colWidth = (windowState.widthDp - 44).coerceIn(270, 348).dp
                            val columns = remember(quickPicks) { quickPicks.chunked(4) }
                            LazyRow(
                                state = quickPicksCarouselState,
                                flingBehavior = rememberSnapFlingBehavior(lazyListState = quickPicksCarouselState),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(columns) { columnTracks ->
                                    Column(modifier = Modifier.width(colWidth)) {
                                        columnTracks.forEachIndexed { idx, track ->
                                            TrackListItem(
                                                track = track,
                                                onTrackClick = { PlayerManager.playTrack(track, quickPicks) },
                                                isLiked = likedIds.contains(track.id),
                                                onLikeClick = { PlayerManager.toggleLike(track.id) },
                                                onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                                showDivider = idx < columnTracks.lastIndex
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val gridTracks = quickPicks.take(8)
                        val rows = gridTracks.chunked(2)
                        itemsIndexed(rows) { _, rowTracks ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowTracks.forEach { track ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        TrackListItem(
                                            track = track,
                                            onTrackClick = { PlayerManager.playTrack(track, quickPicks) },
                                            isLiked = likedIds.contains(track.id),
                                            onLikeClick = { PlayerManager.toggleLike(track.id) },
                                            onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) }
                                        )
                                    }
                                }
                                if (rowTracks.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // 5. Shelf 2 — Featured Mixes
                if (featuredMixes.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        AppleSectionHeader(
                            title = "Featured Mixes",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(featuredMixes) { track ->
                                TrackCardSquare(
                                    track = track,
                                    onClick = { PlayerManager.playTrack(track, featuredMixes) }
                                )
                            }
                        }
                    }
                }

                // 6. Shelf 3 — Creators Leaderboard
                item {
                    Spacer(modifier = Modifier.height(26.dp))
                    AppleSectionHeader(
                        title = "Creators Leaderboard",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(creatorSortOptions) { (key, label) ->
                            AppleFilterChip(
                                label = label,
                                isSelected = selectedCreatorSort == key,
                                onClick = {
                                    if (selectedCreatorSort != key) {
                                        selectedCreatorSort = key
                                        loadCreators(key)
                                    }
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (isCreatorsLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = colors.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else if (topCreators.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(topCreators) { index, creator ->
                                val rank = if (creator.rank > 0) creator.rank else index + 1
                                val medalColor = when (rank) {
                                    1 -> colors.signalWarning
                                    2 -> colors.chartSilver
                                    3 -> colors.chartBronze
                                    else -> colors.bgTertiary
                                }
                                val subtitle = buildString {
                                    append("@${creator.cleanHandle}")
                                    val plays = formatCompactNumber(creator.totalPlays)
                                    if (plays.isNotEmpty()) append(" • $plays")
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(132.dp)
                                        .appleClickable(RoundedCornerShape(14.dp)) {
                                            onArtistClick(
                                                creator.cleanHandle,
                                                creator.bestAvatar,
                                                "${creator.bestName} • ${creator.styleFocus}"
                                            )
                                        }
                                        .padding(6.dp)
                                ) {
                                    Box(contentAlignment = Alignment.TopStart) {
                                        AcousticArtwork(
                                            imageUrl = creator.bestAvatar.ifBlank { creator.topSongs.firstOrNull()?.coverUrl.orEmpty() },
                                            title = creator.bestName,
                                            seedKey = creator.cleanHandle,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .size(116.dp)
                                                .border(
                                                    width = if (rank <= 3) 2.dp else 0.5.dp,
                                                    color = if (rank <= 3) medalColor else colors.separator,
                                                    shape = CircleShape
                                                )
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (rank <= 3) medalColor else colors.bgElevated,
                                            border = BorderStroke(1.dp, colors.bgPrimary)
                                        ) {
                                            Text(
                                                text = "#$rank",
                                                style = KVSunoType.caption2,
                                                color = if (rank <= 3) Color.White else colors.labelPrimary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = creator.bestName,
                                        style = KVSunoType.subheadline.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.labelPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = subtitle,
                                        style = KVSunoType.caption1,
                                        color = colors.labelSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                // 7. Shelf 4 — Top Charts (Even columns: 1 Phone, 2 Foldable/Tablet/Desktop)
                if (topChartList.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(26.dp))
                        AppleSectionHeader(
                            title = "Top Charts",
                            actionLabel = "Play All",
                            onActionClick = {
                                topChartList.firstOrNull()?.let { first ->
                                    PlayerManager.playTrack(first, topChartList)
                                }
                            },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }

                    val colCount = windowState.chartColumns
                    if (colCount == 1) {
                        itemsIndexed(topChartList) { index, track ->
                            TrackListItem(
                                track = track,
                                rankNumber = index + 1,
                                onTrackClick = { PlayerManager.playTrack(track, topChartList) },
                                isLiked = likedIds.contains(track.id),
                                onLikeClick = { PlayerManager.toggleLike(track.id) },
                                onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                modifier = Modifier.padding(horizontal = 6.dp),
                                showDivider = index < topChartList.lastIndex
                            )
                        }
                    } else {
                        val rows = topChartList.chunked(colCount)
                        itemsIndexed(rows) { rowIdx, rowTracks ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowTracks.forEachIndexed { colIdx, track ->
                                    val rank = rowIdx * colCount + colIdx + 1
                                    Box(modifier = Modifier.weight(1f)) {
                                        TrackListItem(
                                            track = track,
                                            rankNumber = rank,
                                            onTrackClick = { PlayerManager.playTrack(track, topChartList) },
                                            isLiked = likedIds.contains(track.id),
                                            onLikeClick = { PlayerManager.toggleLike(track.id) },
                                            onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) }
                                        )
                                    }
                                }
                                repeat(colCount - rowTracks.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCastDialog) {
        AlertDialog(
            onDismissRequest = { showCastDialog = false },
            containerColor = colors.bgElevated,
            titleContentColor = colors.labelPrimary,
            textContentColor = colors.labelSecondary,
            title = { Text(text = "Audio Output", style = KVSunoType.title3) },
            text = {
                Text(
                    text = "KV Suno plays through Android Media3 background audio. Use your system audio switcher or Bluetooth settings to route playback to speakers or headphones.",
                    style = KVSunoType.subheadline
                )
            },
            confirmButton = {
                TextButton(onClick = { showCastDialog = false }) {
                    Text("Done", style = KVSunoType.headline, color = colors.accent)
                }
            }
        )
    }
}

@Composable
private fun HomeHeaderBar(
    showBrandMark: Boolean,
    onCastClick: () -> Unit
) {
    val colors = KVSunoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showBrandMark) {
                KvSunoBrandMark(modifier = Modifier.size(30.dp))
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = "Home",
                style = KVSunoType.largeTitle,
                color = colors.labelPrimary,
                maxLines = 1
            )
        }

        IconButton(
            onClick = onCastClick,
            modifier = Modifier
                .size(48.dp)
                .appleHoverFocus(CircleShape)
        ) {
            Icon(
                imageVector = YtmIcons.Cast24,
                contentDescription = "Audio output",
                tint = colors.labelSecondary,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroSpotlightCard(
    track: Track,
    isWide: Boolean,
    onPlay: () -> Unit,
    onLoadStyle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KVSunoTheme.colors
    val plays = formatCompactNumber(track.viewCount)
    val metaLine = buildString {
        append(track.displayArtistHandle)
        if (plays.isNotEmpty()) append(" • $plays plays")
    }

    StudioSectionCard(
        modifier = modifier,
        contentPadding = 16.dp
    ) {
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                AcousticArtwork(
                    imageUrl = track.coverUrl,
                    title = track.title,
                    seedKey = track.id,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(152.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FEATURED TRACK",
                        style = KVSunoType.caption2,
                        color = colors.accent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = track.title,
                        style = KVSunoType.title1,
                        color = colors.labelPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = metaLine,
                        style = KVSunoType.subheadline,
                        color = colors.labelSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (track.styleTagList.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            track.styleTagList.take(4).forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.bgTertiary
                                ) {
                                    Text(
                                        text = tag,
                                        style = KVSunoType.caption1,
                                        color = colors.labelSecondary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onPlay,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Icon(
                                imageVector = YtmIcons.Play24,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Play Now",
                                style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = onLoadStyle,
                            border = BorderStroke(1.dp, colors.separator),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Text(
                                text = "Inspect DNA",
                                style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.labelPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AcousticArtwork(
                    imageUrl = track.coverUrl,
                    title = track.title,
                    seedKey = track.id,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(84.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FEATURED TRACK",
                        style = KVSunoType.caption2,
                        color = colors.accent
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = track.title,
                        style = KVSunoType.title3,
                        color = colors.labelPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = metaLine,
                        style = KVSunoType.footnote,
                        color = colors.labelSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Icon(
                        imageVector = YtmIcons.Play24,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Play Now",
                        style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onLoadStyle,
                    border = BorderStroke(1.dp, colors.separator),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text(
                        text = "Studio DNA",
                        style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.labelPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
