package com.kvsuno.app.ui.screens.library

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kvsuno.app.data.model.Track
import com.kvsuno.app.data.repository.AuthRepository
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
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private val libraryFilterChips = listOf(
    "All",
    "Playlists",
    "Songs",
    "Saved Prompts",
    "Creators",
    "Downloads"
)

private enum class LibrarySortMode(val label: String) {
    RECENT_ACTIVITY("Recent activity"),
    TITLE_AZ("A–Z"),
    ARTIST_AZ("Creator")
}

private enum class LibraryMasterSection(val title: String, val subtitle: String) {
    LIKED("Liked Songs", "Auto playlist"),
    SAVED_PROMPTS("Saved Prompts", "Reusable Style DNA"),
    DOWNLOADS("Offline Downloads", "Music/KV Suno"),
    SONGS("All Songs", "History & liked tracks"),
    CREATORS("Creators", "Producers in your library"),
    PLAYLISTS("Custom Playlists", "Your curated sets")
}

private data class LocalUserPlaylist(
    val id: String,
    val name: String,
    val coverUrl: String,
    val tracks: List<Track>
)

private const val PLAYLIST_PREFS_NAME = "kv_suno_playlists"
private const val PLAYLIST_PREFS_KEY = "saved_playlists_json"

private fun loadLocalPlaylists(context: Context): List<LocalUserPlaylist> {
    return try {
        val raw = context.getSharedPreferences(PLAYLIST_PREFS_NAME, Context.MODE_PRIVATE)
            .getString(PLAYLIST_PREFS_KEY, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val tracksArr = obj.optJSONArray("tracks") ?: JSONArray()
                val tracks = buildList {
                    for (j in 0 until tracksArr.length()) {
                        val t = tracksArr.getJSONObject(j)
                        add(
                            Track(
                                id = t.optString("id"),
                                title = t.optString("title"),
                                artist = t.optString("artist"),
                                handle = t.optString("handle"),
                                album = t.optString("album"),
                                duration = t.optInt("duration", 0),
                                coverUrl = t.optString("cover_url"),
                                url = t.optString("url"),
                                tags = t.optString("tags")
                            )
                        )
                    }
                }
                add(
                    LocalUserPlaylist(
                        id = obj.optString("id"),
                        name = obj.optString("name"),
                        coverUrl = obj.optString("cover_url"),
                        tracks = tracks
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveLocalPlaylists(context: Context, playlists: List<LocalUserPlaylist>) {
    val arr = JSONArray()
    playlists.forEach { pl ->
        val obj = JSONObject().apply {
            put("id", pl.id)
            put("name", pl.name)
            put("cover_url", pl.coverUrl)
            val tArr = JSONArray()
            pl.tracks.forEach { tr ->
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
            put("tracks", tArr)
        }
        arr.put(obj)
    }
    context.getSharedPreferences(PLAYLIST_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(PLAYLIST_PREFS_KEY, arr.toString())
        .apply()
}

@Composable
fun LibraryScreen(
    authRepo: AuthRepository,
    musicRepo: MusicRepository,
    modifier: Modifier = Modifier,
    onNavigateSearch: () -> Unit = {},
    onNavigateStudio: () -> Unit = {},
    onNavigateSettings: () -> Unit = {},
    onArtistClick: (name: String, avatarUrl: String, subtitle: String) -> Unit = { _, _, _ -> },
    onPlaylistClick: (id: String, title: String, coverUrl: String, subtitle: String) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    val colors = KVSunoTheme.colors
    val windowState = LocalWindowState.current
    val bottomPadding = LocalBottomChromePadding.current

    val likedIds by PlayerManager.likedTrackIds.collectAsState()
    val historyTracks by PlayerManager.recentlyPlayedHistory.collectAsState()
    val persistedDownloads by PlayerManager.downloadedTracks.collectAsState()
    val downloadProgress by PlayerManager.downloadProgress.collectAsState()
    val totalDownloadBytes by PlayerManager.totalDownloadBytes.collectAsState()
    val currentTrack by PlayerManager.currentTrack.collectAsState()
    val queueTracks by PlayerManager.queue.collectAsState()
    val savedPrompts by musicRepo.savedPrompts.collectAsState()

    var activeFilter by remember { mutableStateOf("All") }
    var sortMode by remember { mutableStateOf(LibrarySortMode.RECENT_ACTIVITY) }
    var selectedMaster by remember { mutableStateOf(LibraryMasterSection.LIKED) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showInlineFilter by remember { mutableStateOf(false) }
    var inlineFilterQuery by remember { mutableStateOf("") }
    var showLikedCollectionOnly by remember { mutableStateOf(false) }

    var userPlaylists by remember { mutableStateOf(loadLocalPlaylists(context)) }

    DisposableEffect(context) {
        val prefs = context.getSharedPreferences(PLAYLIST_PREFS_NAME, Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == PLAYLIST_PREFS_KEY) {
                userPlaylists = loadLocalPlaylists(context)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        userPlaylists = loadLocalPlaylists(context)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val cachedChartTracks = remember { musicRepo.getCachedSongsChart("hot", false) }
    val allKnownTracks = remember(historyTracks, queueTracks, persistedDownloads, currentTrack, cachedChartTracks) {
        (persistedDownloads + historyTracks + queueTracks + listOfNotNull(currentTrack) + cachedChartTracks)
            .distinctBy { it.id }
    }

    val likedTracks = remember(allKnownTracks, likedIds) {
        allKnownTracks.filter { likedIds.contains(it.id) }
    }

    fun applySortAndQuery(tracks: List<Track>): List<Track> {
        val filtered = if (inlineFilterQuery.isBlank()) {
            tracks
        } else {
            val q = inlineFilterQuery.trim()
            tracks.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.artist.contains(q, ignoreCase = true) ||
                    it.handle.contains(q, ignoreCase = true) ||
                    it.tags.contains(q, ignoreCase = true)
            }
        }
        return when (sortMode) {
            LibrarySortMode.RECENT_ACTIVITY -> filtered
            LibrarySortMode.TITLE_AZ -> filtered.sortedBy { it.title.lowercase() }
            LibrarySortMode.ARTIST_AZ -> filtered.sortedBy { it.displayArtistHandle.lowercase() }
        }
    }

    val displayedSongs = remember(likedTracks, historyTracks, sortMode, inlineFilterQuery) {
        applySortAndQuery((likedTracks + historyTracks).distinctBy { it.id })
    }
    val displayedDownloads = remember(persistedDownloads, sortMode, inlineFilterQuery) {
        applySortAndQuery(persistedDownloads)
    }
    val creatorGroups = remember(allKnownTracks, inlineFilterQuery) {
        applySortAndQuery(allKnownTracks)
            .filter { it.handle.isNotBlank() || it.artist.isNotBlank() }
            .groupBy { it.handle.ifBlank { it.artist } }
            .entries
            .map { (creatorKey, items) -> creatorKey to items }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .then(if (windowState.useDesktopShell) Modifier else Modifier.statusBarsPadding())
    ) {
        // 1. Clean Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Library",
                style = KVSunoType.largeTitle,
                color = colors.labelPrimary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = {
                        if (allKnownTracks.isNotEmpty()) {
                            showInlineFilter = !showInlineFilter
                            if (!showInlineFilter) inlineFilterQuery = ""
                        } else {
                            onNavigateSearch()
                        }
                    },
                    modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
                ) {
                    Icon(
                        imageVector = YtmIcons.SearchOutline,
                        contentDescription = "Filter library",
                        tint = if (showInlineFilter) colors.accent else colors.labelPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                IconButton(
                    onClick = { showCreatePlaylistDialog = true },
                    modifier = Modifier.size(48.dp).appleHoverFocus(CircleShape)
                ) {
                    Icon(
                        imageVector = YtmIcons.Add24,
                        contentDescription = "New playlist",
                        tint = colors.labelPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (showInlineFilter) {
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
                Icon(
                    imageVector = YtmIcons.SearchOutline,
                    contentDescription = null,
                    tint = colors.labelSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (inlineFilterQuery.isEmpty()) {
                        Text("Filter your library...", style = KVSunoType.subheadline, color = colors.labelTertiary)
                    }
                    BasicTextField(
                        value = inlineFilterQuery,
                        onValueChange = { inlineFilterQuery = it },
                        singleLine = true,
                        textStyle = KVSunoType.subheadline.copy(color = colors.labelPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (inlineFilterQuery.isNotEmpty()) {
                    IconButton(onClick = { inlineFilterQuery = "" }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = YtmIcons.CloseX24,
                            contentDescription = "Clear filter",
                            tint = colors.labelSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (windowState.useSplitPane) {
            // Adaptive Master-Detail Split View for Tablet, Desktop & Foldable Book
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val masterWidth = if (windowState.isBook && windowState.hingeStartDp > 220f) {
                    (windowState.hingeStartDp - 84f).coerceIn(220f, 340f).dp
                } else {
                    290.dp
                }

                LazyColumn(
                    modifier = Modifier
                        .width(masterWidth)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 8.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(LibraryMasterSection.entries) { section ->
                        val isSelected = selectedMaster == section
                        val countText = when (section) {
                            LibraryMasterSection.LIKED -> "${likedTracks.size}"
                            LibraryMasterSection.SAVED_PROMPTS -> "${savedPrompts.size}"
                            LibraryMasterSection.DOWNLOADS -> "${displayedDownloads.size}"
                            LibraryMasterSection.SONGS -> "${displayedSongs.size}"
                            LibraryMasterSection.CREATORS -> "${creatorGroups.size}"
                            LibraryMasterSection.PLAYLISTS -> "${userPlaylists.size}"
                        }
                        val shape = RoundedCornerShape(12.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(shape)
                                .background(if (isSelected) colors.accentSoft else Color.Transparent)
                                .appleClickable(shape) { selectedMaster = section }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = section.title,
                                    style = KVSunoType.headline,
                                    color = if (isSelected) colors.accent else colors.labelPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = section.subtitle,
                                    style = KVSunoType.caption1,
                                    color = colors.labelSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) colors.accent else colors.bgTertiary
                            ) {
                                Text(
                                    text = countText,
                                    style = KVSunoType.caption2,
                                    color = if (isSelected) colors.onAccent else colors.labelSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                if (windowState.isBook && windowState.hingeWidthDp > 0f) {
                    Spacer(modifier = Modifier.width(windowState.hingeWidthDp.dp))
                } else {
                    VerticalDivider(thickness = 0.5.dp, color = colors.separator)
                }

                // Right Detail Pane
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(start = 16.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppleSectionHeader(
                                title = selectedMaster.title,
                                eyebrow = selectedMaster.subtitle,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    val values = LibrarySortMode.entries
                                    sortMode = values[(sortMode.ordinal + 1) % values.size]
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = colors.bgTertiary,
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(YtmIcons.Sort24, contentDescription = null, tint = colors.labelPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(sortMode.label, style = KVSunoType.caption1, color = colors.labelPrimary)
                                }
                            }
                        }
                    }

                    when (selectedMaster) {
                        LibraryMasterSection.LIKED -> {
                            if (likedTracks.isEmpty()) {
                                item { EmptyLibraryNotice("Tracks you like will appear here.") }
                            } else {
                                itemsIndexed(likedTracks) { idx, track ->
                                    TrackListItem(
                                        track = track,
                                        onTrackClick = { PlayerManager.playTrack(track, likedTracks) },
                                        isLiked = true,
                                        onLikeClick = { PlayerManager.toggleLike(track.id) },
                                        onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                        showDivider = idx < likedTracks.lastIndex
                                    )
                                }
                            }
                        }

                        LibraryMasterSection.SAVED_PROMPTS -> {
                            if (savedPrompts.isEmpty()) {
                                item { EmptyLibraryNotice("Save Style DNA presets from Prompt Studio to build your reusable bank.") }
                            } else {
                                items(savedPrompts) { prompt ->
                                    SavedPromptCard(
                                        prompt = prompt,
                                        onOpenInStudio = {
                                            musicRepo.loadFullStyle(prompt)
                                            onNavigateStudio()
                                        },
                                        onCopy = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Suno Prompt", prompt))
                                            Toast.makeText(context, "Copied prompt", Toast.LENGTH_SHORT).show()
                                        },
                                        onDelete = { musicRepo.removeSavedPrompt(prompt) }
                                    )
                                }
                            }
                        }

                        LibraryMasterSection.DOWNLOADS -> {
                            if (displayedDownloads.isEmpty()) {
                                item { EmptyLibraryNotice("No offline Suno tracks saved yet. Tap Download on any song.") }
                            } else {
                                val sizeMb = totalDownloadBytes / (1024f * 1024f)
                                item {
                                    Text(
                                        text = String.format(Locale.getDefault(), "Saved offline in Music/KV Suno • %.1f MB", sizeMb),
                                        style = KVSunoType.footnote,
                                        color = colors.labelSecondary
                                    )
                                }
                                itemsIndexed(displayedDownloads) { idx, track ->
                                    TrackListItem(
                                        track = track,
                                        onTrackClick = { PlayerManager.playTrack(track, displayedDownloads) },
                                        isLiked = likedIds.contains(track.id),
                                        onLikeClick = { PlayerManager.toggleLike(track.id) },
                                        onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                        showDivider = idx < displayedDownloads.lastIndex
                                    )
                                }
                            }
                        }

                        LibraryMasterSection.SONGS -> {
                            if (displayedSongs.isEmpty()) {
                                item { EmptyLibraryNotice("Played and liked Suno tracks will appear here.") }
                            } else {
                                itemsIndexed(displayedSongs) { idx, track ->
                                    TrackListItem(
                                        track = track,
                                        onTrackClick = { PlayerManager.playTrack(track, displayedSongs) },
                                        isLiked = likedIds.contains(track.id),
                                        onLikeClick = { PlayerManager.toggleLike(track.id) },
                                        onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                        showDivider = idx < displayedSongs.lastIndex
                                    )
                                }
                            }
                        }

                        LibraryMasterSection.CREATORS -> {
                            if (creatorGroups.isEmpty()) {
                                item { EmptyLibraryNotice("Creators you listen to will appear here.") }
                            } else {
                                items(creatorGroups) { (creatorKey, items) ->
                                    val lead = items.first()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .appleClickable(RoundedCornerShape(12.dp)) {
                                                onArtistClick(
                                                    lead.handle.ifBlank { creatorKey },
                                                    lead.coverUrl,
                                                    "${lead.artist} • ${items.size} tracks"
                                                )
                                            }
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AcousticArtwork(
                                            imageUrl = lead.coverUrl,
                                            title = lead.artist.ifBlank { creatorKey },
                                            seedKey = creatorKey,
                                            shape = CircleShape,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(lead.artist.ifBlank { creatorKey }, style = KVSunoType.headline, color = colors.labelPrimary)
                                            Text("@${lead.handle.ifBlank { creatorKey }} • ${items.size} tracks", style = KVSunoType.subheadline, color = colors.labelSecondary)
                                        }
                                    }
                                }
                            }
                        }

                        LibraryMasterSection.PLAYLISTS -> {
                            if (userPlaylists.isEmpty()) {
                                item { EmptyLibraryNotice("Tap + above to create a custom Suno playlist.") }
                            } else {
                                items(userPlaylists) { playlist ->
                                    PlaylistRowItem(
                                        name = playlist.name,
                                        coverUrl = playlist.coverUrl,
                                        trackCount = playlist.tracks.size,
                                        onClick = {
                                            if (playlist.tracks.isNotEmpty()) {
                                                PlayerManager.playTrack(playlist.tracks.first(), playlist.tracks)
                                            } else {
                                                onPlaylistClick(playlist.id, playlist.name, playlist.coverUrl, "Playlist")
                                            }
                                        },
                                        onDelete = {
                                            val updated = userPlaylists.filterNot { it.id == playlist.id }
                                            userPlaylists = updated
                                            saveLocalPlaylists(context, updated)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Compact Phone & Unfolded Foldable Portrait Single-Column Library
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(libraryFilterChips) { chip ->
                    AppleFilterChip(
                        label = chip,
                        isSelected = activeFilter == chip,
                        onClick = {
                            activeFilter = if (activeFilter == chip) "All" else chip
                            showLikedCollectionOnly = false
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val values = LibrarySortMode.entries
                        sortMode = values[(sortMode.ordinal + 1) % values.size]
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = YtmIcons.Sort24, contentDescription = "Sort", tint = colors.labelPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = sortMode.label, style = KVSunoType.subheadline.copy(fontWeight = FontWeight.Medium), color = colors.labelPrimary)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(imageVector = YtmIcons.ChevronDown18, contentDescription = null, tint = colors.labelSecondary, modifier = Modifier.size(16.dp))
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                if (showLikedCollectionOnly) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Liked Songs (${likedTracks.size})", style = KVSunoType.title2, color = colors.labelPrimary)
                            TextButton(onClick = { showLikedCollectionOnly = false }) {
                                Text("All library", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold), color = colors.accent)
                            }
                        }
                    }
                    if (likedTracks.isEmpty()) {
                        item { EmptyLibraryNotice("Tracks you like will appear here.") }
                    } else {
                        itemsIndexed(likedTracks) { idx, track ->
                            TrackListItem(
                                track = track,
                                onTrackClick = { PlayerManager.playTrack(track, likedTracks) },
                                isLiked = true,
                                onLikeClick = { PlayerManager.toggleLike(track.id) },
                                onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                modifier = Modifier.padding(horizontal = 6.dp),
                                showDivider = idx < likedTracks.lastIndex
                            )
                        }
                    }
                } else {
                    if (activeFilter == "All" || activeFilter == "Playlists") {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .appleClickable(RoundedCornerShape(12.dp)) { showLikedCollectionOnly = true }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.linearGradient(colors = listOf(colors.accent, Color(0xFF0E4D2F)))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = YtmIcons.ThumbUpFilled,
                                        contentDescription = "Liked Songs",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Liked Songs", style = KVSunoType.headline, color = colors.labelPrimary)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (likedTracks.isEmpty()) "Auto playlist" else "Auto playlist • ${likedTracks.size} songs",
                                        style = KVSunoType.subheadline,
                                        color = colors.labelSecondary
                                    )
                                }
                                if (likedTracks.isNotEmpty()) {
                                    IconButton(
                                        onClick = { PlayerManager.playTrack(likedTracks.first(), likedTracks) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(YtmIcons.PlayCircle24, contentDescription = "Play Liked", tint = colors.accent, modifier = Modifier.size(26.dp))
                                    }
                                }
                            }
                        }

                        items(userPlaylists) { playlist ->
                            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                                PlaylistRowItem(
                                    name = playlist.name,
                                    coverUrl = playlist.coverUrl,
                                    trackCount = playlist.tracks.size,
                                    onClick = {
                                        if (playlist.tracks.isNotEmpty()) {
                                            PlayerManager.playTrack(playlist.tracks.first(), playlist.tracks)
                                        } else {
                                            onPlaylistClick(playlist.id, playlist.name, playlist.coverUrl, "Playlist")
                                        }
                                    },
                                    onDelete = {
                                        val updated = userPlaylists.filterNot { it.id == playlist.id }
                                        userPlaylists = updated
                                        saveLocalPlaylists(context, updated)
                                    }
                                )
                            }
                        }
                    }

                    if (activeFilter == "All" || activeFilter == "Saved Prompts") {
                        if (activeFilter == "Saved Prompts" || savedPrompts.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(12.dp))
                                AppleSectionHeader(
                                    title = "Saved Studio Prompts (${savedPrompts.size})",
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                                )
                            }
                            if (savedPrompts.isEmpty()) {
                                item { EmptyLibraryNotice("Save Style DNA prompts from Prompt Studio to build your preset bank.") }
                            } else {
                                items(savedPrompts) { prompt ->
                                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                                        SavedPromptCard(
                                            prompt = prompt,
                                            onOpenInStudio = {
                                                musicRepo.loadFullStyle(prompt)
                                                onNavigateStudio()
                                            },
                                            onCopy = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("Suno Prompt", prompt))
                                                Toast.makeText(context, "Copied prompt", Toast.LENGTH_SHORT).show()
                                            },
                                            onDelete = { musicRepo.removeSavedPrompt(prompt) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeFilter == "All" || activeFilter == "Downloads") {
                        if (activeFilter == "Downloads" || displayedDownloads.isNotEmpty() || downloadProgress.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(14.dp))
                                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                                    Text(
                                        text = if (downloadProgress.isNotEmpty()) {
                                            "Downloads (${displayedDownloads.size}) • Downloading ${downloadProgress.size}..."
                                        } else {
                                            "Downloads (${displayedDownloads.size})"
                                        },
                                        style = KVSunoType.title3,
                                        color = colors.labelPrimary
                                    )
                                    if (displayedDownloads.isNotEmpty()) {
                                        val sizeMb = totalDownloadBytes / (1024f * 1024f)
                                        Text(
                                            text = String.format(Locale.getDefault(), "Saved offline in Music/KV Suno • %.1f MB", sizeMb),
                                            style = KVSunoType.footnote,
                                            color = colors.labelSecondary
                                        )
                                    }
                                }
                            }
                            if (displayedDownloads.isEmpty()) {
                                item { EmptyLibraryNotice("No offline Suno tracks saved yet.") }
                            } else {
                                itemsIndexed(displayedDownloads) { idx, track ->
                                    TrackListItem(
                                        track = track,
                                        onTrackClick = { PlayerManager.playTrack(track, displayedDownloads) },
                                        isLiked = likedIds.contains(track.id),
                                        onLikeClick = { PlayerManager.toggleLike(track.id) },
                                        onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                        showDivider = idx < displayedDownloads.lastIndex
                                    )
                                }
                            }
                        }
                    }

                    if (activeFilter == "Songs") {
                        if (displayedSongs.isEmpty()) {
                            item { EmptyLibraryNotice("Your played and liked Suno tracks will appear here.") }
                        } else {
                            itemsIndexed(displayedSongs) { idx, track ->
                                TrackListItem(
                                    track = track,
                                    onTrackClick = { PlayerManager.playTrack(track, displayedSongs) },
                                    isLiked = likedIds.contains(track.id),
                                    onLikeClick = { PlayerManager.toggleLike(track.id) },
                                    onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    showDivider = idx < displayedSongs.lastIndex
                                )
                            }
                        }
                    }

                    if (activeFilter == "Creators") {
                        if (creatorGroups.isEmpty()) {
                            item { EmptyLibraryNotice("Creators you listen to will appear here.") }
                        } else {
                            items(creatorGroups) { (creatorKey, items) ->
                                val lead = items.first()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .appleClickable(RoundedCornerShape(12.dp)) {
                                            onArtistClick(
                                                lead.handle.ifBlank { creatorKey },
                                                lead.coverUrl,
                                                "${lead.artist} • ${items.size} tracks"
                                            )
                                        }
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AcousticArtwork(
                                        imageUrl = lead.coverUrl,
                                        title = lead.artist.ifBlank { creatorKey },
                                        seedKey = creatorKey,
                                        shape = CircleShape,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lead.artist.ifBlank { creatorKey }, style = KVSunoType.headline, color = colors.labelPrimary)
                                        Text("@${lead.handle.ifBlank { creatorKey }} • ${items.size} tracks", style = KVSunoType.subheadline, color = colors.labelSecondary)
                                    }
                                }
                            }
                        }
                    }

                    if (activeFilter == "All" && historyTracks.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            AppleSectionHeader(
                                title = "Recently Played",
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            )
                        }
                        val recentSlice = historyTracks.take(15)
                        itemsIndexed(recentSlice) { idx, track ->
                            TrackListItem(
                                track = track,
                                onTrackClick = { PlayerManager.playTrack(track, historyTracks) },
                                isLiked = likedIds.contains(track.id),
                                onLikeClick = { PlayerManager.toggleLike(track.id) },
                                onAddStyleToStudio = { tags -> musicRepo.loadFullStyle(tags) },
                                modifier = Modifier.padding(horizontal = 6.dp),
                                showDivider = idx < recentSlice.lastIndex
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = colors.bgElevated,
            titleContentColor = colors.labelPrimary,
            title = { Text("New Playlist", style = KVSunoType.title3) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("Playlist title", color = colors.labelTertiary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.separator,
                        focusedTextColor = colors.labelPrimary,
                        unfocusedTextColor = colors.labelPrimary,
                        cursorColor = colors.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newPlaylistName.trim()
                        if (trimmed.isNotEmpty()) {
                            val updated = listOf(
                                LocalUserPlaylist(
                                    id = UUID.randomUUID().toString(),
                                    name = trimmed,
                                    coverUrl = "",
                                    tracks = emptyList()
                                )
                            ) + userPlaylists
                            userPlaylists = updated
                            saveLocalPlaylists(context, updated)
                            newPlaylistName = ""
                            showCreatePlaylistDialog = false
                        }
                    }
                ) {
                    Text("Create", style = KVSunoType.headline, color = colors.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel", style = KVSunoType.subheadline, color = colors.labelSecondary)
                }
            }
        )
    }
}

@Composable
private fun PlaylistRowItem(
    name: String,
    coverUrl: String,
    trackCount: Int,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = KVSunoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleClickable(RoundedCornerShape(12.dp)) { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AcousticArtwork(
            imageUrl = coverUrl,
            title = name,
            seedKey = name,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(50.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = KVSunoType.headline, color = colors.labelPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Playlist • $trackCount songs", style = KVSunoType.subheadline, color = colors.labelSecondary)
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
            Icon(YtmIcons.CloseX24, contentDescription = "Remove playlist", tint = colors.labelSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SavedPromptCard(
    prompt: String,
    onOpenInStudio: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = KVSunoTheme.colors
    StudioSectionCard(contentPadding = 14.dp) {
        Text(
            text = prompt,
            style = KVSunoType.monoCode,
            color = colors.labelPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onOpenInStudio,
                shape = RoundedCornerShape(14.dp),
                color = colors.accentSoft,
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(
                        text = "Open in Studio",
                        style = KVSunoType.caption1.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent
                    )
                }
            }
            Surface(
                onClick = onCopy,
                shape = RoundedCornerShape(14.dp),
                color = colors.bgTertiary,
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(
                        text = "Copy",
                        style = KVSunoType.caption1.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.labelPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            TextButton(onClick = onDelete) {
                Text("Delete", style = KVSunoType.caption1, color = colors.labelSecondary)
            }
        }
    }
}

@Composable
private fun EmptyLibraryNotice(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 22.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text = text, style = KVSunoType.body, color = KVSunoTheme.colors.labelSecondary)
    }
}
