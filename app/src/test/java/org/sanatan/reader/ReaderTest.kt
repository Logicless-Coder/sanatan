package org.sanatan.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.sanatan.reader.data.Progress
import org.sanatan.reader.data.ReaderSettings
import org.sanatan.reader.data.ReaderTheme
import org.sanatan.reader.data.ReadingMode
import java.io.File

/**
 * Runs the real app on the JVM and checks how reading behaves.
 * With -Pscreenshots it also saves pictures of each screen to app/build/screenshots.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class ReaderTest {
    @get:Rule val rule = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private val app get() = ApplicationProvider.getApplicationContext<SanatanApp>().deps

    @Before fun launch() {  scenario = ActivityScenario.launch(MainActivity::class.java); waitFor("Bhagavad Gita") }
    @After fun close() { scenario.close() }

    private fun waitFor(text: String) = rule.waitUntil(20_000) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun set(s: ReaderSettings) { rule.waitUntil(5000) { app.settings.value != null }; app.update { s }; rule.waitForIdle() }
    private fun saved(id: String): String? = runBlocking { app.prefs.progress.first()[id]?.verseId }
    private fun waitSaved(id: String, verse: String) = rule.waitUntil("saved place is $verse, was ${saved(id)}", 8000) { Thread.sleep(50); saved(id) == verse }

    private fun open(title: String, at: Int = 0, s: ReaderSettings = ReaderSettings()) {
        val id = title.substringBefore(' ').lowercase().let { if (it == "bhagavad") "bhagavad-gita" else "$it-upanishad" }
        runBlocking { app.prefs.saveProgress(id, Progress(at, 700, "?", 1)) }
        set(s)
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(title)); rule.onAllNodesWithText(title).onFirst().performClick()
        rule.waitUntil(20_000) { rule.onAllNodes(hasContentDescription("Text and theme")).fetchSemanticsNodes().isNotEmpty() && rule.onAllNodes(hasContentDescription("Back to library")).fetchSemanticsNodes().isNotEmpty() }
        settle()
    }

    /** Lets work on background threads (page layout, saving) reach the screen. */
    private fun settle() { repeat(20) { Thread.sleep(60); rule.waitForIdle() } }

    private fun shot(name: String) {
        val dir = System.getProperty("sanatan.screenshots").orEmpty().ifEmpty { return }
        settle()
        scenario.onActivity { a ->
            val global = Class.forName("android.view.WindowManagerGlobal")
            val instance = global.getMethod("getInstance").invoke(null)
            @Suppress("UNCHECKED_CAST")
            val views = global.getDeclaredField("mViews").apply { isAccessible = true }.get(instance) as List<View>
            val base = a.window.decorView
            val b = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
            val c = Canvas(b)
            views.forEach { v ->
                if (v !== base) c.drawColor(0x52000000)
                val at = IntArray(2).also(v::getLocationOnScreen)
                c.save(); c.translate(at[0].toFloat(), at[1].toFloat()); v.draw(c); c.restore()
            }
            File(dir).mkdirs()
            File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun tap(x: Float, y: Float) { rule.onRoot().performTouchInput { click(Offset(width * x, height * y)) }; settle() }

    @Test fun library() {
        runBlocking { app.prefs.saveProgress("bhagavad-gita", Progress(93, 700, "2.47", 1)) }
        waitFor("Continue Bhagavad Gita 2.47")
        shot("library")
        set(ReaderSettings(theme = ReaderTheme.Nila)); shot("library-indigo")
        rule.onNodeWithContentDescription("About Katha Upanishad").performClick(); shot("about")
    }

    @Test fun scrollKeepsPlace() {
        open("Bhagavad Gita", 93)
        shot("scroll")
        rule.onRoot().performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.2f, durationMillis = 600) }
        settle()
        rule.waitUntil("still at 2.47", 8000) { settle(); saved("bhagavad-gita") != "2.47" }
        shot("scroll-reading")
    }

    @Test fun translationsUnderVerse() {
        open("Bhagavad Gita", 46, ReaderSettings(showEnglish = true))
        shot("scroll-en")
        set(ReaderSettings(showEnglish = true, showRoman = true, theme = ReaderTheme.Nila)); tap(0.5f, 0.5f); shot("scroll-all-indigo")
    }

    /** Re-flowing pages after a change of type must not move the reader, however often it happens. */
    @Test fun pagesKeepPlaceWhenTextChanges() {
        val base = ReaderSettings(mode = ReadingMode.Pages)
        open("Bhagavad Gita", 95, base)
        shot("pages")
        for (size in listOf(30f, 18f, 27f, 23f)) { set(base.copy(fontSize = size)); settle() }
        waitSaved("bhagavad-gita", "2.49")
        tap(0.95f, 0.5f)
        rule.waitUntil(5000) { Thread.sleep(50); saved("bhagavad-gita") != "2.49" }
        shot("pages-next")
        set(base.copy(showEnglish = true)); shot("pages-en")
    }

    /** Page mode shows the open chapter before the rest is laid out; a jump beyond it must still arrive. */
    @Test fun jumpWhilePagesAreLaidOut() {
        open("Bhagavad Gita", 95, ReaderSettings())
        rule.onNodeWithContentDescription("Contents and bookmarks").performClick(); settle()
        rule.onNodeWithText("कर्मयोगः").performScrollTo().performClick(); settle()
        app.update { it.copy(mode = ReadingMode.Pages) }
        rule.onNodeWithContentDescription("Verse 3.20").performScrollTo().performClick()
        settle()
        waitSaved("bhagavad-gita", "3.20")
        shot("pages-jump")
    }

    /** A jump from the contents used to replay when the mode changed, throwing the reader back. */
    @Test fun jumpDoesNotReplayOnModeChange() {
        open("Bhagavad Gita", 0, ReaderSettings(mode = ReadingMode.Verse))
        rule.onNodeWithContentDescription("Contents and bookmarks").performClick(); settle()
        shot("contents")
        rule.onNodeWithText("कर्मयोगः").performScrollTo().performClick(); settle()
        rule.onNodeWithContentDescription("Verse 3.5").performScrollTo().performClick()
        waitSaved("bhagavad-gita", "3.5")
        repeat(2) { tap(0.95f, 0.5f) }
        waitSaved("bhagavad-gita", "3.7")
        shot("verse")
        set(ReaderSettings(mode = ReadingMode.Scroll)); settle()
        set(ReaderSettings(mode = ReadingMode.Verse)); settle()
        waitSaved("bhagavad-gita", "3.7")
    }

    @Test fun bookmarkFromLongPress() {
        open("Katha Upanishad", 0, ReaderSettings(mode = ReadingMode.Verse, showEnglish = true))
        shot("katha")
        rule.onRoot().performTouchInput { longClick(center) }; settle()
        shot("verse-sheet")
        rule.onNodeWithText("Bookmark").performClick()
        rule.waitUntil(5000) { runBlocking { app.prefs.bookmarks("katha-upanishad").first() } == setOf("1.1.1") }
    }

    @Test fun settingsPanel() {
        open("Bhagavad Gita", 93)
        rule.onNodeWithContentDescription("Text and theme").performClick(); shot("settings")
        set(ReaderSettings(theme = ReaderTheme.Sepia, fontSize = 32f)); shot("settings-large"); set(ReaderSettings(letterSpacing = 0.12f)); shot("spacing")
    }

    @Test fun scriptures() {
        open("Mandukya Upanishad", 0, ReaderSettings(theme = ReaderTheme.Dark)); shot("mandukya")
        rule.onNodeWithContentDescription("Back to library").performClick(); settle()
        open("Kena Upanishad", 14, ReaderSettings(mode = ReadingMode.Pages, showEnglish = true, theme = ReaderTheme.Sepia)); shot("kena")
    }

    @Test @Config(qualifiers = "w891dp-h411dp-land-420dpi") fun landscape() {
        shot("land-library")
        open("Bhagavad Gita", 93, ReaderSettings(mode = ReadingMode.Verse, showEnglish = true)); shot("land-verse-bars")
        tap(0.5f, 0.5f); shot("land-verse")
        set(ReaderSettings(mode = ReadingMode.Pages, showEnglish = true, showRoman = true)); shot("land-pages")
        tap(0.5f, 0.5f)
        rule.onNodeWithContentDescription("Text and theme").performClick(); shot("land-settings")
    }

    @Test @Config(qualifiers = "w320dp-h568dp-320dpi") fun smallPhone() {
        shot("small-library")
        open("Bhagavad Gita", 93, ReaderSettings()); shot("small-scroll")
        set(ReaderSettings(showEnglish = true, centered = true)); tap(0.5f, 0.5f); shot("small-centered")
    }
}
