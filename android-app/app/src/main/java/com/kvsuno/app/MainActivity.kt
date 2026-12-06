package com.kvsuno.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kvsuno.app.data.repository.AuthRepository
import com.kvsuno.app.data.repository.MusicRepository
import com.kvsuno.app.player.PlayerManager
import com.kvsuno.app.ui.adaptive.LocalWindowState
import com.kvsuno.app.ui.adaptive.ProvideWindowState
import com.kvsuno.app.ui.adaptive.WindowState
import com.kvsuno.app.ui.components.AppNavigationRail
import com.kvsuno.app.ui.components.AppSidebar
import com.kvsuno.app.ui.components.BottomNavBar
import com.kvsuno.app.ui.components.DesktopInspectorPane
import com.kvsuno.app.ui.components.DesktopTopTransportBar
import com.kvsuno.app.ui.components.LocalBottomChromePadding
import com.kvsuno.app.ui.components.MiniPlayer
import com.kvsuno.app.ui.components.NavScreen
import com.kvsuno.app.ui.components.ScrollEdgeFade
import com.kvsuno.app.ui.components.SunoEmbedPlayerHost
import com.kvsuno.app.ui.screens.detail.DetailScreen
import com.kvsuno.app.ui.screens.home.HomeScreen
import com.kvsuno.app.ui.screens.library.LibraryScreen
import com.kvsuno.app.ui.screens.player.FullPlayerScreen
import com.kvsuno.app.ui.screens.search.SearchScreen
import com.kvsuno.app.ui.screens.settings.SettingsScreen
import com.kvsuno.app.ui.screens.studio.PromptStudioScreen
import com.kvsuno.app.ui.theme.KVSunoTheme

@VisibleForTesting
internal data class DetailRouteArgs(
    val id: String,
    val title: String,
    val coverUrl: String,
    val subtitle: String,
    val type: String
)

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        PlayerManager.getExoPlayer(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            KVSunoAppContent(
                musicRepo = remember { KVSunoApp.instance.musicRepository },
                authRepo = remember { KVSunoApp.instance.authRepository }
            )
        }
    }
}

@Composable
internal fun KVSunoAppContent(
    musicRepo: MusicRepository,
    authRepo: AuthRepository,
    initialRoute: String = NavScreen.Home.route,
    initialDetailArgs: DetailRouteArgs? = null,
    initialPlayerExpanded: Boolean = false,
    windowStateOverride: WindowState? = null,
    darkThemeOverride: Boolean? = null,
    reducedMotionOverride: Boolean? = null
) {
    val resolvedDark = darkThemeOverride ?: isSystemInDarkTheme()
    KVSunoTheme(
        darkTheme = resolvedDark,
        reducedMotionOverride = reducedMotionOverride
    ) {
        ProvideWindowState(overrideState = windowStateOverride) {
            KVSunoMainShell(
                musicRepo = musicRepo,
                authRepo = authRepo,
                initialRoute = initialRoute,
                initialDetailArgs = initialDetailArgs,
                initialPlayerExpanded = initialPlayerExpanded
            )
        }
    }
}

@Composable
private fun KVSunoMainShell(
    musicRepo: MusicRepository,
    authRepo: AuthRepository,
    initialRoute: String,
    initialDetailArgs: DetailRouteArgs?,
    initialPlayerExpanded: Boolean
) {
    val windowState = LocalWindowState.current
    val colors = KVSunoTheme.colors
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: initialRoute

    val studioTags by musicRepo.studioTags.collectAsState()
    val currentTrack by PlayerManager.currentTrack.collectAsState()
    val isPlaying by PlayerManager.isPlaying.collectAsState()
    val isShuffle by PlayerManager.isShuffle.collectAsState()
    val isRepeat by PlayerManager.isRepeat.collectAsState()
    val queue by PlayerManager.queue.collectAsState()
    val queueIndex by PlayerManager.queueIndex.collectAsState()
    val currentPosition by PlayerManager.currentPosition.collectAsState()
    val duration by PlayerManager.duration.collectAsState()
    val embedTrackId by PlayerManager.embedTrackId.collectAsState()

    val effectiveDuration = if (duration > 0L) duration else ((currentTrack?.duration ?: 0) * 1000L)
    val progressFraction = if (effectiveDuration > 0L) {
        (currentPosition.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
    } else 0f

    var detailArgs by remember { mutableStateOf(initialDetailArgs) }
    var isPlayerExpanded by remember { mutableStateOf(initialPlayerExpanded) }
    var isSidebarCollapsed by remember { mutableStateOf(false) }
    var isDesktopInspectorVisible by remember { mutableStateOf(true) }

    val navigateTopLevel: (String) -> Unit = { route ->
        detailArgs = null
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(NavScreen.Home.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val openArtistDetail: (String, String, String) -> Unit = { name, avatarUrl, subtitle ->
        val cleanHandle = name.removePrefix("@").trim()
        detailArgs = DetailRouteArgs(
            id = cleanHandle,
            title = if (name.startsWith("@")) name else "@$cleanHandle",
            coverUrl = avatarUrl,
            subtitle = subtitle,
            type = "creator"
        )
    }

    val openPlaylistDetail: (String, String, String, String) -> Unit = { id, title, coverUrl, subtitle ->
        detailArgs = DetailRouteArgs(
            id = id,
            title = title,
            coverUrl = coverUrl,
            subtitle = subtitle,
            type = "playlist"
        )
    }

    val bottomChromeClearance = when {
        windowState.useDesktopShell -> 28.dp
        windowState.useNavigationRail -> if (currentTrack != null) 96.dp else 28.dp
        else -> if (currentTrack != null) 168.dp else 100.dp
    }

    val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
        CompositionLocalProvider(LocalBottomChromePadding provides bottomChromeClearance) {
            Box(modifier = contentModifier) {
                NavHost(
                    navController = navController,
                    startDestination = initialRoute,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(NavScreen.Home.route) {
                        HomeScreen(
                            musicRepo = musicRepo,
                            onNavigateSettings = { navigateTopLevel(NavScreen.Settings.route) },
                            onNavigateStudio = { navigateTopLevel(NavScreen.Studio.route) },
                            onArtistClick = openArtistDetail,
                            onNavigateSearch = { navigateTopLevel(NavScreen.Search.route) }
                        )
                    }
                    composable(NavScreen.Search.route) {
                        SearchScreen(
                            musicRepo = musicRepo,
                            onArtistClick = openArtistDetail,
                            onNavigateStudio = { navigateTopLevel(NavScreen.Studio.route) }
                        )
                    }
                    composable(NavScreen.Studio.route) {
                        PromptStudioScreen(musicRepo = musicRepo)
                    }
                    composable(NavScreen.Library.route) {
                        LibraryScreen(
                            authRepo = authRepo,
                            musicRepo = musicRepo,
                            onNavigateSearch = { navigateTopLevel(NavScreen.Search.route) },
                            onNavigateStudio = { navigateTopLevel(NavScreen.Studio.route) },
                            onNavigateSettings = { navigateTopLevel(NavScreen.Settings.route) },
                            onArtistClick = openArtistDetail,
                            onPlaylistClick = openPlaylistDetail
                        )
                    }
                    composable(NavScreen.Settings.route) {
                        SettingsScreen(
                            authRepo = authRepo,
                            musicRepo = musicRepo
                        )
                    }
                }

                AnimatedVisibility(
                    visible = detailArgs != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    detailArgs?.let { args ->
                        DetailScreen(
                            id = args.id,
                            title = args.title,
                            coverUrl = args.coverUrl,
                            subtitle = args.subtitle,
                            type = args.type,
                            musicRepo = musicRepo,
                            onBack = { detailArgs = null }
                        )
                    }
                }
            }
        }
    }

    BackHandler(enabled = isPlayerExpanded || detailArgs != null) {
        when {
            isPlayerExpanded -> isPlayerExpanded = false
            detailArgs != null -> detailArgs = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    event.key == Key.Escape && (isPlayerExpanded || detailArgs != null) -> {
                        if (isPlayerExpanded) isPlayerExpanded = false else detailArgs = null
                        true
                    }
                    event.isCtrlPressed && event.key == Key.F -> {
                        navigateTopLevel(NavScreen.Search.route)
                        true
                    }
                    event.isCtrlPressed && event.key == Key.One -> {
                        navigateTopLevel(NavScreen.Home.route)
                        true
                    }
                    event.isCtrlPressed && event.key == Key.Two -> {
                        navigateTopLevel(NavScreen.Search.route)
                        true
                    }
                    event.isCtrlPressed && event.key == Key.Three -> {
                        navigateTopLevel(NavScreen.Studio.route)
                        true
                    }
                    event.isCtrlPressed && event.key == Key.Four -> {
                        navigateTopLevel(NavScreen.Library.route)
                        true
                    }
                    event.isCtrlPressed && event.key == Key.Five -> {
                        navigateTopLevel(NavScreen.Settings.route)
                        true
                    }
                    else -> false
                }
            }
    ) {
        when {
            windowState.useDesktopShell -> {
                // Desktop 3-Pane Studio Workspace (>= 1200dp)
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isSidebarCollapsed) {
                        AppNavigationRail(
                            currentRoute = currentRoute,
                            onNavigate = navigateTopLevel,
                            studioTagCount = studioTags.size,
                            onToggleExpandSidebar = { isSidebarCollapsed = false }
                        )
                    } else {
                        AppSidebar(
                            currentRoute = currentRoute,
                            onNavigate = navigateTopLevel,
                            studioTagCount = studioTags.size,
                            onCollapseSidebar = { isSidebarCollapsed = true }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        DesktopTopTransportBar(
                            track = currentTrack,
                            isPlaying = isPlaying,
                            isShuffle = isShuffle,
                            isRepeat = isRepeat,
                            currentPositionMs = currentPosition,
                            durationMs = duration,
                            isSidebarCollapsed = isSidebarCollapsed,
                            isInspectorVisible = isDesktopInspectorVisible,
                            onToggleSidebar = { isSidebarCollapsed = !isSidebarCollapsed },
                            onToggleInspector = { isDesktopInspectorVisible = !isDesktopInspectorVisible },
                            onOpenSearch = { navigateTopLevel(NavScreen.Search.route) },
                            onOpenFullPlayer = { if (currentTrack != null) isPlayerExpanded = true }
                        )

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            mainContent(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            if (isDesktopInspectorVisible) {
                                DesktopInspectorPane(
                                    track = currentTrack,
                                    queue = queue,
                                    queueIndex = queueIndex,
                                    musicRepo = musicRepo,
                                    onOpenFullPlayer = { isPlayerExpanded = true },
                                    onOpenStudio = { navigateTopLevel(NavScreen.Studio.route) }
                                )
                            }
                        }
                    }
                }
            }

            windowState.useNavigationRail -> {
                // Tablet Landscape, Foldable Book & Medium Landscape Chrome
                Row(modifier = Modifier.fillMaxSize()) {
                    if (windowState.useSidebarNavigation && !isSidebarCollapsed) {
                        AppSidebar(
                            currentRoute = currentRoute,
                            onNavigate = navigateTopLevel,
                            studioTagCount = studioTags.size,
                            onCollapseSidebar = { isSidebarCollapsed = true }
                        )
                    } else {
                        AppNavigationRail(
                            currentRoute = currentRoute,
                            onNavigate = navigateTopLevel,
                            studioTagCount = studioTags.size,
                            onToggleExpandSidebar = if (windowState.useSidebarNavigation) {
                                { isSidebarCollapsed = false }
                            } else null
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        mainContent(Modifier.fillMaxSize())

                        if (currentTrack != null) {
                            ScrollEdgeFade(
                                atBottom = true,
                                height = 40.dp,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }

                        val miniPlayerMaxWidth = if (windowState.isBook && windowState.hingeStartDp > 0f) {
                            (windowState.widthDp - windowState.hingeStartDp - windowState.hingeWidthDp - 24f)
                                .coerceAtLeast(280f)
                                .dp
                        } else {
                            540.dp
                        }

                        MiniPlayer(
                            track = currentTrack,
                            isPlaying = isPlaying,
                            progressFraction = progressFraction,
                            onTogglePlay = { PlayerManager.togglePlayPause() },
                            onSkipNext = { PlayerManager.playNext() },
                            onClickExpand = { isPlayerExpanded = true },
                            isFloatingWide = true,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .widthIn(max = miniPlayerMaxWidth)
                                .navigationBarsPadding()
                                .padding(end = 16.dp, bottom = 12.dp)
                        )
                    }
                }
            }

            else -> {
                // Compact Phone & Unfolded Foldable Portrait Chrome (edge-to-edge under floating glass capsules)
                Scaffold(
                    containerColor = colors.bgPrimary,
                    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
                ) { _ ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        mainContent(Modifier.fillMaxSize())

                        ScrollEdgeFade(
                            atBottom = true,
                            height = if (currentTrack != null) 144.dp else 76.dp,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MiniPlayer(
                                track = currentTrack,
                                isPlaying = isPlaying,
                                progressFraction = progressFraction,
                                onTogglePlay = { PlayerManager.togglePlayPause() },
                                onSkipNext = { PlayerManager.playNext() },
                                onClickExpand = { isPlayerExpanded = true },
                                isFloatingWide = false
                            )
                            BottomNavBar(
                                currentRoute = currentRoute,
                                onNavigate = navigateTopLevel,
                                studioTagCount = studioTags.size
                            )
                        }
                    }
                }
            }
        }

        val activeEmbedId = embedTrackId
        if (activeEmbedId != null) {
            SunoEmbedPlayerHost(
                trackId = activeEmbedId,
                modifier = Modifier
                    .size(width = 360.dp, height = 120.dp)
                    .offset(x = (-5000).dp)
                    .alpha(0f)
            )
        }

        AnimatedVisibility(
            visible = isPlayerExpanded && currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            FullPlayerScreen(
                musicRepo = musicRepo,
                onCollapse = { isPlayerExpanded = false },
                onNavigateStudio = {
                    isPlayerExpanded = false
                    navigateTopLevel(NavScreen.Studio.route)
                },
                onArtistClick = openArtistDetail
            )
        }
    }
}
