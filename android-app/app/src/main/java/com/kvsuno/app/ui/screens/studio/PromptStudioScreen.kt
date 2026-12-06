package com.kvsuno.app.ui.screens.studio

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvsuno.app.data.api.DirectSunoClient
import com.kvsuno.app.data.model.GeneratedLyricsResult
import com.kvsuno.app.data.model.PromptScoreResult
import com.kvsuno.app.data.repository.MusicRepository
import com.kvsuno.app.ui.adaptive.LocalWindowState
import com.kvsuno.app.ui.components.AppleFilterChip
import com.kvsuno.app.ui.components.LocalBottomChromePadding
import com.kvsuno.app.ui.components.StudioSectionCard
import com.kvsuno.app.ui.components.YtmIcons
import com.kvsuno.app.ui.components.appleHoverFocus
import com.kvsuno.app.ui.theme.KVSunoTheme
import com.kvsuno.app.ui.theme.KVSunoType
import kotlinx.coroutines.launch

private val wikiCategories = listOf(
    "All",
    "Vietnamese DNA",
    "Genres",
    "Instruments",
    "Vocals",
    "SFX & Mastering",
    "Metatags"
)

private val lyricGenres = listOf("Pop Ballad", "V-Pop", "Rap / Folk Trap", "Bolero", "EDM / Vinahouse", "Cinematic")
private val lyricStructures = listOf("Standard Pop", "Rap / Hip-Hop", "Cinematic")

@Composable
fun PromptStudioScreen(
    musicRepo: MusicRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KVSunoTheme.colors
    val windowState = LocalWindowState.current
    val bottomPadding = LocalBottomChromePadding.current
    val coroutineScope = rememberCoroutineScope()

    val studioTags by musicRepo.studioTags.collectAsState()
    val customPromptText by musicRepo.customPromptText.collectAsState()
    val generatedLyricsText by musicRepo.generatedLyricsText.collectAsState()

    var selectedCategory by remember { mutableStateOf("All") }
    var wikiQuery by remember { mutableStateOf("") }

    var scoreResult by remember { mutableStateOf<PromptScoreResult?>(null) }
    var styleExplanation by remember { mutableStateOf<String?>(null) }
    var previousPromptBeforeApply by remember { mutableStateOf<String?>(null) }
    var isScoring by remember { mutableStateOf(false) }

    var lyricTopic by remember { mutableStateOf("Đêm Mưa Sài Gòn") }
    var lyricGenre by remember { mutableStateOf(lyricGenres.first()) }
    var lyricStructure by remember { mutableStateOf(lyricStructures.first()) }
    var lyricLanguage by remember { mutableStateOf("vi") }
    var generatedLyricsInfo by remember { mutableStateOf<GeneratedLyricsResult?>(null) }
    var isGeneratingLyrics by remember { mutableStateOf(false) }

    val filteredWiki = remember(selectedCategory, wikiQuery) {
        val q = wikiQuery.trim().lowercase()
        DirectSunoClient.soundWikiCatalog.filter { item ->
            val catOk = selectedCategory == "All" || item.category == selectedCategory
            val qOk = q.isEmpty() || item.name.lowercase().contains(q) || item.promptSnippet.lowercase().contains(q)
            catOk && qOk
        }
    }

    fun copyToClipboard(label: String, content: String) {
        if (content.isBlank()) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, content))
        Toast.makeText(context, "Copied $label", Toast.LENGTH_SHORT).show()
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

    val studioComposerBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Card 1: Active Style Prompt Composer
            StudioSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = YtmIcons.Spark24,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Prompt Composer", style = KVSunoType.title3, color = colors.labelPrimary)
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = colors.accentSoft) {
                        Text(
                            text = "${studioTags.size} tags",
                            style = KVSunoType.caption1.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = customPromptText,
                    onValueChange = { musicRepo.setCustomPromptText(it) },
                    label = { Text("Suno Style Prompt") },
                    placeholder = { Text("Tap Sound Wiki tags below to append...") },
                    minLines = 3,
                    maxLines = 5,
                    colors = fieldColors,
                    textStyle = KVSunoType.monoCode.copy(color = colors.labelPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (studioTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    StudioTagChipFlow(
                        tags = studioTags,
                        onRemoveTag = { musicRepo.removeStudioTag(it) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Single prominent primary CTA per card
                Button(
                    onClick = {
                        val active = customPromptText.ifBlank { studioTags.joinToString(", ") }
                        isScoring = true
                        coroutineScope.launch {
                            scoreResult = musicRepo.optimizePrompt(active, lyricLanguage)
                            styleExplanation = musicRepo.explainStyle("Studio Prompt", active, lyricLanguage).explanation
                            isScoring = false
                        }
                    },
                    enabled = !isScoring,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                ) {
                    if (isScoring) {
                        CircularProgressIndicator(color = colors.onAccent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Evaluating 5 Acoustic Pillars...", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold))
                    } else {
                        Text("Score & Optimize", style = KVSunoType.headline, maxLines = 1, softWrap = false)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val active = customPromptText.ifBlank { studioTags.joinToString(", ") }
                            copyToClipboard("Suno Style Prompt", active)
                        },
                        border = BorderStroke(0.75.dp, colors.separator),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                    ) {
                        Text("Copy Prompt", style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold), color = colors.labelPrimary, maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = {
                            if (musicRepo.saveCurrentPrompt()) {
                                Toast.makeText(context, "Saved preset to Library", Toast.LENGTH_SHORT).show()
                            }
                        },
                        border = BorderStroke(0.75.dp, colors.separator),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                    ) {
                        Text("Save Preset", style = KVSunoType.footnote.copy(fontWeight = FontWeight.SemiBold), color = colors.accent, maxLines = 1, softWrap = false)
                    }

                    if (customPromptText.isNotBlank() || studioTags.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                musicRepo.clearStudio()
                                scoreResult = null
                                styleExplanation = null
                                previousPromptBeforeApply = null
                            },
                            border = BorderStroke(0.75.dp, colors.separator),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Text("Clear", style = KVSunoType.footnote, color = colors.labelSecondary, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // Card 2: 5-Pillar Optimizer Result (with Undo support per generative-ai.md)
            val sr = scoreResult
            if (sr != null) {
                StudioSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("5-Pillar Acoustic Score", style = KVSunoType.title3, color = colors.labelPrimary)
                        Surface(shape = RoundedCornerShape(10.dp), color = colors.accent) {
                            Text(
                                text = "${sr.score}/100 • ${sr.producerGrade}",
                                style = KVSunoType.caption1.copy(fontWeight = FontWeight.Bold),
                                color = colors.onAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    sr.pillars.entries.forEach { (pillar, detail) ->
                        val hasSignal = detail.isNotBlank() && !detail.contains("missing", ignoreCase = true)
                        Column(modifier = Modifier.padding(vertical = 3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = pillar.replaceFirstChar { it.uppercase() },
                                    style = KVSunoType.caption1.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.labelPrimary
                                )
                                Text(
                                    text = detail,
                                    style = KVSunoType.caption1,
                                    color = colors.labelSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { if (hasSignal) (sr.score / 100f).coerceIn(0.45f, 1f) else 0.25f },
                                color = if (hasSignal) colors.accent else colors.signalWarning,
                                trackColor = colors.bgTertiary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                    if (!styleExplanation.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = styleExplanation!!, style = KVSunoType.footnote, color = colors.labelSecondary)
                    }
                    if (sr.suggestedTags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Suggested tags (tap to add):",
                            style = KVSunoType.caption1.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(sr.suggestedTags) { sug ->
                                Surface(
                                    onClick = { musicRepo.addStudioTag(sug) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.accentSoft,
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "+ $sug",
                                            style = KVSunoType.caption1.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                previousPromptBeforeApply = customPromptText.ifBlank { studioTags.joinToString(", ") }
                                musicRepo.loadFullStyle(sr.optimizedPrompt)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.labelPrimary, contentColor = colors.bgSecondary),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Text("Apply Optimized", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold))
                        }
                        if (previousPromptBeforeApply != null) {
                            OutlinedButton(
                                onClick = {
                                    previousPromptBeforeApply?.let { prev ->
                                        musicRepo.loadFullStyle(prev)
                                        previousPromptBeforeApply = null
                                    }
                                },
                                border = BorderStroke(0.75.dp, colors.separator),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.heightIn(min = 42.dp)
                            ) {
                                Icon(YtmIcons.Undo24, contentDescription = null, tint = colors.labelPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Undo", style = KVSunoType.footnote, color = colors.labelPrimary)
                            }
                        }
                    }
                }
            }

            // Card 3: Autonomous AI Lyrics Generator
            StudioSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("AI Lyrics Generator", style = KVSunoType.title3, color = colors.labelPrimary)
                    Surface(shape = RoundedCornerShape(10.dp), color = colors.bgTertiary) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            listOf("vi" to "VI", "en" to "EN").forEach { (code, label) ->
                                val selected = lyricLanguage == code
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) colors.bgSecondary else Color.Transparent)
                                        .clickable { lyricLanguage = code }
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = KVSunoType.caption1.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) colors.labelPrimary else colors.labelSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = lyricTopic,
                    onValueChange = { lyricTopic = it },
                    label = { Text("Song Topic / Story") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lyricGenres) { g ->
                        AppleFilterChip(
                            label = g,
                            isSelected = lyricGenre == g,
                            onClick = { lyricGenre = g }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lyricStructures) { s ->
                        AppleFilterChip(
                            label = s,
                            isSelected = lyricStructure == s,
                            onClick = { lyricStructure = s }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        isGeneratingLyrics = true
                        coroutineScope.launch {
                            val res = musicRepo.generateLyrics(
                                topic = lyricTopic,
                                genre = lyricGenre,
                                mood = "Emotional and Catchy",
                                vocalType = "Expressive Lead",
                                structure = lyricStructure,
                                language = lyricLanguage
                            )
                            generatedLyricsInfo = res
                            musicRepo.setGeneratedLyricsText(res.lyrics)
                            isGeneratingLyrics = false
                        }
                    },
                    enabled = !isGeneratingLyrics,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.labelPrimary, contentColor = colors.bgSecondary),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                ) {
                    if (isGeneratingLyrics) {
                        CircularProgressIndicator(color = colors.bgSecondary, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Composing structured sections...", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold))
                    } else {
                        Text("Generate Lyrics", style = KVSunoType.headline)
                    }
                }

                if (generatedLyricsText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = generatedLyricsText,
                        onValueChange = { musicRepo.setGeneratedLyricsText(it) },
                        label = { Text(generatedLyricsInfo?.title ?: "Generated Lyrics") },
                        minLines = 5,
                        maxLines = 10,
                        colors = fieldColors,
                        textStyle = KVSunoType.monoCode.copy(color = colors.labelPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        generatedLyricsInfo?.suggestedStylePrompt?.takeIf { it.isNotBlank() }?.let { sug ->
                            TextButton(onClick = { musicRepo.loadFullStyle(sug) }) {
                                Text("Load Style", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold), color = colors.accent)
                            }
                        }
                        TextButton(onClick = { copyToClipboard("Suno Lyrics", generatedLyricsText) }) {
                            Text("Copy Lyrics", style = KVSunoType.footnote.copy(fontWeight = FontWeight.Bold), color = colors.labelPrimary)
                        }
                    }
                }
            }
        }
    }

    val soundWikiBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StudioSectionCard {
                Text("Sound Wiki Acoustic Catalog", style = KVSunoType.title3, color = colors.labelPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap any tag below to inject it directly into your active Suno prompt.",
                    style = KVSunoType.subheadline,
                    color = colors.labelSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = wikiQuery,
                    onValueChange = { wikiQuery = it },
                    label = { Text("Filter Sound Wiki tags") },
                    placeholder = { Text("e.g. Vinahouse, Rhodes, [Drop]") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(wikiCategories) { cat ->
                        AppleFilterChip(
                            label = cat,
                            isSelected = selectedCategory == cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }
            }

            filteredWiki.forEach { item ->
                Surface(
                    onClick = {
                        musicRepo.addStudioTag(item.promptSnippet)
                        Toast.makeText(context, "Added '${item.name}' to Prompt Studio", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.bgSecondary,
                    border = BorderStroke(0.5.dp, colors.separator),
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleHoverFocus(RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.name,
                                    style = KVSunoType.headline,
                                    color = colors.labelPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(shape = RoundedCornerShape(6.dp), color = colors.bgTertiary) {
                                    Text(
                                        text = item.category,
                                        style = KVSunoType.caption2,
                                        color = colors.labelSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.promptSnippet,
                                style = KVSunoType.monoCode,
                                color = colors.labelSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(shape = RoundedCornerShape(14.dp), color = colors.accentSoft) {
                            Text(
                                text = "+ Add",
                                style = KVSunoType.caption1.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .then(if (windowState.useDesktopShell) Modifier else Modifier.statusBarsPadding())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Prompt Studio",
                    style = KVSunoType.largeTitle,
                    color = colors.labelPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "5-pillar acoustic optimizer, lyrics & tags",
                    style = KVSunoType.subheadline,
                    color = colors.labelSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.bgTertiary,
                border = BorderStroke(0.5.dp, colors.separator)
            ) {
                Text(
                    text = "Local AI • Zero Key",
                    style = KVSunoType.caption2,
                    color = colors.labelSecondary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        if (windowState.useSplitPane) {
            // Hinge-aware 2-Pane side-by-side Studio + Sound Wiki
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(if (windowState.isBook && windowState.hingeWidthDp > 0f) 0.dp else 18.dp)
            ) {
                val leftModifier = if (windowState.isBook && windowState.hingeStartDp > 220f) {
                    Modifier
                        .width((windowState.hingeStartDp - 36f).coerceAtLeast(260f).dp)
                        .fillMaxHeight()
                } else {
                    Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                }
                LazyColumn(
                    modifier = leftModifier,
                    contentPadding = PaddingValues(bottom = bottomPadding)
                ) {
                    item { studioComposerBlock() }
                }
                if (windowState.isBook && windowState.hingeWidthDp > 0f) {
                    Spacer(modifier = Modifier.width(windowState.hingeWidthDp.dp))
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(if (windowState.isBook && windowState.hingeStartDp > 220f) 1f else 0.48f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = bottomPadding)
                ) {
                    item { soundWikiBlock() }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { studioComposerBlock() }
                item { soundWikiBlock() }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioTagChipFlow(
    tags: List<String>,
    onRemoveTag: (String) -> Unit
) {
    val colors = KVSunoTheme.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tags.forEach { tag ->
            Surface(
                onClick = { onRemoveTag(tag) },
                shape = RoundedCornerShape(16.dp),
                color = colors.accentSoft,
                border = BorderStroke(0.75.dp, colors.accent.copy(alpha = 0.4f)),
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tag,
                        style = KVSunoType.monoCode.copy(fontSize = 12.sp),
                        color = colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("×", style = KVSunoType.subheadline.copy(fontWeight = FontWeight.Bold), color = colors.labelPrimary)
                }
            }
        }
    }
}
