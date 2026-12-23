package lu.ios.vitral.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ColorsTest {
    private val light = lightVitralColors()
    private val dark = darkVitralColors()

    @Test
    fun `ink changes with the appearance, or text would vanish in one of them`() {
        listOf<(VitralColors) -> Color>({ it.ink }, { it.inkMuted }, { it.inkFaint }, { it.backdrop }).forEach { assertNotEquals(it(light), it(dark)) }
    }

    @Test
    fun `fixed colours are the same in light and dark`() {
        listOf<(VitralColors) -> Color>({ it.fixedBlack }, { it.fixedWhite }, { it.fixedCream }, { it.fixedGold }, { it.fixedSilver }).forEach { assertEquals(it(light), it(dark)) }
    }

    @Test
    fun `copy changes only what it is given`() {
        val changed = light.copy(accent = Color.Red)
        assertEquals(Color.Red, changed.accent)
        assertEquals(light.ink, changed.ink)
        assertEquals(light.tints, changed.tints)
    }

    @Test
    fun `a code role the theme doesn't set is drawn plain`() {
        assertEquals(Color.Green, SyntaxTheme(Color.Black, mapOf(CodeRole.Plain to Color.Green))[CodeRole.Keyword])
    }

    @Test
    fun `a panel stays within its limits`() {
        assertEquals(220.dp, PanelSizes.Sidebar.clamp(10.dp))
        assertEquals(300.dp, PanelSizes.Sidebar.clamp(300.dp))
        assertEquals(380.dp, PanelSizes.Sidebar.clamp(900.dp))
    }
}
