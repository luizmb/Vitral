package lu.ios.vitral

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified

/**
 * What a control's face is made of (a button, a thumb, a cap), in three layers from the bottom up:
 * [glass], or none; a [fill], [amount] of which shows on glass; and a [sheen] of light over both.
 *
 * ```
 * Finish.glass()                                       // clear glass
 * Finish.solid(color)                                  // a flat colour
 * Finish.aqua(color)                                   // a drop of gel
 * Finish.aqua(color).onGlass(amount = 0.2f)            // clear glass with a hint of it
 * Finish.glass().withSheen(gloss = 0.2f, glow = 0.2f)  // clear glass, lightly glossed
 * ```
 */
@Immutable
public data class Finish(
    val glass: Glass? = null,
    val fill: Fill? = null,
    val amount: Float = 1f,
    val sheen: Sheen = Sheen.None,
) {
    /** What colours a finish. */
    public sealed interface Fill {
        public data class Solid(val color: Color) : Fill

        /** Top to bottom. */
        public data class Gradient(val colors: List<Color>) : Fill
        public data class Textured(val texture: Texture) : Fill

        /** Polished metal. */
        public data object Chrome : Fill

        /** A gel's body: the colour, darker at the top and lighter at the bottom. */
        public data class Gel(val color: Color) : Fill
    }

    /**
     * Light over a finish, each part 0 (none) to 1.
     *
     * @property gloss a white sheen over the top half, inset from the sides.
     * @property glow light gathering at the bottom, in the finish's own colour.
     * @property rim a darker edge, as a gel's.
     */
    @Immutable
    public data class Sheen(val gloss: Float = 0f, val glow: Float = 0f, val rim: Float = 0f) {
        public companion object {
            public val None: Sheen = Sheen()

            /** All three, [strength] strong. */
            public fun aqua(strength: Float = 1f): Sheen = Sheen(strength, strength, strength)
        }
    }

    /** This finish's fill over [glass], [amount] of it showing. */
    public fun onGlass(glass: Glass = this.glass ?: Glass.Clear, amount: Float): Finish = copy(glass = glass, amount = amount.coerceIn(0f, 1f))

    /** This finish with [sheen] on top. */
    public fun withSheen(sheen: Sheen): Finish = copy(sheen = sheen)

    /** This finish with light on top, each part as strong as given. */
    public fun withSheen(gloss: Float = 0f, glow: Float = 0f, rim: Float = 0f): Finish = copy(sheen = Sheen(gloss, glow, rim))

    /** Its glass tinted [color] if it has no tint of its own: how a main action stands out. */
    internal fun tintingGlass(color: Color): Finish = if (glass != null && !glass.tint.isSpecified) copy(glass = glass.tinted(color)) else this

    /** Whether it reads as a colour, so text on it takes the light ink. */
    internal val isColored: Boolean
        get() = when (fill) {
            is Fill.Solid, is Fill.Gradient, is Fill.Gel -> glass == null || amount >= 0.5f
            is Fill.Textured, Fill.Chrome -> false
            null -> glass?.tint?.let { it.isSpecified && it.alpha >= 0.4f } ?: false
        }

    /** The colour light picks up passing through it, for the glow. */
    internal val tone: Color
        get() = when (fill) {
            is Fill.Solid -> fill.color
            is Fill.Gel -> fill.color
            is Fill.Gradient -> fill.colors.lastOrNull() ?: Color.White
            is Fill.Textured, Fill.Chrome -> Color.White
            null -> glass?.tint?.takeIf { it.isSpecified }?.copy(alpha = 1f) ?: Color.White
        }

    public companion object {
        /** Polished chrome. */
        public val Chrome: Finish = Finish(fill = Fill.Chrome)

        public fun glass(glass: Glass = Glass.Clear): Finish = Finish(glass = glass)

        public fun solid(color: Color): Finish = Finish(fill = Fill.Solid(color))

        /** Top to bottom. */
        public fun gradient(colors: List<Color>): Finish = Finish(fill = Fill.Gradient(colors))

        public fun texture(texture: Texture): Finish = Finish(fill = Fill.Textured(texture))

        /** A drop of gel in [color], glossy and glowing. */
        public fun aqua(color: Color): Finish = Finish(fill = Fill.Gel(color), sheen = Sheen.aqua())
    }
}
