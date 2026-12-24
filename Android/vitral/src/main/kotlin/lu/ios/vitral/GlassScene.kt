package lu.ios.vitral

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toIntSize

/**
 * A place with glass in it: [backdrop] behind, and [content] in front, whose glass shows, blurs and
 * bends the backdrop. Put one round a screen.
 *
 * Glass can only show what is in the backdrop, never other glass, so what scrolls under a bar goes
 * in the backdrop of the scene the bar is in (or takes [glassSource] by hand).
 */
@Composable
public fun GlassScene(
    backdrop: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    state: GlassSceneState = rememberGlassSceneState(),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier) {
        Box(Modifier.matchParentSize().glassSource(state)) {
            CompositionLocalProvider(LocalSceneBehind provides state) { backdrop() }
        }
        CompositionLocalProvider(LocalGlassScene provides state) { content() }
    }
}

/** What glass sees behind it. Shared by a [glassSource] and the glass over it. */
@Stable
public class GlassSceneState internal constructor() {
    internal var origin by mutableStateOf(Offset.Zero)
    internal var size by mutableStateOf(IntSize.Zero)

    /** What's behind, as it was last drawn; [drawings] counts the times, so glass follows. */
    internal var layer: GraphicsLayer? = null
    internal var drawings by mutableIntStateOf(0)

    /**
     * What's behind, blurred whole, once for each radius asked for: while it holds still, all the
     * glass over it shares these instead of blurring its own piece again on every frame.
     */
    private val blurred = mutableMapOf<Float, SharedBlur>()

    private class SharedBlur(val layer: GraphicsLayer) {
        var drawing = -1
    }

    @RequiresApi(Build.VERSION_CODES.S)
    internal fun blurred(radius: Float, density: Density, direction: LayoutDirection, context: GraphicsContext): GraphicsLayer? {
        val source = layer?.takeIf { !it.isReleased } ?: return null
        val shared = blurred.getOrPut(radius) { SharedBlur(context.createGraphicsLayer().apply { renderEffect = BlurEffect(radius, radius, TileMode.Clamp) }) }
        if (shared.drawing != drawings || shared.layer.size != size) {
            shared.layer.record(density, direction, size) { drawLayer(source) }
            shared.drawing = drawings
        }
        return shared.layer
    }

    internal fun release(context: GraphicsContext) {
        blurred.values.forEach { context.releaseGraphicsLayer(it.layer) }
        blurred.clear()
    }

    /** The backdrop blurred once, small, for where a live blur can't be had. */
    internal var frosted by mutableStateOf<ImageBitmap?>(null)
}

@Composable
public fun rememberGlassSceneState(): GlassSceneState = remember { GlassSceneState() }

/** Makes the glass drawn with [state] show this. For the usual case see [GlassScene]. */
// In a layer of its own: sharing one with the glass over it, each would have the other drawn again, for ever.
public fun Modifier.glassSource(state: GlassSceneState): Modifier = this.graphicsLayer() then GlassSourceElement(state)

/** Makes the glass in [content] show what [state] sees behind it. */
@Composable
public fun ProvideGlassScene(state: GlassSceneState, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalGlassScene provides state, content = content)
}

/** The scene glass here belongs to. */
internal val LocalGlassScene = compositionLocalOf<GlassSceneState?> { null }

/** The scene this is the backdrop of. */
internal val LocalSceneBehind = compositionLocalOf<GlassSceneState?> { null }

private data class GlassSourceElement(val state: GlassSceneState) : ModifierNodeElement<GlassSourceNode>() {
    override fun create() = GlassSourceNode(state)
    override fun update(node: GlassSourceNode) = node.update(state)
    override fun InspectorInfo.inspectableProperties() {
        name = "glassSource"
        properties["state"] = state
    }
}

private class GlassSourceNode(private var state: GlassSceneState) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    /** Counted here, not read back from the state: a drawing that reads what it writes asks for the next one, for ever. */
    private var drawings = 0

    override fun onAttach() {
        state.layer = requireGraphicsContext().createGraphicsLayer()
    }

    override fun onDetach() {
        state.release(requireGraphicsContext())
        state.layer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        state.layer = null
    }

    fun update(new: GlassSceneState) {
        if (new === state) return
        state.release(requireGraphicsContext())
        new.layer = state.layer
        state.layer = null
        state = new
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        state.origin = coordinates.positionInWindow()
        state.size = coordinates.size
    }

    override fun ContentDrawScope.draw() {
        val layer = state.layer ?: return drawContent()
        layer.record(size.toIntSize()) { this@draw.drawContent() }
        drawLayer(layer)
        drawings = (drawings + 1) and 0xFFFF
        state.drawings = drawings
    }
}
