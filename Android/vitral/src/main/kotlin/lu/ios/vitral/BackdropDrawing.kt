package lu.ios.vitral

import android.graphics.BlurMaskFilter
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import lu.ios.vitral.tokens.VitralColors
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// Every pattern is drawn in dp, on a canvas scaled to them, with the same numbers as the Swift
// library's, so both draw the same picture.

internal fun DrawScope.drawBackdrop(style: BackdropStyle, colors: VitralColors, textures: (Texture, Boolean) -> ImageBitmap) {
    val dp = size / density
    drawRect(colors.backdrop)
    scale(density, Offset.Zero) {
        when (style) {
            BackdropStyle.Plain -> Unit
            is BackdropStyle.Grid -> grid(dp, colors, Offset(style.origin.x.value, style.origin.y.value), max(style.spacing.value * style.scale, 1f))
            is BackdropStyle.Dots -> dots(dp, colors, max(style.spacing.value, 4f))
            is BackdropStyle.Guilloche -> guilloche(dp, style.color.takeIf { it.isSpecified } ?: colors.accent)
            BackdropStyle.Wood -> wood(dp, colors)
            BackdropStyle.BrushedMetal -> brushedMetal(dp, colors)
            BackdropStyle.Paper -> paper(dp, colors)
            is BackdropStyle.BusFloor -> busFloor(dp, colors, style.angle)
            is BackdropStyle.Mesh -> mesh(dp, style.colors)
            is BackdropStyle.Aurora -> aurora(dp, colors, style.colors ?: listOf(colors.washGreen, colors.washTeal, colors.washViolet))
            is BackdropStyle.Glow -> glow(dp, style.colors ?: listOf(colors.washViolet, colors.washPink, colors.accent, colors.washTeal))
            is BackdropStyle.Waves -> waves(dp, colors, style.color.takeIf { it.isSpecified } ?: colors.accent)
            is BackdropStyle.Laser -> laser(dp, colors, style.colors ?: listOf(colors.washTeal, colors.washGreen))
            is BackdropStyle.Contours -> contours(dp, colors, style.colors ?: listOf(colors.washTeal, colors.washGreen, colors.fixedCream, colors.washTeal))
            is BackdropStyle.Fractal -> fractal(dp, colors, style.colors ?: listOf(colors.washViolet, colors.washTeal, colors.washGreen, colors.washAmber))
            is BackdropStyle.Textured -> {
                drawRect(tiled(textures(style.texture, colors.isDark)), Offset.Zero, dp)
                if (!style.texture.followsAppearance) drawRect(colors.pictureDim, Offset.Zero, dp)
            }
            is BackdropStyle.Picture -> {
                if (style.tiled) drawRect(tiled(style.image), Offset.Zero, dp) else filling(style.image, dp)
                drawRect(colors.pictureDim, Offset.Zero, dp)
            }
        }
    }
}

/** A number in 0..<1 that looks random but is fixed by its inputs (SplitMix64's finaliser). */
internal fun scatter(index: Int, salt: Int = 0): Double {
    val seed = index.toLong().toULong() + salt.toLong().toULong() * 0x9E3779B97F4A7C15UL
    val first = (seed xor (seed shr 30)) * 0xBF58476D1CE4E5B9UL
    val second = (first xor (first shr 27)) * 0x94D049BB133111EBUL
    return ((second xor (second shr 31)) shr 11).toDouble() / 9_007_199_254_740_992.0
}

private fun Color.faded(by: Double): Color = copy(alpha = (alpha * by).toFloat().coerceIn(0f, 1f))
private fun Color.at(alpha: Double): Color = copy(alpha = alpha.toFloat().coerceIn(0f, 1f))

/** A picture repeated at [scale] of its pixels' size. */
internal fun tiled(image: ImageBitmap, scale: Float = TILE_SCALE): ShaderBrush = object : ShaderBrush() {
    override fun createShader(size: Size): Shader = ImageShader(image, TileMode.Repeated, TileMode.Repeated).apply {
        setLocalMatrix(android.graphics.Matrix().apply { setScale(scale, scale) })
    }
}

/** The textures are twice their size in dp. */
internal const val TILE_SCALE = 0.5f

private fun DrawScope.filling(image: ImageBitmap, dp: Size) {
    val scale = max(dp.width / image.width, dp.height / image.height)
    val seen = Size(dp.width / scale, dp.height / scale)
    drawImage(
        image,
        srcOffset = IntOffset(((image.width - seen.width) / 2).toInt(), ((image.height - seen.height) / 2).toInt()),
        srcSize = IntSize(seen.width.toInt(), seen.height.toInt()),
        dstSize = IntSize(ceil(dp.width).toInt(), ceil(dp.height).toInt()),
        filterQuality = FilterQuality.High,
    )
}

/** Fills [path] blurred [blur] dp, for soft light and shadow. */
private fun DrawScope.soft(path: Path, blur: Float, dy: Float = 0f, brush: Brush? = null, color: Color = Color.Black) {
    val paint = Paint()
    if (brush != null) brush.applyTo(size, paint, 1f) else paint.color = color
    // A mask filter's radius is 1.73 times the standard deviation the Swift numbers are.
    paint.nativePaint.maskFilter = BlurMaskFilter(blur * 1.73f, BlurMaskFilter.Blur.NORMAL)
    drawIntoCanvas {
        it.save()
        it.translate(0f, dy)
        it.drawPath(path, paint)
        it.restore()
    }
}

private inline fun curve(from: Double, to: Double, step: Double, y: (Double) -> Double): Path = Path().apply {
    var x = from
    moveTo(x.toFloat(), y(x).toFloat())
    while (x < to) {
        x += step
        lineTo(x.toFloat(), y(x).toFloat())
    }
}

/** Below 10 dp apart only the stronger lines are drawn, or a zoomed-out grid would be a grey wash. */
private fun DrawScope.grid(dp: Size, colors: VitralColors, origin: Offset, step: Float) {
    fun lines(start: Float, length: Float, draw: (Float, Color, Float) -> Unit) {
        for (index in floor(-start / step).toInt()..ceil((length - start) / step).toInt()) {
            val isMajor = index % 5 == 0
            if (isMajor || step >= 10) draw(start + index * step, if (isMajor) colors.gridLineMajor else colors.gridLine, if (isMajor) 1f else 0.5f)
        }
    }
    lines(origin.x, dp.width) { x, color, width -> drawLine(color, Offset(x, 0f), Offset(x, dp.height), width) }
    lines(origin.y, dp.height) { y, color, width -> drawLine(color, Offset(0f, y), Offset(dp.width, y), width) }
}

private fun DrawScope.dots(dp: Size, colors: VitralColors, spacing: Float) {
    val points = buildList {
        var x = spacing / 2
        while (x <= dp.width) {
            var y = spacing / 2
            while (y <= dp.height) {
                add(Offset(x, y))
                y += spacing
            }
            x += spacing
        }
    }
    drawPoints(points, PointMode.Points, colors.gridLineMajor, 2f, StrokeCap.Round)
}

private fun DrawScope.guilloche(dp: Size, color: Color) {
    val width = dp.width.toDouble()
    val height = dp.height.toDouble()
    for (band in listOf(0.3, 0.72)) {
        for (index in 0 until 28) {
            val phase = index * 0.22
            val path = curve(0.0, width, 4.0) { x ->
                height * band + sin(x / width * PI * 3 + phase) * height * 0.08 + sin(x / width * PI * 7 - phase * 2) * height * 0.025
            }
            drawPath(path, color.at(0.10 + 0.14 * scatter(index, (band * 100).toInt())), style = Stroke(0.7f))
        }
    }
}

private fun DrawScope.wood(dp: Size, colors: VitralColors) {
    drawRect(colors.woodBase, Offset.Zero, dp)
    for (row in 0..(dp.height / 3.5f).toInt()) {
        val y = row * 3.5
        val path = curve(0.0, dp.width.toDouble(), 6.0) { x ->
            y + sin(x / (60 + 80 * scatter(row, 1)) + scatter(row, 2) * 6) * 2.2 * scatter(row, 5)
        }
        drawPath(path, colors.woodGrain.faded(0.3 + 0.9 * scatter(row, 7)), style = Stroke((0.5 + scatter(row, 3)).toFloat()))
    }
    for (seam in 1..(dp.height / 140).toInt()) drawLine(colors.woodGrain, Offset(0f, seam * 140f), Offset(dp.width, seam * 140f), 1.2f)
}

private fun DrawScope.brushedMetal(dp: Size, colors: VitralColors) {
    drawRect(colors.metalBase, Offset.Zero, dp)
    drawRect(Brush.verticalGradient(listOf(colors.metalStreak, Color.Transparent, colors.metalShade), endY = dp.height), Offset.Zero, dp)
    for (row in 0..(dp.height / 1.5f).toInt()) {
        val start = (scatter(row, 11) * dp.width * 0.6).toFloat()
        val end = start + (dp.width * (0.3 + 0.7 * scatter(row, 13))).toFloat()
        drawLine(if (scatter(row, 17) > 0.5) colors.metalStreak else colors.metalShade, Offset(start, row * 1.5f), Offset(end, row * 1.5f), 0.5f)
    }
}

/** A fleck in each small cell, placed by the hash; a handful of sizes, so each is drawn in one go. */
private fun DrawScope.paper(dp: Size, colors: VitralColors) {
    val cell = 6.0
    val columns = (dp.width / cell).toInt() + 1
    (0 until columns * ((dp.height / cell).toInt() + 1)).groupBy { (scatter(it, 3) * 5).toInt() }.forEach { (step, flecks) ->
        val points = flecks.map { Offset(((it % columns + scatter(it, 1)) * cell).toFloat(), ((it / columns + scatter(it, 2)) * cell).toFloat()) }
        drawPoints(points, PointMode.Points, colors.paperFleck, 0.85f + step * 0.3f, StrokeCap.Round)
    }
}

private fun DrawScope.busFloor(dp: Size, colors: VitralColors, angle: Float) {
    drawRect(Brush.verticalGradient(listOf(colors.chromeMid, colors.chromeShadow), endY = dp.height), Offset.Zero, dp)
    val diagonal = hypot(dp.width, dp.height)
    val cover = if (angle == 0f) dp else Size(diagonal, diagonal)
    val stops = arrayOf(0f to colors.chromeHighlight, 0.45f to colors.chromeMid, 1f to colors.chromeShadow)
    withTransform({
        translate(dp.width / 2, dp.height / 2)
        rotate(angle, Offset.Zero)
        translate(-cover.width / 2, -cover.height / 2)
    }) {
        for (column in 0..(cover.width / 30).toInt()) for (row in 0..(cover.height / 30).toInt()) for (bar in 0 until 3) {
            val across = (column + row) % 2 == 0
            val at = if (across) Offset(column * 30f + 5, row * 30f + 5 + bar * 7.5f) else Offset(column * 30f + 5 + bar * 7.5f, row * 30f + 5)
            val area = if (across) Size(20f, 4.5f) else Size(4.5f, 20f)
            drawRoundRect(colors.chromeShadow, at + Offset(0.8f, 1.2f), area, CornerRadius(2.25f))
            // Lit across the bar's short side, whichever way it lies.
            val lit = if (across) Brush.verticalGradient(*stops, startY = at.y, endY = at.y + 4.5f) else Brush.horizontalGradient(*stops, startX = at.x, endX = at.x + 4.5f)
            drawRoundRect(lit, at, area, CornerRadius(2.25f))
        }
    }
    drawRect(
        Brush.linearGradient(
            0f to Color.Transparent,
            0.22f to colors.chromeHighlight.at(0.35),
            0.38f to Color.Transparent,
            0.6f to colors.chromeShadow.at(0.35),
            0.78f to colors.chromeHighlight.at(0.25),
            1f to Color.Transparent,
            start = Offset.Zero,
            end = Offset(dp.width, dp.height),
        ),
        Offset.Zero,
        dp,
        blendMode = BlendMode.Overlay,
    )
}

/** Android has no mesh gradient: a wide pool from each corner, gone by the middle, reads the same. */
private fun DrawScope.mesh(dp: Size, palette: List<Color>) {
    if (palette.isEmpty()) return
    listOf(Offset.Zero, Offset(dp.width, 0f), Offset(0f, dp.height), Offset(dp.width, dp.height)).forEachIndexed { index, corner ->
        val color = palette[index % palette.size]
        withTransform({ scale(1f, dp.height / dp.width, corner) }) {
            val radius = dp.width * 0.6f
            drawCircle(Brush.radialGradient(0f to color.at(0.3), 0.5f to color.at(0.13), 1f to color.at(0.0), center = corner, radius = radius), radius, corner)
        }
    }
}

private class Curtain(private val index: Int, private val count: Int, private val dp: Size) {
    private val phase = scatter(index, 61) * PI * 2

    /** Where the curtain's lower edge is at [x]. */
    fun edge(x: Double): Double = dp.height * (0.32 + 0.16 * index / max(count, 1)) +
        sin(x / dp.width * PI * (1.4 + scatter(index, 62)) + phase) * dp.height * 0.07 +
        (x / dp.width - 0.5) * dp.height * 0.12 * (if (index % 2 == 0) 1 else -1)

    /** How high the curtain rises above its edge at [x]. */
    fun height(x: Double): Double = dp.height * (0.10 + 0.08 * (1 + sin(x / dp.width * PI * 3 + phase * 2)) / 2)

    val band: Path = curve(0.0, dp.width.toDouble(), 8.0) { edge(it) - height(it) }.apply {
        var x = dp.width + 8.0
        while (x >= 0) {
            lineTo(x.toFloat(), edge(x).toFloat())
            x -= 8
        }
        close()
    }
}

/** Curtains of colour, brightest at their lower edge, with fine rays rising from it. */
private fun DrawScope.aurora(dp: Size, colors: VitralColors, palette: List<Color>) {
    val strength = if (colors.isDark) 1.0 else 1.25
    drawRect(Brush.verticalGradient(listOf(colors.skyTop, colors.skyHorizon), endY = dp.height), Offset.Zero, dp)
    for (index in 0 until 140) {
        val at = Offset((scatter(index, 31) * dp.width).toFloat(), (scatter(index, 32) * dp.height * 0.8).toFloat())
        drawCircle(colors.star.faded(0.3 + 0.7 * scatter(index, 34)), (0.3 + scatter(index, 33) * 0.8).toFloat(), at)
    }
    if (!colors.isDark) palette.forEachIndexed { index, color ->
        val left = dp.width * ((index - 0.3) / palette.size - 0.1 * scatter(index, 81))
        val top = dp.height * (0.62 + 0.18 * scatter(index, 82))
        val pool = Path().apply { addOval(Rect(Offset(left.toFloat(), top.toFloat()), Size((dp.width * (1.6 / palette.size + 0.2)).toFloat(), dp.height * 0.3f))) }
        soft(pool, 50f, color = color.at(0.45))
    }
    palette.forEachIndexed { index, color ->
        val curtain = Curtain(index, palette.size, dp)
        val bounds = curtain.band.getBounds()
        val light = listOf(color.at(0.0), color.at(0.55 * strength), color.at(min(1.0, 0.85 * strength)))
        soft(curtain.band, 26f, brush = Brush.verticalGradient(light, bounds.top, bounds.bottom))
        for (ray in 0..(dp.width / 3).toInt()) {
            val x = ray * 3.0
            val foot = curtain.edge(x)
            val top = foot - curtain.height(x) * (0.6 + 0.8 * scatter(ray, 40 + index))
            val glow = color.at((0.15 + 0.35 * scatter(ray, 50 + index)) * strength * 0.5)
            drawLine(Brush.verticalGradient(listOf(color.at(0.0), glow), top.toFloat(), foot.toFloat()), Offset(x.toFloat(), top.toFloat()), Offset(x.toFloat(), foot.toFloat()), 2.4f)
        }
    }
}

/** One pool per colour, round an ellipse inside the screen, each nudged off its place by the hash. */
private fun DrawScope.glow(dp: Size, palette: List<Color>) = palette.forEachIndexed { index, color ->
    val angle = (index + 0.4 * scatter(index, 24)) / palette.size * PI * 2 - PI * 0.7
    val centre = Offset((dp.width * (0.5 + 0.42 * cos(angle))).toFloat(), (dp.height * (0.5 + 0.4 * sin(angle))).toFloat())
    val radius = (max(dp.width, dp.height) * (0.28 + 0.12 * scatter(index, 23))).toFloat()
    drawCircle(Brush.radialGradient(listOf(color.at(0.7), color.at(0.25), color.at(0.0)), centre, radius), radius, centre)
}

private fun Path.closedBelow(dp: Size): Path = apply {
    lineTo(dp.width, dp.height)
    lineTo(0f, dp.height)
    close()
}

private fun DrawScope.waves(dp: Size, colors: VitralColors, color: Color) {
    val strength = if (colors.isDark) 0.55 else 1.0
    for (layer in 0 until 5) {
        val top = dp.height * (0.22 + 0.15 * layer)
        val crest = curve(0.0, dp.width.toDouble(), 6.0) { x ->
            top + sin(x / dp.width * PI * (1 + scatter(layer, 71)) + scatter(layer, 72) * PI * 2) * dp.height * 0.05
        }.closedBelow(dp)
        soft(crest, 7f, -3f, color = colors.chromeShadow.at(0.35 * (0.24 + 0.14 * layer) * strength))
        val fill = listOf(color.at((0.18 + 0.14 * layer) * strength), color.at((0.30 + 0.14 * layer) * strength))
        drawPath(crest, Brush.linearGradient(fill, Offset(0f, crest.getBounds().top), Offset(dp.width, dp.height)))
    }
}

/** At night the strands add up to light on a dark ground; by day they're fine ink on the backdrop. */
private fun DrawScope.laser(dp: Size, colors: VitralColors, palette: List<Color>) {
    val isNight = colors.isDark
    val blend = if (isNight) BlendMode.Plus else BlendMode.SrcOver
    if (isNight) drawRect(colors.fixedBlack, Offset.Zero, dp)
    if (palette.isEmpty()) return
    for (index in 0 until 170) {
        val strand = curve(-10.0, dp.width + 10.0, 6.0) { x ->
            val along = x / max(dp.width, 1f)
            dp.height * (0.22 + 0.34 * along) +
                sin(along * PI * 1.6 + 0.6) * dp.height * 0.07 +
                (scatter(index, 93) * 2 - 1) * dp.height * (0.1 + 0.06 * sin(along * PI * 2 + scatter(index, 94) * 3)) +
                sin(along * PI * (3 + 5 * scatter(index, 95)) + scatter(index, 96) * 6) * dp.height * 0.025 * scatter(index, 97)
        }
        val color = palette[index % palette.size]
        val ink = (if (isNight) 0.12 else 0.16) + (if (isNight) 0.26 else 0.24) * scatter(index, 91)
        drawPath(strand, color.at(ink), style = Stroke((0.4 + scatter(index, 92) * 1.1).toFloat()), blendMode = blend)
        // The glow round a few: wider and fainter strokes add up to a blur's falloff, for less.
        if (index % 5 == 0) for (width in listOf(4f, 9f, 15f)) drawPath(strand, color.at(if (isNight) 0.035 else 0.025), style = Stroke(width), blendMode = blend)
    }
}

private fun DrawScope.contours(dp: Size, colors: VitralColors, palette: List<Color>) {
    if (palette.isEmpty()) return
    fun toned(color: Color) = if (colors.isDark) lerp(color, Color.Black, 0.58f) else lerp(color, Color.White, 0.3f)
    val width = max(dp.width, 1f)
    fun hill(layer: Int, offset: Double) = curve(0.0, dp.width.toDouble(), 4.0) { x ->
        dp.height * (0.04 + 0.13 * layer) + offset * (1 + 0.6 * sin(x / width * PI * 2 + scatter(layer, 81) * 6)) +
            sin(x / width * PI * (1.2 + scatter(layer, 82)) + scatter(layer, 83) * 6) * dp.height * 0.07 +
            sin(x / width * PI * (2.6 + scatter(layer, 84) * 2) + scatter(layer, 85) * 6) * dp.height * 0.03
    }
    drawRect(toned(palette.first()), Offset.Zero, dp)
    for (layer in 0 until 7) {
        val color = toned(palette[layer % palette.size])
        val shape = hill(layer, 0.0).closedBelow(dp)
        soft(shape, 5f, -2f, color = Color.Black.copy(alpha = 0.28f))
        drawPath(shape, Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.2f)), Offset(0f, dp.height * (0.04f + 0.13f * layer)), Offset(dp.width, dp.height)))
        for (line in 1..16) drawPath(hill(layer, line * dp.height * 0.011), Color.White.copy(alpha = if (line % 2 == 0) 0.22f else 0.12f), style = Stroke(0.6f))
    }
}

/** A Julia set (c = −0.8 + 0.156i), computed small and drawn smoothed. */
private fun DrawScope.fractal(dp: Size, colors: VitralColors, palette: List<Color>) {
    val width = 240
    val height = (width * dp.height / max(dp.width, 1f)).toInt().coerceIn(1, width * 3)
    val ground = if (colors.isDark) Color.Black else Color.White
    val bands = palette.map { lerp(it, ground, if (colors.isDark) 0.58f else 0.38f) }.let { it + it.take(1) }
    val set = lerp(palette.firstOrNull() ?: Color.Black, ground, if (colors.isDark) 0.85f else 0.72f).toArgb()
    val pixels = IntArray(width * height) { index ->
        val x = (index % width / width.toDouble() - 0.5) * 3.2
        val y = (index / width / height.toDouble() - 0.5) * 3.2 * height / width
        escape(x, y)?.let { bands.along(it / 9 % 1).toArgb() } ?: set
    }
    val image = android.graphics.Bitmap.createBitmap(pixels, width, height, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
    drawImage(image, dstSize = IntSize(ceil(dp.width).toInt(), ceil(dp.height).toInt()), filterQuality = FilterQuality.High)
}

/** How many steps a point takes to escape, smoothed so the colours band softly; `null` if it never does. */
private fun escape(startX: Double, startY: Double): Double? {
    var x = startX
    var y = startY
    for (step in 0 until 64) {
        val size = x * x + y * y
        if (size > 4) return max(step + 1 - log2(ln(max(sqrt(size), 1.0001))), 0.0)
        val next = x * x - y * y - 0.8
        y = 2 * x * y + 0.156
        x = next
    }
    return null
}

private fun List<Color>.along(t: Double): Color {
    if (size < 2) return firstOrNull() ?: Color.Black
    val index = min((t * (size - 1)).toInt(), size - 2)
    return lerp(this[index], this[index + 1], (t * (size - 1) - index).toFloat())
}
