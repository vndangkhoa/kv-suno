package com.kvsuno.app.ui.screens.detail

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kvsuno.app.data.model.CreatorHit
import com.kvsuno.app.data.model.Track
import com.kvsuno.app.data.repository.MusicRepository
import com.kvsuno.app.player.AudioCacheManager
import com.kvsuno.app.player.PlayerManager
import com.kvsuno.app.ui.adaptive.LocalWindowState
import com.kvsuno.app.ui.components.AcousticArtwork
import com.kvsuno.app.ui.components.LocalBottomChromePadding
import com.kvsuno.app.ui.components.TrackListItem
import com.kvsuno.app.ui.components.YtmIcons
import com.kvsuno.app.ui.components.appleHoverFocus
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import org.json.JSONArray
import org.json.JSONObject

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    id: String,
    title: String,
    coverUrl: String,
    subtitle: String,
    type: String,
    musicRepo: MusicRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KVSunoTheme.colors
    val windowState = LocalWindowState.current
    val bottomPadding = LocalBottomChromePadding.current

    val isArtist = type.equals("artist", ignoreCase = true) || type.equals("creator", ignoreCase = true)

    val initialCachedCreator = remember(id, title, isArtist) {
        if (!isArtist) null
        else {
            val clean = id.ifBlank { title }.removePrefix("@").trim()
            musicRepo.getCachedCreatorsRanking("hot").firstOrNull {
                it.cleanHandle.equals(clean, ignoreCase = true) || it.bestName.equals(clean, ignoreCase = true)
            }
        }
    }
    val initialCachedTracks = remember(id, title, isArtist) {
        val allCached = musicRepo.getCachedSongsChart("hot", false)
        if (isArtist) {
            val clean = id.ifBlank { title }.removePrefix("@").trim()
            val byCreator = allCached.filter {
                it.handle.equals(clean, ignoreCase = true) || it.artist.equals(clean, ignoreCase = true)
            }
            if (byCreator.isNotEmpty()) byCreator
            else initialCachedCreator?.topSongs.orEmpty().ifEmpty { allCached.take(8) }
        } else {
            val q = title.ifEmpty { id }.trim()
            val matched = allCached.filter {
                it.title.contains(q, ignoreCase = true) || it.tags.contains(q, ignoreCase = true)
            }
            matched.ifEmpty { allCached.take(10) }
        }
    }

    var creatorInfo by remember(id, title) { mutableStateOf(initialCachedCreator) }
    var tracks by remember(id, title) { mutableStateOf(initialCachedTracks) }
    var isLoading by remember(id, title) { mutableStateOf(initialCachedTracks.isEmpty()) }
    var showInlineSearch by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val likedIds by PlayerManager.likedTrackIds.collectAsState()
    val downloadedIds by PlayerManager.downloadedTrackIds.collectAsState()

    BackHandler(onBack = onBack)

    LaunchedEffect(id, title, type) {
        if (tracks.isEmpty()) isLoading = true
        if (isArtist) {
            val handle = id.ifBlank { title }.removePrefix("@")
            val res = musicRepo.getCreatorProfile(handle)
            val pair = res.getOrNull()
            if (pair?.first != null) creatorInfo = pair.first
            val fetched = pair?.second.orEmpty()
            if (fetched.isNotEmpty()) tracks = fetched
        } else {
            val query = title.ifEmpty { id }
            val res = musicRepo.search(query)
            val fetched = res.getOrDefault(emptyList())
            if (fetched.isNotEmpty()) tracks = fetched
        }
        if (tracks.isNotEmpty()) {
            AudioCacheManager.preloadTracks(context, tracks, maxCount = 3)
        }
        isLoading = false
    }

    val resolvedTitle = creatorInfo?.bestName?.ifBlank { title } ?: title
    val resolvedCover = coverUrl.ifBlank { creatorInfo?.bestAvatar.orEmpty() }
        .ifBlank { tracks.firstOrNull()?.coverUrl.orEmpty() }
    val resolvedTags = creatorInfo?.styleFocus?.ifBlank { tracks.firstOrNull()?.tags.orEmpty() }
        ?: tracks.firstOrNull()?.tags.orEmpty()

    val filteredTracks = remember(tracks, filterQuery) {
        if (filterQuery.isBlank()) tracks
        else {
            val q = filterQuery.trim()
            tracks.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.tags.contains(q, ignoreCase = true)
            }
        }
    }

    val typeLabel = when {
        isArtist -> "Suno Creator"
        type.equals("album", ignoreCase = true) -> "Style Collection"
        else -> "Playlist"
    }
    val headerSubtitle = remember(typeLabel, id, subtitle, tracks.size) {
        if (isArtist) {
            "@${id.removePrefix("@")} • ${tracks.size} tracks"
        } else {
            "$typeLabel • ${tracks.size} tracks"
        }
    }
    val allDownloaded = tracks.isNotEmpty() && tracks.all { downloadedIds.contains(it.id) }

    fun shareEntity() {
        val cleanHandle = id.removePrefix("@")
        val shareUrl = if (isArtist) "https://suno.com/@$cleanHandle" else "https://suno.com/song/$cleanHandle"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, "Listen to $resolvedTitle on KV Suno:\n$shareUrl")
            setType("text/plain")
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share $typeLabel"))
    }

    fun saveToLibraryPlaylist() {
        try {
            val prefs = context.getSharedPreferences("kv_suno_playlists", Context.MODE_PRIVATE)
            val existing = prefs.getString("saved_playlists_json", null)
            val arr = if (existing != null) JSONArray(existing) else JSONArray()
            val tArr = JSONArray()
            tracks.forEach { tr ->
                tArr.put(
                    JSONObject().apply {
                        put("id", tr.id)
                        put("title", tr.title)
                        put("artist", tr.artist)
                        put("handle", tr.handle)
                        put("album", tr.album)
                        put("duration", tr.duration)
                        put("cover_url", tr.coverUrl)
                        put("url", tr.url)
                        put("tags", tr.tags)
                    }
                )
            }
            val newObj = JSONObject().apply {
                put("id", id.ifBlank { resolvedTitle })
                put("name", resolvedTitle)
                put("cover_url", resolvedCover)
                put("tracks", tArr)
            }
            val nextArr = JSONArray().apply {
                put(newObj)
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    if (item.optString("name") != resolvedTitle) put(item)
                }
            }
            prefs.edit().putString("saved_playlists_json", nextArr.toString()).apply()
            Toast.makeText(context, "Saved '$resolvedTitle' to Library", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, "Could not save playlist", Toast.LENGTH_SHORT).show()
        }
    }

    val topNavBar: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
            ) {
                Icon(YtmIcons.ArrowLeft24, contentDescription = "Back", tint = colors.labelPrimary, modifier = Modifier.size(22.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        showInlineSearch = !showInlineSearch
                        if (!showInlineSearch) filterQuery = ""
                    },
                    modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
                ) {
                    Icon(YtmIcons.SearchOutline, contentDescription = "Filter tracks", tint = colors.labelPrimary, modifier = Modifier.size(21.dp))
                }
                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
                    ) {
                        Icon(YtmIcons.OverflowVertical24, contentDescription = "More options", tint = colors.labelPrimary, modifier = Modifier.size(21.dp))
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        modifier = Modifier.background(colors.bgElevated)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Play All", style = KVSunoType.subheadline, color = colors.labelPrimary) },
                            onClick = {
                                showOverflowMenu = false
                                tracks.firstOrNull()?.let { PlayerManager.playTrack(it, tracks) }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Shuffle Play", style = KVSunoType.subheadline, color = colors.labelPrimary) },
                            onClick = {
                                showOverflowMenu = false
                                val shuffled = tracks.shuffled()
                                shuffled.firstOrNull()?.let { PlayerManager.playTrack(it, shuffled) }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Save to Library", style = KVSunoType.subheadline, color = colors.labelPrimary) },
                            onClick = {
                                showOverflowMenu = false
                                saveToLibraryPlaylist()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share", style = KVSunoType.subheadline, color = colors.labelPrimary) },
                            onClick = {
                                showOverflowMenu = false
                                shareEntity()
                            }
                        )
                    }
                }
            }
        }
    }

    val inlineSearchRow: @Composable () -> Unit = {
        if (showInlineSearch) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.bgTertiary)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(YtmIcons.SearchOutline, contentDescription = null, tint = colors.labelSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (filterQuery.isEmpty()) {
                        Text("Search in $resolvedTitle", style = KVSunoType.subheadline, color = colors.labelTertiary)
                    }
                    BasicTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        singleLine = true,
                        textStyle = KVSunoType.subheadline.copy(color = colors.labelPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (filterQuery.isNotEmpty()) {
                    IconButton(onClick = { filterQuery = "" }, modifier = Modifier.size(36.dp)) {
                        Icon(YtmIcons.CloseX24, contentDescription = "Clear", tint = colors.labelSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    val heroHeaderContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            AcousticArtwork(
                imageUrl = resolvedCover,
                title = resolvedTitle,
                seedKey = id,
                shape = if (isArtist) CircleShape else RoundedCornerShape(16.dp),
                modifier = Modifier.size(176.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = resolvedTitle,
                style = KVSunoType.title1,
                color = colors.labelPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = headerSubtitle,
                style = KVSunoType.subheadline.copy(fontWeight = FontWeight.Medium),
                color = colors.accent,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            if (resolvedTags.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = {
                        musicRepo.loadFullStyle(resolvedTags)
                        Toast.makeText(context, "Loaded Style DNA into Prompt Studio", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.accentSoft,
                    border = BorderStroke(0.5.dp, colors.accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .heightIn(min = 36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        Text(
                            text = "+ Load Style DNA: ${resolvedTags.take(44)}",
                            style = KVSunoType.caption1,
                            color = colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))

            // Primary Play Pill + Secondary Action Icons (wraps cleanly in narrow split panes)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { tracks.firstOrNull()?.let { first -> PlayerManager.playTrack(first, tracks) } },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 46.dp)
                ) {
                    Icon(YtmIcons.Play24, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play", style = KVSunoType.headline)
                }

                DetailCircleButton(
                    icon = YtmIcons.Shuffle24,
                    contentDescription = "Shuffle",
                    onClick = {
                        val shuffled = tracks.shuffled()
                        shuffled.firstOrNull()?.let { first -> PlayerManager.playTrack(first, shuffled) }
                    }
                )
                DetailCircleButton(
                    icon = if (allDownloaded) YtmIcons.Downloaded24 else YtmIcons.Download24,
                    contentDescription = "Download all",
                    onClick = { if (tracks.isNotEmpty()) PlayerManager.downloadTracks(context, tracks) }
                )
                DetailCircleButton(
                    icon = YtmIcons.PlaylistAdd24,
                    contentDescription = "Save playlist",
                    onClick = { saveToLibraryPlaylist() }
                )
                DetailCircleButton(
                    icon = YtmIcons.Share24,
                    contentDescription = "Share",
                    onClick = { shareEntity() }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
    ) {
        if (isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (windowState.useDesktopShell) Modifier else Modifier.statusBarsPadding())
            ) {
                topNavBar()
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp)
                }
            }
        } else if (windowState.useSplitPane) {
            // Wide Tablet / Desktop / Foldable Book: 2-Pane Split (Left Hero, Right Tracklist)
            Row(modifier = Modifier.fillMaxSize()) {
                val leftPaneModifier = if (windowState.isBook && windowState.hingeStartDp > 220f) {
                    Modifier
                        .width((windowState.hingeStartDp - 84f).coerceAtLeast(240f).dp)
                        .fillMaxHeight()
                        .background(colors.bgSecondary)
                } else {
                    Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .background(colors.bgSecondary)
                }
                Box(modifier = leftPaneModifier) {
                    if (resolvedCover.isNotBlank()) {
                        AsyncImage(
                            model = resolvedCover,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (colors.isDark) 0.24f else 0.14f)
                                .blur(44.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, colors.bgSecondary.copy(alpha = 0.85f), colors.bgSecondary)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (windowState.useDesktopShell) Modifier else Modifier.statusBarsPadding())
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = bottomPadding)
                    ) {
                        topNavBar()
                        inlineSearchRow()
                        heroHeaderContent()
                    }
                }

                if (windowState.isBook && windowState.hingeWidthDp > 0f) {
                    Spacer(modifier = Modifier.width(windowState.hingeWidthDp.dp))
                } else {
                    VerticalDivider(thickness = 0.5.dp, color = colors.separator)
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(if (windowState.useDesktopShell) Modifier else Modifier.statusBarsPadding()),
                    contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)
                ) {
                    if (filteredTracks.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text(text = "No tracks found", style = KVSunoType.body, color = colors.labelSecondary)
                            }
                        }
                    } else {
                        itemsIndexed(filteredTracks) { index, track ->
                            TrackListItem(
                                track = track,
                                rankNumber = index + 1,
                                onTrackClick = { PlayerManager.playTrack(track, filteredTracks) },
                                isLiked = likedIds.contains(track.id),
                                onLikeClick = { PlayerManager.toggleLike(track.id) },
                                onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                modifier = Modifier.padding(horizontal = 8.dp),
                                showDivider = index < filteredTracks.lastIndex
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (resolvedCover.isNotBlank()) {
                            AsyncImage(
                                model = resolvedCover,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .alpha(if (colors.isDark) 0.28f else 0.16f)
                                    .blur(40.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            colors.bgPrimary.copy(alpha = 0.72f),
                                            colors.bgPrimary
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                        ) {
                            topNavBar()
                            inlineSearchRow()
                            heroHeaderContent()
                        }
                    }
                }

                if (filteredTracks.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (filterQuery.isNotBlank()) "No matching tracks" else "No tracks found",
                                style = KVSunoType.body,
                                color = colors.labelSecondary
                            )
                        }
                    }
                } else {
                    itemsIndexed(filteredTracks) { index, track ->
                        TrackListItem(
                            track = track,
                            rankNumber = index + 1,
                            onTrackClick = { PlayerManager.playTrack(track, filteredTracks) },
                            isLiked = likedIds.contains(track.id),
                            onLikeClick = { PlayerManager.toggleLike(track.id) },
                            onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                            modifier = Modifier.padding(horizontal = 6.dp),
                            showDivider = index < filteredTracks.lastIndex
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailCircleButton(
    icon: ImageVector,
    contentDescription: String,
    buttonSize: Dp = 44.dp,
    onClick: () -> Unit
) {
    val colors = KVSunoTheme.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.bgTertiary,
        border = BorderStroke(0.5.dp, colors.separator),
        modifier = Modifier
            .size(buttonSize)
            .appleHoverFocus(CircleShape)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.labelPrimary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
