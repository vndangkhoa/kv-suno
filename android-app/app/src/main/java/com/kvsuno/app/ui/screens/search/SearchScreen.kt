package com.kvsuno.app.ui.screens.search

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kvsuno.app.data.api.DirectSunoClient
import com.kvsuno.app.data.model.CreatorHit
import com.kvsuno.app.data.model.Track
import com.kvsuno.app.data.repository.MusicRepository
import com.kvsuno.app.player.PlayerManager
import com.kvsuno.app.ui.adaptive.LocalWindowState
import com.kvsuno.app.ui.components.AcousticArtwork
import com.kvsuno.app.ui.components.AppleFilterChip
import com.kvsuno.app.ui.components.AppleSectionHeader
import com.kvsuno.app.ui.components.LocalBottomChromePadding
import com.kvsuno.app.ui.components.StudioSectionCard
import com.kvsuno.app.ui.components.TrackListItem
import com.kvsuno.app.ui.components.YtmIcons
import com.kvsuno.app.ui.components.appleClickable
import com.kvsuno.app.ui.components.appleHoverFocus
import com.kvsuno.app.ui.components.formatCompactNumber
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class ExploreMoodTile(
    val label: String,
    val query: String,
    val dotColor: Color
)

private val exploreMoodTiles = listOf(
    ExploreMoodTile("V-Pop Ballad", "v-pop", Color(0xFF0A7B3E)),
    ExploreMoodTile("Folk Trap", "folk trap", Color(0xFFD97706)),
    ExploreMoodTile("Bolero Trữ Tình", "bolero", Color(0xFF2563EB)),
    ExploreMoodTile("Vinahouse Club", "vinahouse", Color(0xFFDC2626)),
    ExploreMoodTile("Sapa Lo-Fi Chill", "lo-fi", Color(0xFF9333EA)),
    ExploreMoodTile("Cinematic Epic", "cinematic", Color(0xFF0D9488)),
    ExploreMoodTile("80s Synthwave", "synthwave", Color(0xFFDB2777)),
    ExploreMoodTile("Acoustic Đà Lạt", "acoustic", Color(0xFF16A34A))
)

private val searchFilterTabs = listOf("All", "Songs", "Creators", "Style DNA")

@Composable
fun SearchScreen(
    musicRepo: MusicRepository,
    onArtistClick: (name: String, avatarUrl: String, subtitle: String) -> Unit = { _, _, _ -> },
    onNavigateStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KVSunoTheme.colors
    val windowState = LocalWindowState.current
    val bottomPadding = LocalBottomChromePadding.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    val exploreListState = rememberLazyListState()

    var isSearchActive by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var activeFilterTab by remember { mutableStateOf("All") }

    var songs by remember { mutableStateOf<List<Track>>(emptyList()) }
    var creators by remember { mutableStateOf<List<CreatorHit>>(emptyList()) }

    var browseTracks by remember { mutableStateOf(musicRepo.getCachedSongsChart("hot", true)) }
    var browseCreators by remember { mutableStateOf(musicRepo.getCachedCreatorsRanking("hot")) }
    var recentSearches by remember { mutableStateOf(listOf("@futurescall", "Folk Trap", "Bolero", "Sapa Lo-Fi")) }
    var isLoading by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    val likedIds by PlayerManager.likedTrackIds.collectAsState()

    LaunchedEffect(Unit) {
        launch {
            val res = musicRepo.getSongsChart("hot", "all", true, 40)
            if (res.isSuccess && res.getOrDefault(emptyList()).isNotEmpty()) {
                browseTracks = res.getOrDefault(emptyList())
            }
        }
        launch {
            val res = musicRepo.getCreatorsRanking("hot")
            if (res.isSuccess && res.getOrDefault(emptyList()).isNotEmpty()) {
                browseCreators = res.getOrDefault(emptyList())
            }
        }
    }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive && query.isEmpty()) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    fun performSearch(
        rawQuery: String,
        dismissKeyboard: Boolean = true,
        saveRecent: Boolean = true,
        debounceMs: Long = 0L
    ) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            searchJob?.cancel()
            isLoading = false
            return
        }
        if (dismissKeyboard) focusManager.clearFocus()
        searchJob?.cancel()
        searchJob = coroutineScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            if (dismissKeyboard || (songs.isEmpty() && creators.isEmpty())) {
                isLoading = true
            }
            try {
                val res = musicRepo.universalSearch(trimmed)
                if (res.isSuccess) {
                    val data = res.getOrNull()
                    if (data != null) {
                        songs = data.songs
                        creators = data.creators
                    }
                }
                if (saveRecent) {
                    recentSearches = (listOf(trimmed) + recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(8)
                }
            } finally {
                isLoading = false
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                isSearchActive = true
                query = spoken
                performSearch(spoken, dismissKeyboard = true, saveRecent = true)
            }
        }
    }

    fun startVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Search Suno songs, @creators, or style tags")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Voice search unavailable on this device", Toast.LENGTH_SHORT).show()
        }
    }

    fun exitActiveSearch() {
        searchJob?.cancel()
        focusManager.clearFocus()
        isLoading = false
        isSearchActive = false
        query = ""
        songs = emptyList()
        creators = emptyList()
    }

    val showingSearchMode = isSearchActive || query.isNotEmpty()
    val matchingWikiTags = remember(query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) emptyList()
        else DirectSunoClient.soundWikiCatalog.filter {
            it.name.lowercase().contains(q) ||
                it.category.lowercase().contains(q) ||
                it.promptSnippet.lowercase().contains(q)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
    ) {
        if (!showingSearchMode) {
            LazyColumn(
                state = exploreListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (windowState.useDesktopShell) Modifier else Modifier.statusBarsPadding())
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Explore",
                            style = KVSunoType.largeTitle,
                            color = colors.labelPrimary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.bgTertiary)
                                .appleClickable(RoundedCornerShape(14.dp)) { isSearchActive = true }
                                .padding(start = 14.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = YtmIcons.SearchOutline,
                                contentDescription = "Search",
                                tint = colors.labelSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Search tracks, @creators, or Style DNA",
                                style = KVSunoType.body,
                                color = colors.labelTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { startVoiceSearch() },
                                modifier = Modifier.size(44.dp).appleHoverFocus(CircleShape)
                            ) {
                                Icon(
                                    imageVector = YtmIcons.Mic24,
                                    contentDescription = "Voice search",
                                    tint = colors.labelSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Quick Jump Pills
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExploreShortcutPill(
                            label = "Top Charts",
                            icon = YtmIcons.Album24,
                            onClick = { coroutineScope.launch { exploreListState.animateScrollToItem(5) } },
                            modifier = Modifier.weight(1f)
                        )
                        ExploreShortcutPill(
                            label = "Creators",
                            icon = YtmIcons.PersonAudio24,
                            onClick = { coroutineScope.launch { exploreListState.animateScrollToItem(3) } },
                            modifier = Modifier.weight(1f)
                        )
                        ExploreShortcutPill(
                            label = "Studio",
                            icon = YtmIcons.Spark24,
                            onClick = onNavigateStudio,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Recent Searches
                if (recentSearches.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Quick Searches",
                                    style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.labelSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { recentSearches = emptyList() }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Clear",
                                        style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.accent
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(recentSearches) { itemQuery ->
                                    AppleFilterChip(
                                        label = itemQuery,
                                        isSelected = false,
                                        onClick = {
                                            isSearchActive = true
                                            query = itemQuery
                                            performSearch(itemQuery, dismissKeyboard = true, saveRecent = true)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Creators Showcase
                item {
                    Spacer(modifier = Modifier.height(22.dp))
                    AppleSectionHeader(
                        title = "Creators Showcase",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(browseCreators.take(24)) { creator ->
                            Surface(
                                onClick = {
                                    onArtistClick(
                                        creator.cleanHandle,
                                        creator.bestAvatar,
                                        "${creator.bestName} • ${creator.styleFocus}"
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = colors.bgSecondary,
                                border = BorderStroke(0.5.dp, colors.separator),
                                modifier = Modifier
                                    .width(190.dp)
                                    .appleHoverFocus(RoundedCornerShape(16.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AcousticArtwork(
                                            imageUrl = creator.bestAvatar.ifBlank { creator.topSongs.firstOrNull()?.coverUrl.orEmpty() },
                                            title = creator.bestName,
                                            seedKey = creator.cleanHandle,
                                            shape = CircleShape,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = creator.bestName,
                                                style = KVSunoType.subheadline.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.labelPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "@${creator.cleanHandle}",
                                                style = KVSunoType.caption1,
                                                color = colors.accent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = creator.styleFocus.ifBlank { "Suno AI Producer" },
                                        style = KVSunoType.caption1,
                                        color = colors.labelSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Moods & Genres Grid (Even columns: 2 Mobile/Foldable, 4 Tablet/Desktop)
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    AppleSectionHeader(
                        title = "Genres & Acoustic DNA",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )

                    val tileCols = windowState.genreTileColumns
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        exploreMoodTiles.chunked(tileCols).forEach { rowTiles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowTiles.forEach { tile ->
                                    Surface(
                                        onClick = {
                                            isSearchActive = true
                                            query = tile.query
                                            activeFilterTab = "All"
                                            performSearch(tile.query, dismissKeyboard = true, saveRecent = true)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.bgSecondary,
                                        border = BorderStroke(0.5.dp, colors.separator),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 54.dp)
                                            .appleHoverFocus(RoundedCornerShape(14.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(tile.dotColor)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = tile.label,
                                                style = KVSunoType.subheadline.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.labelPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                repeat(tileCols - rowTiles.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Trending Vietnamese AI Tracks
                if (browseTracks.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(26.dp))
                        AppleSectionHeader(
                            title = "Trending Nhạc Việt AI",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }
                    val slice = browseTracks.take(16)
                    val colCount = windowState.chartColumns
                    if (colCount == 1) {
                        itemsIndexed(slice) { index, track ->
                            TrackListItem(
                                track = track,
                                rankNumber = index + 1,
                                onTrackClick = { PlayerManager.playTrack(track, slice) },
                                isLiked = likedIds.contains(track.id),
                                onLikeClick = { PlayerManager.toggleLike(track.id) },
                                onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                modifier = Modifier.padding(horizontal = 6.dp),
                                showDivider = index < slice.lastIndex
                            )
                        }
                    } else {
                        val rows = slice.chunked(colCount)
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
                                            onTrackClick = { PlayerManager.playTrack(track, slice) },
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
        } else {
            // ACTIVE SEARCH STATE
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.bgSecondary)
                    .then(if (windowState.useDesktopShell) Modifier else Modifier.statusBarsPadding())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { exitActiveSearch() }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = YtmIcons.ArrowLeft24,
                            contentDescription = "Back",
                            tint = colors.labelPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search tracks, @creators, or tags",
                                style = KVSunoType.body,
                                color = colors.labelTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { next ->
                                query = next
                                val trimmed = next.trim()
                                if (trimmed.length >= 2) {
                                    performSearch(next, dismissKeyboard = false, saveRecent = false, debounceMs = 280L)
                                } else {
                                    searchJob?.cancel()
                                    isLoading = false
                                    if (trimmed.isEmpty()) {
                                        songs = emptyList()
                                        creators = emptyList()
                                    }
                                }
                            },
                            singleLine = true,
                            textStyle = KVSunoType.body.copy(color = colors.labelPrimary),
                            cursorBrush = SolidColor(colors.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { performSearch(query, dismissKeyboard = true, saveRecent = true) }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }

                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                searchJob?.cancel()
                                isLoading = false
                                query = ""
                                songs = emptyList()
                                creators = emptyList()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = YtmIcons.CloseX24,
                                contentDescription = "Clear search",
                                tint = colors.labelSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(onClick = { startVoiceSearch() }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = YtmIcons.Mic24,
                            contentDescription = "Voice search",
                            tint = colors.labelSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
            }

            if (query.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(searchFilterTabs) { tab ->
                        AppleFilterChip(
                            label = tab,
                            isSelected = activeFilterTab == tab,
                            onClick = { activeFilterTab = tab }
                        )
                    }
                }
            }

            when {
                query.isEmpty() -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)
                    ) {
                        items(recentSearches) { itemQuery ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .appleClickable(RoundedCornerShape(8.dp)) {
                                        query = itemQuery
                                        performSearch(itemQuery, dismissKeyboard = true, saveRecent = true)
                                    }
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = YtmIcons.SearchOutline,
                                    contentDescription = null,
                                    tint = colors.labelSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = itemQuery,
                                    style = KVSunoType.body,
                                    color = colors.labelPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { recentSearches = recentSearches - itemQuery },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = YtmIcons.CloseX24,
                                        contentDescription = "Remove",
                                        tint = colors.labelTertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp)
                    }
                }
                songs.isEmpty() && creators.isEmpty() && matchingWikiTags.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No results found for \"$query\". Try a @creator handle or genre tag.",
                            style = KVSunoType.body,
                            color = colors.labelSecondary,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPadding)
                    ) {
                        if ((activeFilterTab == "All" || activeFilterTab == "Creators") && creators.isNotEmpty()) {
                            item {
                                AppleSectionHeader(
                                    title = "Creators",
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }
                            items(creators) { creator ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .appleClickable(RoundedCornerShape(10.dp)) {
                                            onArtistClick(
                                                creator.cleanHandle,
                                                creator.bestAvatar,
                                                "${creator.bestName} • ${creator.styleFocus}"
                                            )
                                        }
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AcousticArtwork(
                                        imageUrl = creator.bestAvatar.ifBlank { creator.topSongs.firstOrNull()?.coverUrl.orEmpty() },
                                        title = creator.bestName,
                                        seedKey = creator.cleanHandle,
                                        shape = CircleShape,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = creator.bestName,
                                            style = KVSunoType.headline,
                                            color = colors.labelPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "@${creator.cleanHandle} • ${formatCompactNumber(creator.totalPlays)} plays",
                                            style = KVSunoType.footnote,
                                            color = colors.labelSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if ((activeFilterTab == "All" || activeFilterTab == "Style DNA") && matchingWikiTags.isNotEmpty()) {
                            item {
                                AppleSectionHeader(
                                    title = "Sound Wiki Style DNA",
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }
                            items(matchingWikiTags) { tag ->
                                StudioSectionCard(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                                    contentPadding = 12.dp
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${tag.name} (${tag.category})",
                                                style = KVSunoType.subheadline.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.labelPrimary
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = tag.promptSnippet,
                                                style = KVSunoType.monoCode,
                                                color = colors.labelSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Surface(
                                            onClick = {
                                                musicRepo.addStudioTag(tag.promptSnippet)
                                                Toast.makeText(context, "Added '${tag.name}' to Prompt Studio", Toast.LENGTH_SHORT).show()
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = colors.accentSoft,
                                            modifier = Modifier.heightIn(min = 36.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "+ Studio",
                                                    style = KVSunoType.caption1.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.accent
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if ((activeFilterTab == "All" || activeFilterTab == "Songs") && songs.isNotEmpty()) {
                            item {
                                AppleSectionHeader(
                                    title = "Songs (${songs.size})",
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }
                            val cols = windowState.chartColumns
                            if (cols == 1) {
                                itemsIndexed(songs) { idx, track ->
                                    TrackListItem(
                                        track = track,
                                        onTrackClick = { PlayerManager.playTrack(track, songs) },
                                        isLiked = likedIds.contains(track.id),
                                        onLikeClick = { PlayerManager.toggleLike(track.id) },
                                        onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                        showDivider = idx < songs.lastIndex
                                    )
                                }
                            } else {
                                val rows = songs.chunked(cols)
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
                                                    onTrackClick = { PlayerManager.playTrack(track, songs) },
                                                    isLiked = likedIds.contains(track.id),
                                                    onLikeClick = { PlayerManager.toggleLike(track.id) },
                                                    onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) }
                                                )
                                            }
                                        }
                                        repeat(cols - rowTracks.size) {
                                            Spacer(modifier = Modifier.weight(1f))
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
}

@Composable
private fun ExploreShortcutPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KVSunoTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = colors.bgSecondary,
        border = BorderStroke(0.5.dp, colors.separator),
        modifier = modifier
            .heightIn(min = 50.dp)
            .appleHoverFocus(shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = label,
                style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                color = colors.labelPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
