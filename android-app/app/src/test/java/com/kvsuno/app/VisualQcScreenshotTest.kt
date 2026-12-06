package com.kvsuno.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.kvsuno.app.data.api.DirectSunoClient
import com.kvsuno.app.data.model.Track
import com.kvsuno.app.data.repository.AuthRepository
import com.kvsuno.app.data.repository.MusicRepository
import com.kvsuno.app.player.PlayerManager
import com.kvsuno.app.ui.adaptive.WindowState
import com.kvsuno.app.ui.adaptive.computeWindowState
import com.kvsuno.app.ui.components.NavScreen
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream

private data class QcScenario(
    val id: Int,
    val fileName: String,
    val windowState: WindowState,
    val darkTheme: Boolean,
    val route: String = NavScreen.Home.route,
    val detailArgs: DetailRouteArgs? = null,
    val playerExpanded: Boolean = false
)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1600dp-h1100dp-mdpi")
class VisualQcScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val outputDir = File("/config/.gemini/antigravity/brain/64650f2e-7e17-49c0-8ccb-c427630fafcf/qc_screenshots")

    private lateinit var musicRepo: MusicRepository
    private lateinit var authRepo: AuthRepository
    private lateinit var sampleTracks: List<Track>

    @Before
    fun setup() {
        outputDir.mkdirs()
        val app = ApplicationProvider.getApplicationContext<KVSunoApp>()
        musicRepo = MusicRepository(app)
        authRepo = AuthRepository(app)

        val fallbackTracks = DirectSunoClient.getFallbackSeedTracks()
        val fallbackCreators = DirectSunoClient.getFallbackSeedCreators()
        sampleTracks = fallbackTracks.mapIndexed { i, t ->
            t.copy(
                coverUrl = "",
                promptLyrics = t.promptLyrics.ifBlank {
                    """
                    [INTRO]
                    (Warm Rhodes piano & vinyl crackle)
                    [VERSE 1]
                    Đêm Sài Gòn nhẹ rơi từng giọt mưa
                    Ánh đèn neon phản chiếu qua khung cửa
                    [CHORUS]
                    Giai điệu vang lên giữa không gian tĩnh lặng
                    Hòa cùng nhịp đập trái tim studio
                    """.trimIndent()
                },
                modelName = t.modelName.ifBlank { if (i % 2 == 0) "v4" else "v3.5" }
            )
        }
        val cleanCreators = fallbackCreators.map { c ->
            c.copy(
                avatarUrl = "",
                avatarImageUrl = "",
                topSongs = c.topSongs.map { it.copy(coverUrl = "") }
            )
        }

        musicRepo.seedPreviewData(
            tracks = sampleTracks,
            creators = cleanCreators,
            tags = listOf("V-Pop Ballad", "Warm Rhodes Piano", "Spatial Reverb", "Expressive Female Vocal"),
            savedPrompts = listOf(
                "v-pop ballad, warm rhodes piano, lush strings, intimate female vocal, spatial reverb",
                "vietnamese folk trap, dan tranh, 808 sub bass, crisp hi-hats, cinematic drop"
            ),
            generatedLyrics = """
                [INTRO]
                (Atmospheric synth pad)
                [VERSE 1]
                Phố đêm lặng trôi dưới ánh đèn vàng
                [CHORUS]
                Ngân vang khúc hát Sài Gòn mùa mưa
            """.trimIndent()
        )

        val lead = sampleTracks.first()
        PlayerManager.seedPreviewState(
            track = lead,
            queue = sampleTracks.take(8),
            isPlaying = true,
            positionMs = 84_000L,
            durationMs = 204_000L,
            likedIds = sampleTracks.take(3).map { it.id }.toSet(),
            history = sampleTracks.take(5)
        )
    }

    private fun sampleDetailArgs(): DetailRouteArgs {
        val lead = sampleTracks.first()
        return DetailRouteArgs(
            id = lead.handle.ifBlank { "futurescall" },
            title = lead.artist.ifBlank { "@futurescall" },
            coverUrl = "",
            subtitle = "Suno AI Producer • V-Pop & Ballad",
            type = "creator"
        )
    }

    @Test
    fun renderAllFormFactorsAndTabsForVisualQc() {
        val mobile = computeWindowState(widthDp = 390, heightDp = 844)
        val foldablePortrait = computeWindowState(widthDp = 690, heightDp = 840)
        val foldableBook = computeWindowState(
            widthDp = 840,
            heightDp = 690,
            isHalfOpened = true,
            isHorizontalHinge = false,
            hingeStartDp = 410f,
            hingeWidthDp = 20f
        )
        val foldableTabletop = computeWindowState(
            widthDp = 690,
            heightDp = 840,
            isHalfOpened = true,
            isHorizontalHinge = true,
            hingeTopDp = 410f,
            hingeHeightDp = 20f
        )
        val tablet = computeWindowState(widthDp = 1024, heightDp = 768)
        val desktop = computeWindowState(widthDp = 1440, heightDp = 900)

        var currentScenario by mutableStateOf(
            QcScenario(0, "mobile_dark_home.png", mobile, darkTheme = true, route = NavScreen.Home.route)
        )
        var capturedHostView: View? = null

        composeRule.setContent {
            val s = currentScenario
            capturedHostView = LocalView.current
            key(s.id) {
                Box(
                    modifier = Modifier.size(s.windowState.widthDp.dp, s.windowState.heightDp.dp)
                ) {
                    KVSunoAppContent(
                        musicRepo = musicRepo,
                        authRepo = authRepo,
                        initialRoute = s.route,
                        initialDetailArgs = s.detailArgs,
                        initialPlayerExpanded = s.playerExpanded,
                        windowStateOverride = s.windowState,
                        darkThemeOverride = s.darkTheme,
                        reducedMotionOverride = true
                    )
                }
            }
        }

        var nextId = 1
        fun snap(
            fileName: String,
            windowState: WindowState,
            darkTheme: Boolean,
            route: String = NavScreen.Home.route,
            detailArgs: DetailRouteArgs? = null,
            playerExpanded: Boolean = false,
            afterRender: (() -> Unit)? = null
        ) {
            currentScenario = QcScenario(
                id = nextId++,
                fileName = fileName,
                windowState = windowState,
                darkTheme = darkTheme,
                route = route,
                detailArgs = detailArgs,
                playerExpanded = playerExpanded
            )
            composeRule.waitForIdle()
            ShadowLooper.idleMainLooper()
            composeRule.mainClock.advanceTimeBy(120)
            composeRule.waitForIdle()
            afterRender?.invoke()
            if (afterRender != null) {
                composeRule.waitForIdle()
                ShadowLooper.idleMainLooper()
                composeRule.mainClock.advanceTimeBy(120)
                composeRule.waitForIdle()
            }

            val host = capturedHostView ?: error("Host view missing")
            val w = windowState.widthDp
            val h = windowState.heightDp
            host.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            host.layout(0, 0, w, h)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            host.draw(canvas)

            val outFile = File(outputDir, fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            assertTrue("PNG should be non-empty: $fileName", outFile.length() > 1024L)
        }

        // 1. Mobile Dark (all 5 tabs + search active + detail + full player)
        snap("mobile_dark_home.png", mobile, darkTheme = true, route = NavScreen.Home.route)
        snap("mobile_dark_explore.png", mobile, darkTheme = true, route = NavScreen.Search.route)
        snap("mobile_dark_explore_search.png", mobile, darkTheme = true, route = NavScreen.Search.route) {
            composeRule.onNodeWithText("Search tracks, @creators, or Style DNA").performClick()
        }
        snap("mobile_dark_studio.png", mobile, darkTheme = true, route = NavScreen.Studio.route)
        snap("mobile_dark_library.png", mobile, darkTheme = true, route = NavScreen.Library.route)
        snap("mobile_dark_settings.png", mobile, darkTheme = true, route = NavScreen.Settings.route)
        snap("mobile_dark_detail.png", mobile, darkTheme = true, detailArgs = sampleDetailArgs())
        snap("mobile_dark_player.png", mobile, darkTheme = true, playerExpanded = true)

        // 2. Mobile Light (key screens)
        snap("mobile_light_home.png", mobile, darkTheme = false, route = NavScreen.Home.route)
        snap("mobile_light_studio.png", mobile, darkTheme = false, route = NavScreen.Studio.route)
        snap("mobile_light_settings.png", mobile, darkTheme = false, route = NavScreen.Settings.route)
        snap("mobile_light_player.png", mobile, darkTheme = false, playerExpanded = true)

        // 3. Foldable (Unfolded Portrait, Book Vertical Hinge, Tabletop Horizontal Hinge)
        snap("foldable_portrait_home.png", foldablePortrait, darkTheme = true, route = NavScreen.Home.route)
        snap("foldable_book_studio.png", foldableBook, darkTheme = true, route = NavScreen.Studio.route)
        snap("foldable_book_library.png", foldableBook, darkTheme = true, route = NavScreen.Library.route)
        snap("foldable_book_detail.png", foldableBook, darkTheme = true, detailArgs = sampleDetailArgs())
        snap("foldable_tabletop_player.png", foldableTabletop, darkTheme = true, playerExpanded = true)

        // 4. Tablet Landscape (all tabs + detail + player)
        snap("tablet_dark_home.png", tablet, darkTheme = true, route = NavScreen.Home.route)
        snap("tablet_dark_explore.png", tablet, darkTheme = true, route = NavScreen.Search.route)
        snap("tablet_dark_studio.png", tablet, darkTheme = true, route = NavScreen.Studio.route)
        snap("tablet_dark_library.png", tablet, darkTheme = true, route = NavScreen.Library.route)
        snap("tablet_dark_settings.png", tablet, darkTheme = true, route = NavScreen.Settings.route)
        snap("tablet_dark_detail.png", tablet, darkTheme = true, detailArgs = sampleDetailArgs())
        snap("tablet_dark_player.png", tablet, darkTheme = true, playerExpanded = true)

        // 5. Desktop 3-Pane Studio Workspace (Dark all tabs + Light key screens)
        snap("desktop_dark_home.png", desktop, darkTheme = true, route = NavScreen.Home.route)
        snap("desktop_dark_explore.png", desktop, darkTheme = true, route = NavScreen.Search.route)
        snap("desktop_dark_studio.png", desktop, darkTheme = true, route = NavScreen.Studio.route)
        snap("desktop_dark_library.png", desktop, darkTheme = true, route = NavScreen.Library.route)
        snap("desktop_dark_settings.png", desktop, darkTheme = true, route = NavScreen.Settings.route)
        snap("desktop_dark_detail.png", desktop, darkTheme = true, detailArgs = sampleDetailArgs())
        snap("desktop_dark_player.png", desktop, darkTheme = true, playerExpanded = true)
        snap("desktop_light_home.png", desktop, darkTheme = false, route = NavScreen.Home.route)
        snap("desktop_light_studio.png", desktop, darkTheme = false, route = NavScreen.Studio.route)
    }
}
