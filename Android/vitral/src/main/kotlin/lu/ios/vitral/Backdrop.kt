package lu.ios.vitral

import android.content.res.Resources
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import lu.ios.vitral.tokens.VitralColors

/**
 * What a screen's glass stands in front of, edge to edge. Put it in a [GlassScene]'s `backdrop`.
 *
 * Every pattern is drawn once and kept, not loaded, and its irregularity comes from a fixed hash: the
 * same size always draws the same picture. It says nothing to TalkBack.
 */
@Composable
public fun Backdrop(style: BackdropStyle, modifier: Modifier = Modifier) {
    val colors = VitralTheme.colors
    val resources = LocalResources.current
    val scene = LocalSceneBehind.current
    val textures = remember(resources) { { texture: Texture, isDark: Boolean -> textureTile(resources, texture, isDark) } }
    var size by remember { mutableStateOf(IntSize.Zero) }

    if (scene != null && VitralTheme.glassEffects.supported == GlassEffects.Frosted) {
        val density = LocalDensity.current
        // A preview or a screenshot is of one moment, so there it can't come in later.
        val isPicture = LocalInspectionMode.current
        LaunchedEffect(scene, style, colors, size, density) {
            if (size.width > 0 && size.height > 0) {
                scene.frosted = withContext(if (isPicture) coroutineContext else Dispatchers.Default) { frostedBackdrop(style, colors, size, density, textures) }
            }
        }
        DisposableEffect(scene) { onDispose { scene.frosted = null } }
    }

    Spacer(
        modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .drawWithCache {
                val picture = obtainGraphicsLayer().apply {
                    // Kept as a picture, so glass moving over it doesn't draw the pattern again.
                    compositingStrategy = if (style is BackdropStyle.Grid) CompositingStrategy.Auto else CompositingStrategy.Offscreen
                    record { drawBackdrop(style, colors, textures) }
                }
                onDrawBehind { drawLayer(picture) }
            },
    )
}

/** How much smaller than the screen the frosted picture is: it's blurred, so nobody can tell. */
private const val FROST_SCALE = 8

/** The backdrop drawn small and blurred: what glass shows where a live blur can't be had. */
internal fun frostedBackdrop(
    style: BackdropStyle,
    colors: VitralColors,
    size: IntSize,
    density: Density,
    textures: (Texture, Boolean) -> ImageBitmap,
): ImageBitmap {
    val small = IntSize(max(size.width / FROST_SCALE, 1), max(size.height / FROST_SCALE, 1))
    val image = ImageBitmap(small.width, small.height)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), small.toSize()) {
        scale(small.width / size.width.toFloat(), small.height / size.height.toFloat(), Offset.Zero) {
            drawContext.size = size.toSize()
            drawBackdrop(style, colors, textures)
            drawContext.size = small.toSize()
        }
    }
    val pixels = IntArray(small.width * small.height)
    image.readPixels(pixels)
    val radius = max((10 * density.density / FROST_SCALE).roundToInt(), 1)
    val blurred = boxBlurred(boxBlurred(pixels, small.width, small.height, radius), small.width, small.height, radius)
    return Bitmap.createBitmap(blurred, small.width, small.height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** Each opaque pixel averaged with those within [radius], across and then down. */
internal fun boxBlurred(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray =
    averaged(averaged(pixels, width, height, radius), height, width, radius)

/** Averages along the rows and turns the picture a quarter over, so twice gives both ways. */
private fun averaged(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
    val out = IntArray(pixels.size)
    val count = radius * 2 + 1
    for (y in 0 until height) {
        var red = 0
        var green = 0
        var blue = 0
        fun add(x: Int, sign: Int) {
            val pixel = pixels[y * width + x.coerceIn(0, width - 1)]
            red += sign * (pixel shr 16 and 0xFF)
            green += sign * (pixel shr 8 and 0xFF)
            blue += sign * (pixel and 0xFF)
        }
        for (x in -radius..radius) add(x, 1)
        for (x in 0 until width) {
            out[x * height + y] = (0xFF shl 24) or (red / count shl 16) or (green / count shl 8) or (blue / count)
            add(x + radius + 1, 1)
            add(x - radius, -1)
        }
    }
    return out
}

/** The last few tiles decoded: a drawing asks for the same one again and again. */
private val tiles = LruCache<Int, ImageBitmap>(4)

internal fun textureTile(resources: Resources, texture: Texture, isDark: Boolean): ImageBitmap {
    val id = if (isDark) texture.dark else texture.light
    return tiles[id] ?: ImageBitmap.imageResource(resources, id).also { tiles.put(id, it) }
}
