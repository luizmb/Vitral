package lu.ios.vitral

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import lu.ios.vitral.tokens.PanelSizes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the other components report, and what TalkBack finds. */
@RunWith(RobolectricTestRunner::class)
class ComponentTests {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var text by mutableStateOf("")
    private var number by mutableStateOf(5)
    private var on by mutableStateOf(false)
    private var count = 0

    private fun show(content: @Composable () -> Unit) = compose.setContent { VitralTheme(darkTheme = false) { content() } }
    private fun back() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun aButtonIsPressedOnlyWhenItCanBe() {
        var enabled by mutableStateOf(true)
        var loading by mutableStateOf(false)
        show { PrimaryButton({ count++ }, enabled = enabled, loading = loading, size = ButtonSize.Small) { Text("Save") } }
        compose.onNodeWithText("Save").assertHeightIsAtLeast(32.dp).performClick()
        loading = true
        compose.onNodeWithText("Save").performClick()
        loading = false
        enabled = false
        compose.onNodeWithText("Save").assertIsNotEnabled().performClick()
        compose.runOnIdle { assertEquals(1, count) }
    }

    @Test
    fun rowsAndLatchesAreToggles() {
        show {
            CheckboxRow(on, { on = it }) { Text("Track") }
        }
        compose.onNodeWithText("Track").assertIsOff().performClick().assertIsOn()
    }

    @Test
    fun aSegmentIsSelected() {
        var choice by mutableStateOf("Day")
        show { SegmentedControl(listOf("Day", "Week"), choice, { choice = it }) { Text(it) } }
        compose.onNodeWithText("Day").assertIsSelected()
        compose.onNodeWithText("Week").performClick().assertIsSelected()
    }

    @Test
    fun aJumpStepperStaysInItsRange() {
        show { JumpStepper(number, { number = it }, { "by $it" }, range = 1..12) }
        compose.onNodeWithContentDescription("by 10").performClick()
        compose.runOnIdle { assertEquals(12, number) }
        compose.onNodeWithContentDescription("by 1").assertIsNotEnabled()
        compose.onNodeWithContentDescription("by -1").performClick()
        compose.runOnIdle { assertEquals(11, number) }
    }

    @Test
    fun aSearchIsCleared() {
        text = "Highway"
        show { SearchField(text, { text = it }, "Search", "Clear") }
        compose.onNodeWithContentDescription("Clear").performClick()
        compose.runOnIdle { assertEquals("", text) }
        compose.onNodeWithContentDescription("Clear").assertDoesNotExist()
    }

    @Test
    fun aMenuFieldPicks() {
        var channels by mutableStateOf("Mono")
        show { MenuField(listOf("Mono", "Stereo"), channels, { channels = it }) { Text("Channels") } }
        compose.onNodeWithText("Channels").performClick()
        compose.onNodeWithText("Stereo").performClick()
        compose.runOnIdle { assertEquals("Stereo", channels) }
    }

    @Test
    fun aMessageIsSentOnlyWhenThereIsOne() {
        show { MessageComposer(text, { text = it }, { count++ }, "Ask", "Send") }
        compose.onNodeWithContentDescription("Send").assertIsNotEnabled()
        text = "Why?"
        compose.onNodeWithContentDescription("Send").performClick()
        compose.runOnIdle { assertEquals(1, count) }
    }

    @Test
    fun entriesAreAddedAndRemoved() {
        var entries by mutableStateOf(listOf("One", "Two"))
        show {
            EntryList(entries, { at -> entries = entries.filterIndexed { index, _ -> index != at } }, text, { text = it }, { entries = entries + text; text = "" }, "Another", "Add", { "Remove $it" })
        }
        compose.onNodeWithContentDescription("Remove One").performClick()
        text = "Three"
        compose.onNodeWithText("Add").performClick()
        compose.runOnIdle { assertEquals(listOf("Two", "Three"), entries) }
    }

    @Test
    fun aRowSwipedShowsItsActionsAndAMenuHasThemToo() {
        show { SwipeActions(listOf(RowAction("Delete", VitralIcons.Close, destructive = true) { count++ }), Modifier.width(360.dp).testTag("row")) { ListRow { Text("Lungs") } } }
        compose.onNodeWithTag("row").performTouchInput { down(centerRight - Offset(20f, 0f)); repeat(5) { moveBy(Offset(-40f, 0f)) }; up() }
        compose.onNodeWithText("Delete", useUnmergedTree = true).performClick()
        compose.runOnIdle { assertEquals(1, count) }
        compose.onNodeWithTag("row").performTouchInput { longClick() }
        compose.onAllNodesWithText("Delete", useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun aSwipeActionIsATalkBackAction() {
        show { SwipeActions(listOf(RowAction("Delete", VitralIcons.Close) { count++ }), Modifier.testTag("row")) { ListRow { Text("Lungs") } } }
        val actions = compose.onNodeWithTag("row").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnUiThread { actions.first { it.label == "Delete" }.action() }
        assertEquals(1, count)
    }

    @Test
    fun rowsAreReorderedByTheirHandle() {
        var rows by mutableStateOf(listOf("One", "Two", "Three"))
        show {
            val list = rememberLazyListState()
            val reorder = rememberReorderState(list) { from, to -> rows = rows.toMutableList().apply { val at = indexOf(to); add(at, removeAt(indexOf(from))) } }
            GlassList(state = list) { glassSection(rows, { it }) { row -> ListRow(trailing = { Text("=", Modifier.size(48.dp).testTag("move $row").reorderable(reorder, row)) }) { Text(row) } } }
        }
        compose.onNodeWithTag("move One", useUnmergedTree = true).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            repeat(12) { moveBy(Offset(0f, 20f)) }
            up()
        }
        compose.runOnIdle { assertTrue("$rows", rows.indexOf("One") > 0) }
    }

    @Test
    fun backClosesAnOverlayThatCanBeClosed() {
        on = true
        show { GlassOverlay(on, { on = false }, { Text("Solving") }) { Text("Behind") } }
        compose.onNodeWithText("Solving").assertExists()
        back()
        compose.onNodeWithText("Solving").assertDoesNotExist()
        assertEquals(false, on)
    }

    @Test
    fun aPageIsPickedByTalkBack() {
        show { PageIndicator(number, 8, { number = it }, { page, count -> "Page $page of $count" }) }
        compose.onNodeWithContentDescription("Page 6 of 8").performSemanticsAction(SemanticsActions.SetProgress) { it(6f) }
        compose.onNodeWithContentDescription("Page 7 of 8").assertExists()
    }

    private var sidebar by mutableStateOf(false)
    private var inspector by mutableStateOf(false)

    private fun showWorkspace(mode: WorkspaceMode?, exclusive: Boolean = false) = show {
        Workspace(
            "Close", Modifier.fillMaxSize(), mode, exclusive,
            start = WorkspacePanel(sidebar, { sidebar = it }, PanelSizes.Sidebar) { Text("Sidebar") },
            end = WorkspacePanel(inspector, { inspector = it }, PanelSizes.Inspector) { Text("Inspector") },
        ) { Text("Mode ${this.mode}") }
    }

    @Test
    fun aNarrowWorkspaceShowsOneSheetAndBackClosesIt() {
        showWorkspace(null)
        compose.onNodeWithText("Mode Sheet").assertExists()
        sidebar = true
        compose.onNodeWithText("Sidebar").assertExists()
        inspector = true
        compose.waitForIdle()
        assertEquals(listOf(false, true), listOf(sidebar, inspector))
        back()
        compose.waitForIdle()
        assertEquals(false, inspector)
        compose.onNodeWithText("Inspector").assertDoesNotExist()
    }

    @Test
    fun dockedPanelsStandTogetherAndLeaveBackAlone() {
        sidebar = true
        inspector = true
        showWorkspace(WorkspaceMode.Docked)
        compose.onNodeWithText("Sidebar").assertExists()
        compose.onNodeWithText("Inspector").assertExists()
        assertEquals(false, compose.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun exclusivePanelsCloseEachOther() {
        sidebar = true
        showWorkspace(WorkspaceMode.Docked, exclusive = true)
        inspector = true
        compose.waitForIdle()
        assertEquals(listOf(false, true), listOf(sidebar, inspector))
    }

    @Test
    fun aDockedPanelKeepsItsWidthBesideACutout() {
        var cutout by mutableStateOf(0.dp)
        show {
            Workspace(
                "Close",
                Modifier.requiredSize(1200.dp, 600.dp),
                mode = WorkspaceMode.Docked,
                start = WorkspacePanel(true, {}, PanelSizes.Sidebar) { Box(Modifier.fillMaxSize().testTag("panel")) },
                windowInsets = WindowInsets(left = cutout),
            ) { Box(Modifier.fillMaxSize().testTag("content")) }
        }
        val width = compose.onNodeWithTag("panel").getUnclippedBoundsInRoot().width
        val content = compose.onNodeWithTag("content").getUnclippedBoundsInRoot().left
        cutout = 48.dp
        compose.onNodeWithTag("panel").assertWidthIsEqualTo(width)
        assertEquals((content + 48.dp).value, compose.onNodeWithTag("content").getUnclippedBoundsInRoot().left.value, 1f)
    }
}
