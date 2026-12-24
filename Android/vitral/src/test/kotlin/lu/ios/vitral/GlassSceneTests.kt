package lu.ios.vitral

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a glass scene costs. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassSceneTests {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * A backdrop drawn again whenever it was drawn kept every still screen at full tilt: by itself, or through the glass
     * over it, which follows it.
     */
    // On Android 9 taking the picture draws everything again by itself, so there it would tell nothing.
    @Config(sdk = [36])
    @Test
    fun aSceneThatHoldsStillIsNotDrawnAgain() {
        val state = GlassSceneState()
        compose.setContent {
            VitralTheme(darkTheme = false) {
                GlassScene({ Backdrop(BackdropStyle.Grid()) }, Modifier.fillMaxSize(), state) { GlassPanel { Text("Still") } }
            }
        }
        // Each picture draws what asked to be drawn since the last one.
        fun drawings(): Int {
            compose.onRoot().captureToImage()
            return compose.runOnIdle { Snapshot.withoutReadObservation { state.drawings } }
        }
        repeat(2) { drawings() }
        val settled = drawings()
        assertTrue("the backdrop was drawn", settled > 0)
        repeat(3) { drawings() }
        assertEquals(settled, drawings())
    }
}
