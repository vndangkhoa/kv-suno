package com.kvsuno.app.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kvsuno.app.data.api.RetrofitClient
import com.kvsuno.app.data.repository.AuthRepository
import com.kvsuno.app.data.repository.MusicRepository
import com.kvsuno.app.data.update.AppUpdateInfo
import com.kvsuno.app.data.update.UpdateChecker
import com.kvsuno.app.player.AudioCacheManager
import com.kvsuno.app.ui.adaptive.LocalWindowState
import com.kvsuno.app.ui.components.LocalBottomChromePadding
import com.kvsuno.app.ui.components.StudioSectionCard
import com.kvsuno.app.ui.components.YtmIcons
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val tag: String, val checkedAt: String) : UpdateUiState
    data class Available(val info: AppUpdateInfo, val checkedAt: String) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

private fun nowStamp(): String =
    SimpleDateFormat("HH:mm, dd MMM", Locale.getDefault()).format(Date())

@Composable
fun SettingsScreen(
    authRepo: AuthRepository,
    musicRepo: MusicRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KVSunoTheme.colors
    val windowState = LocalWindowState.current
    val bottomPadding = LocalBottomChromePadding.current
    val coroutineScope = rememberCoroutineScope()

    var serverUrl by remember { mutableStateOf(RetrofitClient.getBaseUrl()) }
    var saveSuccess by remember { mutableStateOf(false) }

    var directFailoverEnabled by remember { mutableStateOf(RetrofitClient.isDirectFailoverEnabled()) }
    var proxyInput by remember { mutableStateOf(RetrofitClient.getProxyUrl()) }
    var proxySaved by remember { mutableStateOf(false) }
    var crawlerStatusMsg by remember { mutableStateOf<String?>(null) }
    var isCheckingServer by remember { mutableStateOf(false) }

    val currentUser by authRepo.currentUser.collectAsState()
    var profileNameInput by remember { mutableStateOf(currentUser?.name.orEmpty()) }
    var profileHandleInput by remember { mutableStateOf(currentUser?.id.orEmpty()) }

    val installedVersion = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.0.5"
        } catch (_: Exception) {
            "2.0.5"
        }
    }
    var updateState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
    var notesExpanded by remember { mutableStateOf(false) }

    fun checkForUpdates() {
        coroutineScope.launch {
            updateState = UpdateUiState.Checking
            notesExpanded = false
            val latest = UpdateChecker.fetchLatest()
            updateState = when {
                latest == null || latest.tag.isBlank() ->
                    UpdateUiState.Error("Couldn't reach GitHub/Forgejo release feeds. Try again later.")
                UpdateChecker.isNewer(latest.tag, installedVersion) ->
                    UpdateUiState.Available(latest, nowStamp())
                else ->
                    UpdateUiState.UpToDate(latest.tag, nowStamp())
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.separator,
        focusedContainerColor = colors.bgTertiary,
        unfocusedContainerColor = colors.bgTertiary,
        focusedTextColor = colors.labelPrimary,
        unfocusedTextColor = colors.labelPrimary,
        focusedLabelColor = colors.accent,
        unfocusedLabelColor = colors.labelSecondary,
        cursorColor = colors.accent
    )

    val serverCard: @Composable () -> Unit = {
        StudioSectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Dns, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("KV Suno Server Host", style = KVSunoType.title3, color = colors.labelPrimary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Connect to your self-hosted KV Suno Docker / Synology NAS instance.",
                style = KVSunoType.subheadline,
                color = colors.labelSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it; saveSuccess = false },
                label = { Text("Server URL") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        isCheckingServer = true
                        coroutineScope.launch {
                            val st = musicRepo.getCrawlerStatus()
                            crawlerStatusMsg = if (st != null) {
                                "Connected: ${st.totalCreators} creators, ${st.totalIndexedSongs} tracks (${st.vietnameseHotHitsCount} VN hits)"
                            } else {
                                "Server unreachable — Direct Suno API failover active"
                            }
                            isCheckingServer = false
                        }
                    },
                    enabled = !isCheckingServer,
                    border = BorderStroke(0.75.dp, colors.separator),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Text(
                        text = if (isCheckingServer) "Checking..." else "Test Server",
                        style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.labelPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = {
                        RetrofitClient.setBaseUrl(serverUrl)
                        saveSuccess = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    if (saveSuccess) {
                        Icon(YtmIcons.Check24, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Saved", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                    } else {
                        Text("Save Host", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                    }
                }
            }
            if (crawlerStatusMsg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = crawlerStatusMsg!!,
                    color = if (crawlerStatusMsg!!.startsWith("Connected")) colors.accent else colors.labelSecondary,
                    style = KVSunoType.footnote
                )
            }
        }
    }

    val failoverCard: @Composable () -> Unit = {
        StudioSectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VpnLock, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Direct Suno CDN Failover", style = KVSunoType.title3, color = colors.labelPrimary, modifier = Modifier.weight(1f))
                Surface(
                    color = if (directFailoverEnabled) colors.accentSoft else colors.bgTertiary,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (directFailoverEnabled) "AUTO" else "PROXY",
                        color = if (directFailoverEnabled) colors.accent else colors.labelSecondary,
                        style = KVSunoType.caption2,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Official Suno Embed & Offline Cache", style = KVSunoType.headline, color = colors.labelPrimary)
                    Text(
                        text = "Online tracks stream via Suno embed; offline downloads play in ExoPlayer.",
                        style = KVSunoType.footnote,
                        color = colors.labelSecondary
                    )
                }
                Switch(
                    checked = directFailoverEnabled,
                    onCheckedChange = {
                        directFailoverEnabled = it
                        RetrofitClient.setDirectFailoverEnabled(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.labelSecondary,
                        uncheckedTrackColor = colors.bgTertiary
                    )
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = proxyInput,
                onValueChange = { proxyInput = it; proxySaved = false },
                label = { Text("HTTP/SOCKS Proxy (optional)") },
                placeholder = { Text("Leave blank for direct connection") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    RetrofitClient.setProxyUrl(proxyInput)
                    proxyInput = RetrofitClient.getProxyUrl()
                    proxySaved = true
                },
                border = BorderStroke(0.75.dp, colors.separator),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 42.dp)
            ) {
                Text(
                    text = if (proxySaved) "Proxy Saved" else "Save Proxy",
                    style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.labelPrimary
                )
            }
        }
    }

    val profileCard: @Composable () -> Unit = {
        StudioSectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(YtmIcons.PersonAudio24, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Studio Creator Profile", style = KVSunoType.title3, color = colors.labelPrimary)
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (currentUser != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentUser?.name?.firstOrNull()?.uppercaseChar()?.toString() ?: "S",
                            style = KVSunoType.headline,
                            color = colors.onAccent
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentUser?.name.orEmpty(), style = KVSunoType.headline, color = colors.labelPrimary)
                        Text(currentUser?.email.orEmpty(), style = KVSunoType.subheadline, color = colors.accent)
                    }
                    OutlinedButton(
                        onClick = { authRepo.logout() },
                        border = BorderStroke(0.75.dp, colors.signalDestructive.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        Text("Reset", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold), color = colors.signalDestructive)
                    }
                }
            } else {
                OutlinedTextField(
                    value = profileNameInput,
                    onValueChange = { profileNameInput = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = profileHandleInput,
                    onValueChange = { profileHandleInput = it },
                    label = { Text("Suno @handle (optional)") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { authRepo.saveCreatorProfile(profileNameInput, profileHandleInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 44.dp)
                ) {
                    Text("Save Profile", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }

    val cacheCard: @Composable () -> Unit = {
        StudioSectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Audio Stream Cache", style = KVSunoType.title3, color = colors.labelPrimary)
                        Text("Clear temporary ExoPlayer LRU audio buffer", style = KVSunoType.footnote, color = colors.labelSecondary)
                    }
                }
                OutlinedButton(
                    onClick = {
                        AudioCacheManager.clearCache(context)
                        Toast.makeText(context, "Audio cache cleared", Toast.LENGTH_SHORT).show()
                    },
                    border = BorderStroke(0.75.dp, colors.separator),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 42.dp)
                ) {
                    Text("Clear", style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold), color = colors.labelPrimary, maxLines = 1, softWrap = false)
                }
            }
        }
    }

    val updatesCard: @Composable () -> Unit = {
        StudioSectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("App Updates", style = KVSunoType.title3, color = colors.labelPrimary, modifier = Modifier.weight(1f))
                Surface(
                    color = if (updateState is UpdateUiState.Available) colors.accent else colors.bgTertiary,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (updateState is UpdateUiState.Available) "NEW" else "v$installedVersion",
                        color = if (updateState is UpdateUiState.Available) colors.onAccent else colors.labelSecondary,
                        style = KVSunoType.caption2,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            val available = updateState as? UpdateUiState.Available
            val statusText = when (val s = updateState) {
                is UpdateUiState.Idle -> "Check for new KV Suno Android releases on GitHub & Forgejo."
                is UpdateUiState.Checking -> "Checking release feeds..."
                is UpdateUiState.UpToDate -> "You're up to date (${s.tag}) · checked ${s.checkedAt}"
                is UpdateUiState.Available -> "${s.info.name} is available · checked ${s.checkedAt}"
                is UpdateUiState.Error -> s.message
            }
            Text(
                text = statusText,
                style = KVSunoType.footnote,
                color = if (updateState is UpdateUiState.Error) colors.signalDestructive else colors.labelSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { checkForUpdates() },
                    enabled = updateState !is UpdateUiState.Checking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.labelPrimary,
                        contentColor = colors.bgSecondary
                    ),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    if (updateState is UpdateUiState.Checking) {
                        CircularProgressIndicator(color = colors.bgSecondary, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Checking...", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = colors.bgSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check for Updates", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (available != null) {
                    OutlinedButton(
                        onClick = {
                            val url = available.info.apkUrl ?: available.info.pageUrl
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        },
                        border = BorderStroke(1.dp, colors.accent),
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                    ) {
                        Icon(YtmIcons.Download24, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download APK", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold), color = colors.accent, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (available != null && available.info.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { notesExpanded = !notesExpanded }) {
                    Text(
                        text = if (notesExpanded) "Hide release notes" else "See what's new",
                        style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent
                    )
                }
                if (notesExpanded) {
                    Surface(
                        color = colors.bgTertiary,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.5.dp, colors.separator),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = available.info.notes,
                            style = KVSunoType.footnote,
                            color = colors.labelPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary),
        contentAlignment = Alignment.TopCenter
    ) {
        val maxContentWidth = if (windowState.isDesktop) 1040.dp else 720.dp
        Column(
            modifier = Modifier
                .widthIn(max = maxContentWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .then(if (windowState.useDesktopShell) Modifier else Modifier.statusBarsPadding())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomPadding)
        ) {
            Text(
                text = "Settings",
                style = KVSunoType.largeTitle,
                color = colors.labelPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "KV Suno host, direct CDN failover, creator profile & updates",
                style = KVSunoType.subheadline,
                color = colors.labelSecondary
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (windowState.isDesktop) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        serverCard()
                        profileCard()
                        cacheCard()
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        failoverCard()
                        updatesCard()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    serverCard()
                    failoverCard()
                    profileCard()
                    cacheCard()
                    updatesCard()
                }
            }
        }
    }
}
