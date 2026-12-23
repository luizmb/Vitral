package lu.ios.vitral.gallery

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureScreenRoboImage
import lu.ios.vitral.Appearance
import lu.ios.vitral.VitralTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Every Gallery page in light and dark, on Android 9 and 16, against the pictures in `screenshots/`.
 * The screen is taller than any phone's so that most of a page is on it.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1600dp-mdpi")
class ScreenshotTests(private val page: GalleryPage, private val dark: Boolean) {
    /** Edges of text and curves may differ by a shade between machines; a layout change moves far more. */
    private val options = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(
            imageComparator = SimpleImageComparator(maxDistance = 0.02f),
            changeThreshold = 0.001f,
        ),
    )

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun looksTheSame() {
        compose.mainClock.autoAdvance = false // spinners never rest: every picture is of the same moment
        compose.setContent {
            // Nothing is prepared in the background, to come in before or after the picture.
            CompositionLocalProvider(LocalInspectionMode provides true) {
                VitralTheme(dark) { Gallery(if (dark) Appearance.Dark else Appearance.Light, {}, page, 0) }
            }
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        captureScreenRoboImage("screenshots/${page.name}-${if (dark) "dark" else "light"}-${Build.VERSION.SDK_INT}.png", options)
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}, dark: {1}")
        fun pages(): List<Array<Any>> = GalleryPage.entries.flatMap { listOf(arrayOf(it, false), arrayOf(it, true)) }
    }
}
