package lu.ios.vitral.gallery

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import java.io.File
import lu.ios.vitral.Appearance
import lu.ios.vitral.VitralTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PagesTests {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Every component is on some page, so this draws them all, by day and by night. */
    @Test
    fun everyPageComesUp() {
        var dark by mutableStateOf(false)
        var page by mutableStateOf(GalleryPage.Colors)
        compose.mainClock.autoAdvance = false // spinners never rest
        compose.setContent { VitralTheme(dark) { key(page) { Gallery(Appearance.Light, {}, page, 0) } } }
        GalleryPage.entries.forEach {
            compose.runOnUiThread {
                page = it
                dark = !dark
            }
            compose.waitForIdle() // the change is announced before the clock moves on
            compose.mainClock.advanceTimeBy(500)
            compose.onNodeWithText(it.title).assertExists()
        }
    }

    @Test
    fun backGoesFromAPageToItsShelfAndHome() {
        compose.setContent { VitralTheme(false) { Gallery(Appearance.Light, {}, null, 0) } }
        compose.onNodeWithText("Tokens").performClick()
        compose.onNodeWithText("Corner radii").performClick()
        compose.onNodeWithText("ExtraSmall").assertExists()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Corner radii").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Vitral").assertExists()
    }

    /** A sample's code is found by its title, so a title that isn't in the source shows nothing. */
    @Test
    fun everySampleHasItsCode() {
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        val titles = File("src/main/kotlin/lu/ios/vitral/gallery/pages").walk().filter { it.extension == "kt" }
            .flatMap { Regex("""Sample\("([^"]+)"\)""").findAll(it.readText()).map { match -> match.groupValues[1] } }.toList()
        assertTrue(titles.size > 60)
        titles.forEach { title -> assertTrue(title, sampleCode(assets, title).sumOf { it.text.length } > 10) }
        assertTrue("two samples share a title", titles.size == titles.toSet().size)
    }
}
