package lu.ios.vitral

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import lu.ios.vitral.tokens.VitralColors

/** What a surface is part of, which decides how its edge is drawn. */
internal enum class SurfaceKind {
    /** A panel: a fine rim. */
    Surface,

    /** Something to touch: a bright one. */
    Control,

    /** One piece of a larger surface (a list's row, a whole screen): no edge of its own. */
    Plain,
}

internal data class SurfaceElement(
    val finish: Finish,
    val shape: Shape,
    val kind: SurfaceKind,
    val elevated: Boolean,
    val extraBlur: Dp = 0.dp,
) : ModifierNodeElement<SurfaceNode>() {
    override fun create() = SurfaceNode(finish, shape, kind, elevated, extraBlur)

    override fun update(node: SurfaceNode) {
        node.finish = finish
        node.shape = shape
        node.kind = kind
        node.elevated = elevated
        node.extraBlur = extraBlur
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = if (kind == SurfaceKind.Control) "finish" else "glass"
        properties["finish"] = finish
        properties["shape"] = shape
        properties["elevated"] = elevated
    }
}

/**
 * Draws a finish under its content: a shadow round it, what's behind seen through the glass, the
 * tint, the fill, the sheen and the rim.
 */
internal class SurfaceNode(
    var finish: Finish,
    var shape: Shape,
    var kind: SurfaceKind,
    var elevated: Boolean,
    var extraBlur: Dp,
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode, CompositionLocalConsumerModifierNode {
    private var origin = Offset.Zero
    private var layer: GraphicsLayer? = null
    private var lens: Lens? = null
    private var cut: Cut? = null
    private var lastDrawing = -1

    override fun onDetach() {
        layer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        layer = null
        lens = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val position = coordinates.positionInWindow()
        if (position != origin) {
            origin = position
            if (finish.glass != null) invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        if (size.minDimension > 0) {
            val colors = currentValueOf(LocalVitralColors)
            val cut = cutFor(size, layoutDirection)
            val glass = finish.glass
            if (elevated) shadow(cut, colors)
            if (glass != null) glass(glass, cut, colors)
            finish.fill?.let { fill(it, cut, colors, if (glass == null) 1f else finish.amount) }
            sheen(cut, if (glass != null && finish.fill != null) finish.amount else 1f)
            if (glass != null && kind != SurfaceKind.Plain) rim(cut, colors)
        }
        drawContent()
    }

    private fun DrawScope.cutFor(size: Size, direction: LayoutDirection): Cut =
        cut?.takeIf { it.shape == shape && it.size == size && it.direction == direction && it.density == density }
            ?: Cut(shape, size, direction, density, shape.createOutline(size, direction, this)).also { cut = it }

    /** Only round the shape: under the glass it would show through and muddy it. */
    private fun DrawScope.shadow(cut: Cut, colors: VitralColors) {
        val paint = Paint().apply {
            nativePaint.setShadowLayer(12.dp.toPx(), 0f, 4.dp.toPx(), android.graphics.Color.argb(if (colors.isDark) 110 else 38, 0, 0, 0))
        }
        clipPath(cut.path, ClipOp.Difference) { drawIntoCanvas { it.drawPath(cut.path, paint) } }
    }

    private fun DrawScope.glass(glass: Glass, cut: Cut, colors: VitralColors) {
        val scene = currentValueOf(LocalGlassScene)
        val effects = currentValueOf(LocalGlassEffects).supported
        if (effects == GlassEffects.Solid && glass.variant != Glass.Variant.Sheer) {
            drawOutline(cut.outline, colors.backdrop.copy(alpha = 1f))
            drawOutline(cut.outline, colors.neutralSurface)
        } else if (glass.variant != Glass.Variant.Sheer) {
            if (scene != null) behind(scene, effects, glass, cut, colors)
            // Regular glass is milky; clear glass only a breath of it.
            val milk = if (colors.isDark) Color.Black else Color.White
            val strength = if (glass.variant == Glass.Variant.Regular) (if (colors.isDark) 0.30f else 0.42f) else 0.05f
            drawOutline(cut.outline, milk.copy(alpha = strength))
        }
        if (glass.tint.isSpecified) drawOutline(cut.outline, glass.tint)
        // Light falling on it from above.
        if (kind != SurfaceKind.Plain) drawOutline(
            cut.outline,
            Brush.verticalGradient(0f to Color.White.copy(alpha = if (colors.isDark) 0.09f else 0.14f), 1f to Color.Transparent, endY = min(size.height * 0.5f, 48.dp.toPx())),
        )
    }

    /** What the scene has behind this, blurred, and bent at the edge where it can be. */
    private fun DrawScope.behind(scene: GlassSceneState, effects: GlassEffects, glass: Glass, cut: Cut, colors: VitralColors) {
        val offset = origin - scene.origin
        // Scrolled out of the scene: it'll be drawn again as it comes back, since it follows its place.
        if (!Rect(offset, size).overlaps(Rect(Offset.Zero, scene.size.toSize()))) return
        val radius = ((if (glass.variant == Glass.Variant.Regular) 18.dp else 5.dp) + extraBlur).toPx()
        val frosted = scene.frosted
        when {
            effects <= GlassEffects.Blurred && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val drawing = scene.drawings
                // Drawn again over the same picture (it's the glass that moves): share one blur of it.
                val isStill = drawing == lastDrawing && extraBlur == 0.dp
                lastDrawing = drawing
                val shared = if (isStill) scene.blurred(radius, this, layoutDirection, requireGraphicsContext()) else null
                val corner = if (effects == GlassEffects.Refracted && kind != SurfaceKind.Plain) cut.corner else null
                if (shared != null && corner == null) {
                    clipPath(cut.path) { translate(-offset.x, -offset.y) { drawLayer(shared) } }
                    return
                }
                val source = shared ?: scene.layer?.takeIf { !it.isReleased } ?: return
                // Room round it, so the blur at the edge has something to take in.
                val pad = (radius * 2).roundToInt()
                val target = layer ?: requireGraphicsContext().createGraphicsLayer().also { layer = it }
                target.renderEffect = lensFor(size, if (shared == null) radius else 0f, pad, corner).effect
                target.record(IntSize(size.width.roundToInt() + pad * 2, size.height.roundToInt() + pad * 2)) {
                    translate(pad - offset.x, pad - offset.y) { drawLayer(source) }
                }
                clipPath(cut.path) { translate(-pad.toFloat(), -pad.toFloat()) { drawLayer(target) } }
            }

            frosted != null -> clipPath(cut.path) {
                drawImage(
                    frosted,
                    dstOffset = IntOffset(-offset.x.roundToInt(), -offset.y.roundToInt()),
                    dstSize = scene.size,
                    filterQuality = FilterQuality.Medium,
                )
            }

            // Content that can't be blurred here would show through sharp, and nothing on the glass be read.
            else -> drawOutline(cut.outline, colors.backdrop.copy(alpha = if (extraBlur > 0.dp) 0.75f else 0.92f))
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun lensFor(size: Size, blur: Float, pad: Int, corner: Float?): Lens =
        lens?.takeIf { it.size == size && it.blur == blur && it.corner == corner } ?: Lens(size, blur, corner, pad).also { lens = it }

    private fun DrawScope.fill(fill: Finish.Fill, cut: Cut, colors: VitralColors, alpha: Float) {
        when (fill) {
            is Finish.Fill.Solid -> drawOutline(cut.outline, fill.color, alpha)
            is Finish.Fill.Gradient -> if (fill.colors.isNotEmpty()) drawOutline(cut.outline, Brush.verticalGradient(fill.colors.atLeastTwo()), alpha)
            is Finish.Fill.Textured -> drawOutline(cut.outline, textureBrush(fill.texture, colors.isDark), alpha)
            Finish.Fill.Chrome -> {
                drawOutline(cut.outline, Brush.verticalGradient(listOf(colors.chromeHighlight, colors.chromeMid, colors.chromeShadow, colors.chromeMid)), alpha)
                edge(cut, Brush.verticalGradient(listOf(colors.chromeShadow, colors.chromeShadow)), 0.75.dp, alpha)
            }
            is Finish.Fill.Gel -> drawOutline(
                cut.outline,
                Brush.verticalGradient(listOf(lerp(fill.color, Color.Black, 0.18f), fill.color, lerp(fill.color, Color.White, 0.45f))),
                alpha,
            )
        }
        if (finish.glass == null && (fill is Finish.Fill.Solid || fill is Finish.Fill.Gradient || fill is Finish.Fill.Textured)) {
            edge(cut, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.Black.copy(alpha = 0.2f))), 0.75.dp, alpha)
        }
    }

    private fun DrawScope.textureBrush(texture: Texture, isDark: Boolean): Brush =
        tiled(textureTile(currentValueOf(LocalResources), texture, isDark), TILE_SCALE * density)

    private fun DrawScope.sheen(cut: Cut, alpha: Float) {
        val sheen = finish.sheen
        if (sheen == Finish.Sheen.None) return
        clipPath(cut.path) {
            if (sheen.glow > 0) {
                val glow = lerp(finish.tone, Color.White, 0.6f).copy(alpha = 0.85f * sheen.glow * alpha)
                drawRect(Brush.radialGradient(listOf(glow, glow.copy(alpha = 0f)), Offset(size.width / 2, size.height), max(size.width, size.height) * 0.6f))
            }
            if (sheen.gloss > 0) {
                val area = Size(size.width * 0.84f, size.height * 0.48f)
                drawRoundRect(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.9f * sheen.gloss * alpha), Color.White.copy(alpha = 0.08f * sheen.gloss * alpha)),
                        startY = size.height * 0.04f,
                        endY = size.height * 0.52f,
                    ),
                    Offset(size.width * 0.08f, size.height * 0.04f),
                    area,
                    CornerRadius(min(area.width, area.height) / 2),
                )
            }
        }
        if (sheen.rim > 0) {
            val dark = lerp(finish.tone, Color.Black, 0.4f).copy(alpha = sheen.rim * alpha)
            edge(cut, Brush.verticalGradient(listOf(dark, dark)), 0.8.dp, 1f)
        }
    }

    /** The bright edge glass has where light catches it: strong on a control, faint on a surface. */
    private fun DrawScope.rim(cut: Cut, colors: VitralColors) {
        val strength = if (kind == SurfaceKind.Control) 0.95f else if (colors.isDark) 0.32f else 0.75f
        edge(
            cut,
            Brush.verticalGradient(0f to Color.White.copy(alpha = strength), 0.5f to Color.White.copy(alpha = strength * 0.18f), 1f to Color.White.copy(alpha = strength * 0.4f)),
            if (kind == SurfaceKind.Control) 1.2.dp else 0.8.dp,
            1f,
        )
        // White on white says nothing: a hair of shade keeps the edge in light mode.
        if (!colors.isDark) edge(cut, Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.05f), Color.Black.copy(alpha = 0.10f))), 0.5.dp, 1f)
    }

    /** A line just inside the shape's edge. */
    private fun DrawScope.edge(cut: Cut, brush: Brush, width: Dp, alpha: Float) {
        clipPath(cut.path) { drawPath(cut.path, brush, alpha, Stroke(width.toPx() * 2)) }
    }
}

private fun List<Color>.atLeastTwo() = if (size < 2) this + this else this

/** A shape at a size, and the one corner radius the lens can follow (`null` when it can't). */
private class Cut(val shape: Shape, val size: Size, val direction: LayoutDirection, val density: Float, val outline: Outline) {
    val path = Path().apply { addOutline(outline) }
    val corner: Float? = when (outline) {
        is Outline.Rounded -> outline.roundRect.topLeftCornerRadius.x
        is Outline.Rectangle -> 0f
        is Outline.Generic -> null
    }
}

/** The effect that turns what's behind into what glass shows. */
@RequiresApi(Build.VERSION_CODES.S)
private class Lens(val size: Size, val blur: Float, val corner: Float?, pad: Int) {
    /** Blurs, then bends; only bends what's blurred already. */
    val effect = (if (blur > 0) RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP) else null).let { blurred ->
        if (corner != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) bent(blurred, pad.toFloat(), corner) else blurred
    }?.asComposeRenderEffect()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun bent(blurred: RenderEffect?, pad: Float, corner: Float): RenderEffect {
        val bevel = min(min(size.width, size.height) * 0.35f, 56f)
        val shader = RuntimeShader(LENS).apply {
            setFloatUniform("size", size.width, size.height)
            setFloatUniform("pad", pad)
            setFloatUniform("corner", corner)
            setFloatUniform("bevel", bevel)
            setFloatUniform("bend", bevel * 0.9f)
        }
        val bend = RenderEffect.createRuntimeShaderEffect(shader, "content")
        return if (blurred == null) bend else RenderEffect.createChainEffect(bend, blurred)
    }
}

/**
 * Bends what's behind near the edge, as the thick rounded edge of a piece of glass does: the closer
 * to it, the further in the picture is taken from.
 */
private const val LENS = """
uniform shader content;
uniform float2 size;
uniform float pad;
uniform float corner;
uniform float bevel;
uniform float bend;

float outside(float2 p) {
    float2 q = abs(p) - size * 0.5 + corner;
    return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - corner;
}

half4 main(float2 at) {
    float2 p = at - pad - size * 0.5;
    float depth = -outside(p);
    if (depth <= 0.0 || depth >= bevel) return content.eval(at);
    float2 slope = float2(
        outside(p + float2(1.0, 0.0)) - outside(p - float2(1.0, 0.0)),
        outside(p + float2(0.0, 1.0)) - outside(p - float2(0.0, 1.0)));
    float2 normal = slope / max(length(slope), 0.001);
    float near = 1.0 - depth / bevel;
    return content.eval(at - normal * bend * near * near * near);
}
"""
