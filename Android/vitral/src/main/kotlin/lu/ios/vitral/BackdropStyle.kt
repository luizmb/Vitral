package lu.ios.vitral

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * What sits under the glass. Glass shows what's behind it, so over a flat colour it reads flat; a
 * pattern or a glow gives it something to bend.
 *
 * Where a style takes colours, `null` or `Color.Unspecified` means the theme's own.
 */
@Immutable
public sealed interface BackdropStyle {
    /** The backdrop colour alone. */
    public data object Plain : BackdropStyle

    /**
     * Graph paper: a fine line every [spacing] and a stronger one every fifth. [origin] is where the
     * grid's (0, 0) lands and [scale] its zoom, so a canvas that pans and zooms can slide the paper
     * with it.
     */
    public data class Grid(val origin: DpOffset = DpOffset.Zero, val scale: Float = 1f, val spacing: Dp = 28.dp) : BackdropStyle

    /** A dot at every crossing of a grid. */
    public data class Dots(val spacing: Dp = 22.dp) : BackdropStyle

    /** Fine interlaced curves, the way banknotes are engraved. */
    public data class Guilloche(val color: Color = Color.Unspecified) : BackdropStyle

    /** Planks of wood, the grain running across. */
    public data object Wood : BackdropStyle

    /** A sheen from the top and fine streaks across. */
    public data object BrushedMetal : BackdropStyle

    /** The backdrop colour with a fine fleck. */
    public data object Paper : BackdropStyle

    /**
     * A bus floor in liquid chrome: three raised bars to a square, each square turned a quarter from
     * its neighbours. [angle] turns the tread, in degrees; the sheen across it stays where it is.
     */
    public data class BusFloor(val angle: Float = 0f) : BackdropStyle

    /** Soft colour fields, washed in from the corners. */
    public data class Mesh(val colors: List<Color>) : BackdropStyle

    /** Northern lights: curtains of colour over a sky, a pale dawn by day and starry at night. */
    public data class Aurora(val colors: List<Color>? = null) : BackdropStyle

    /** Large soft pools of colour overlapping on the backdrop. */
    public data class Glow(val colors: List<Color>? = null) : BackdropStyle

    /** Layered hills of one colour, deeper toward the bottom, each shadowing the one behind. */
    public data class Waves(val color: Color = Color.Unspecified) : BackdropStyle

    /** Light trails: thin strands flowing in a band, adding up to light where they cross. */
    public data class Laser(val colors: List<Color>? = null) : BackdropStyle

    /** Sculpted hills, each covered in fine lines following its curve. */
    public data class Contours(val colors: List<Color>? = null) : BackdropStyle

    /** A Julia set: a fractal's coastline, coloured through the palette. */
    public data class Fractal(val colors: List<Color>? = null) : BackdropStyle

    /** One of Vitral's textures, tiled. */
    public data class Textured(val texture: Texture) : BackdropStyle

    /**
     * A picture of the app's: [tiled] at its own size (a texture), or filling the space and cropped
     * (a photo).
     */
    public data class Picture(val image: ImageBitmap, val tiled: Boolean = false) : BackdropStyle
}

