package com.kvsuno.app

import androidx.compose.ui.graphics.Color
import com.kvsuno.app.data.api.DirectSunoClient
import com.kvsuno.app.data.model.Track
import com.kvsuno.app.data.repository.MusicRepository
import com.kvsuno.app.data.update.UpdateChecker
import com.kvsuno.app.ui.adaptive.FoldPosture
import com.kvsuno.app.ui.adaptive.FormFactor
import com.kvsuno.app.ui.adaptive.WidthClass
import com.kvsuno.app.ui.adaptive.computeWindowState
import com.kvsuno.app.ui.theme.DarkKVSunoPalette
import com.kvsuno.app.ui.theme.LightKVSunoPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class KVSunoUnitTest {

    private fun relativeLuminance(c: Color): Double {
        fun channel(v: Float): Double =
            if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    @Test
    fun widthClass_breakpointsMatchMaterial3AdaptiveSpec() {
        assertEquals(WidthClass.Compact, WidthClass.forWidthDp(390))
        assertEquals(WidthClass.Medium, WidthClass.forWidthDp(600))
        assertEquals(WidthClass.Medium, WidthClass.forWidthDp(839))
        assertEquals(WidthClass.Expanded, WidthClass.forWidthDp(840))
        assertEquals(WidthClass.Expanded, WidthClass.forWidthDp(1200))
    }

    @Test
    fun computeWindowState_coversPhoneFoldableTabletAndDesktopModes() {
        // Standard compact phone portrait
        val phone = computeWindowState(widthDp = 390, heightDp = 844)
        assertTrue(phone.isCompact)
        assertFalse(phone.isWide)
        assertFalse(phone.useNavigationRail)
        assertEquals(FormFactor.Mobile, phone.formFactor)
        assertEquals(1, phone.chartColumns)
        assertEquals(2, phone.genreTileColumns)
        assertEquals(FoldPosture.Flat, phone.foldPosture)

        // Unfolded foldable portrait (Medium width: BottomNavBar + even 2-col grids)
        val foldablePortrait = computeWindowState(widthDp = 690, heightDp = 840)
        assertTrue(foldablePortrait.isWide)
        assertFalse(foldablePortrait.useNavigationRail)
        assertTrue(foldablePortrait.isFoldablePortraitWatch)
        assertEquals(FormFactor.Foldable, foldablePortrait.formFactor)
        assertEquals(2, foldablePortrait.chartColumns)
        assertEquals(2, foldablePortrait.genreTileColumns)
        assertFalse(foldablePortrait.isTabletop)

        // Foldable half-open Tabletop flex posture
        val tabletop = computeWindowState(
            widthDp = 690,
            heightDp = 840,
            isHalfOpened = true,
            isHorizontalHinge = true,
            hingeTopDp = 410f,
            hingeHeightDp = 20f
        )
        assertEquals(FoldPosture.Tabletop, tabletop.foldPosture)
        assertEquals(FormFactor.Foldable, tabletop.formFactor)
        assertTrue(tabletop.isTabletop)
        assertFalse(tabletop.isLandscapeTwoPaneWatch)

        // Foldable half-open Book posture
        val book = computeWindowState(
            widthDp = 840,
            heightDp = 690,
            isHalfOpened = true,
            isHorizontalHinge = false,
            hingeStartDp = 410f,
            hingeWidthDp = 20f
        )
        assertEquals(FoldPosture.Book, book.foldPosture)
        assertEquals(FormFactor.Foldable, book.formFactor)
        assertTrue(book.isBook)
        assertTrue(book.isLandscapeTwoPaneWatch)
        assertTrue(book.useNavigationRail)
        assertTrue(book.useSplitPane)
        assertEquals(0, book.chartColumns % 2)
        assertEquals(0, book.genreTileColumns % 2)

        // Tablet landscape
        val tablet = computeWindowState(widthDp = 1024, heightDp = 768)
        assertEquals(WidthClass.Expanded, tablet.widthClass)
        assertEquals(FormFactor.Tablet, tablet.formFactor)
        assertTrue(tablet.isTablet)
        assertTrue(tablet.isLandscape)
        assertTrue(tablet.useNavigationRail)
        assertTrue(tablet.useSidebarNavigation)
        assertFalse(tablet.useDesktopShell)
        assertEquals(2, tablet.chartColumns)
        assertEquals(4, tablet.genreTileColumns)

        // Desktop 3-pane studio workspace
        val desktop = computeWindowState(widthDp = 1440, heightDp = 900)
        assertEquals(FormFactor.Desktop, desktop.formFactor)
        assertTrue(desktop.isDesktop)
        assertTrue(desktop.useDesktopShell)
        assertTrue(desktop.useSidebarNavigation)
        assertTrue(desktop.useSplitPane)
        assertEquals(2, desktop.chartColumns)
        assertEquals(4, desktop.genreTileColumns)

        // Rotated compact phone landscape uses 2-pane player/studio split to avoid vertical clipping
        val compactLandscape = computeWindowState(widthDp = 560, heightDp = 360)
        assertTrue(compactLandscape.isCompact)
        assertTrue(compactLandscape.isLandscape)
        assertTrue(compactLandscape.isLandscapeTwoPaneWatch)
    }

    @Test
    fun colorPalettes_meetWcagAaContrastInLightAndDarkModes() {
        listOf(LightKVSunoPalette, DarkKVSunoPalette).forEach { palette ->
            assertTrue(
                "Primary label on bgPrimary >= 7:1",
                contrastRatio(palette.labelPrimary, palette.bgPrimary) >= 7.0
            )
            assertTrue(
                "Primary label on bgSecondary >= 7:1",
                contrastRatio(palette.labelPrimary, palette.bgSecondary) >= 7.0
            )
            assertTrue(
                "Secondary label on bgPrimary >= 4.5:1",
                contrastRatio(palette.labelSecondary, palette.bgPrimary) >= 4.5
            )
            assertTrue(
                "Secondary label on bgSecondary >= 4.5:1",
                contrastRatio(palette.labelSecondary, palette.bgSecondary) >= 4.5
            )
            assertTrue(
                "Accent on bgSecondary >= 4.5:1",
                contrastRatio(palette.accent, palette.bgSecondary) >= 4.5
            )
            assertTrue(
                "onAccent on accent >= 4.5:1",
                contrastRatio(palette.onAccent, palette.accent) >= 4.5
            )
        }
    }

    @Test
    fun directSunoClient_scoreAndOptimizePrompt_producesAllFivePillars() {
        val result = DirectSunoClient.scoreAndOptimizePrompt(
            promptText = "v-pop ballad, piano strings, emotional female vocals, spatial reverb",
            language = "vi"
        )
        assertTrue(result.score in 45..98)
        assertTrue(result.producerGrade in listOf("A+", "A", "B", "C"))
        assertEquals(5, result.pillars.size)
        assertTrue(result.pillars.containsKey("genre"))
        assertTrue(result.pillars.containsKey("mood"))
        assertTrue(result.pillars.containsKey("instruments"))
        assertTrue(result.pillars.containsKey("vocals"))
        assertTrue(result.pillars.containsKey("mixing"))
        assertTrue(result.optimizedPrompt.isNotBlank())
    }

    @Test
    fun directSunoClient_generateLyrics_buildsStructuredSections() {
        val vi = DirectSunoClient.generateLyrics(
            topic = "Đêm Hà Nội",
            genre = "Pop Ballad",
            mood = "Nostalgic",
            vocalType = "Female",
            structure = "Standard Pop",
            language = "vi"
        )
        assertTrue(vi.lyrics.contains("[INTRO]"))
        assertTrue(vi.lyrics.contains("[CHORUS]"))
        assertTrue(vi.lyrics.contains("Đêm Hà Nội"))

        val en = DirectSunoClient.generateLyrics(
            topic = "Midnight Neon",
            genre = "Synthwave",
            mood = "Epic",
            vocalType = "Female",
            structure = "Standard Pop",
            language = "en"
        )
        assertTrue(en.lyrics.contains("[CHORUS]"))
        assertTrue(en.lyrics.contains("Midnight Neon"))
    }

    @Test
    fun musicRepository_parseSunoLyrics_detectsHeadersAndLrcTimestamps() {
        val raw = """
            [INTRO]
            (Piano solo)
            [01:12.50] Walking through the emerald rain
            [CHORUS]
            Hold on to the music
        """.trimIndent()
        val parsed = MusicRepository.parseSunoLyrics(raw)
        assertEquals(5, parsed.size)
        assertTrue(parsed[0].isSectionHeader)
        assertEquals("[INTRO]", parsed[0].text)
        assertEquals(72.5, parsed[2].time, 0.05)
        assertEquals("Walking through the emerald rain", parsed[2].text)
        assertTrue(parsed[3].isSectionHeader)
        assertEquals("[CHORUS]", parsed[3].text)
    }

    @Test
    fun trackModel_parsesStyleTagsAndArtistHandle() {
        val track = Track(
            id = "abc-123",
            title = "Gió Đêm",
            artist = "Futures Call",
            handle = "futurescall",
            tags = "v-pop, ballad, piano | spatial reverb, v-pop"
        )
        assertEquals(listOf("v-pop", "ballad", "piano", "spatial reverb"), track.styleTagList)
        assertEquals("Futures Call • @futurescall", track.displayArtistHandle)
    }

    @Test
    fun updateChecker_comparesSemverTagsAccurately() {
        assertTrue(UpdateChecker.isNewer("v2.0.4", "2.0.3"))
        assertTrue(UpdateChecker.isNewer("2.1.0", "2.0.9"))
        assertFalse(UpdateChecker.isNewer("v2.0.3", "2.0.3"))
        assertFalse(UpdateChecker.isNewer("v2.0.2", "2.0.3"))
    }
}
