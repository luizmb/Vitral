package lu.ios.vitral

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape

/**
 * Glass: how much of what's behind shows through, and an optional tint.
 *
 * Glass shows what a [GlassScene] draws behind it. Without a scene it is only its tint, rim and
 * sheen over whatever is there.
 */
@Immutable
public data class Glass(val variant: Variant = Variant.Regular, val tint: Color = Color.Unspecified) {
    /** How clear it is. */
    public enum class Variant {
        /** Frosted enough to read text on anything. */
        Regular,

        /** Mostly clear: for glass over pictures. */
        Clear,

        /**
         * Barely there: nothing behind it is blurred, only its tint and a sheen from above say it's
         * glass. For small pieces that must stay sharp, and the cheapest to draw: use it for many
         * pieces that move (the nodes of a canvas).
         */
        Sheer,
    }

    /** This glass tinted [color]; `Color.Unspecified` for none. */
    public fun tinted(color: Color): Glass = copy(tint = color)

    public companion object {
        public val Regular: Glass = Glass(Variant.Regular)
        public val Clear: Glass = Glass(Variant.Clear)
        public val Sheer: Glass = Glass(Variant.Sheer)
    }
}

/** Glass in the theme's colours. */
public object GlassDefaults {
    /**
     * Clear glass behind a veil of the backdrop's colour, [amount] strong: a dial between clear (0)
     * and nearly opaque (1). At the default the backdrop shows through and the text on it still reads.
     */
    @Composable
    @ReadOnlyComposable
    public fun veiled(amount: Float = 0.45f): Glass = Glass.Clear.tinted(VitralTheme.colors.veil.copy(alpha = amount.coerceIn(0f, 1f)))

    /** Lightly tinted with the accent: something active or chosen. */
    @Composable
    @ReadOnlyComposable
    public fun active(): Glass = Glass.Regular.tinted(VitralTheme.accent.base.copy(alpha = 0.18f))

    /** An overlay's glass, blurring and dimming what's behind it. */
    @Composable
    @ReadOnlyComposable
    public fun scrim(): Glass = Glass.Clear.tinted(VitralTheme.colors.scrim)
}

/** How much of the glass is drawn, from the most to the least. Each is also cheaper than the last. */
public enum class GlassEffects {
    /** Blurs what's behind and bends it at the edges. Needs Android 13; [Blurred] before that. */
    Refracted,

    /** Blurs what's behind, live. Needs Android 12; [Frosted] before that. */
    Blurred,

    /**
     * Blurs a [Backdrop] once and shows that picture, so it stays still but costs little. Behind
     * anything else, glass is clear.
     */
    Frosted,

    /** No glass: plain, opaque surfaces of the same shape. */
    Solid,
    ;

    /** What this device can draw of it. */
    internal val supported: GlassEffects
        get() = when {
            this == Refracted && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> Blurred.supported
            this == Blurred && Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> Frosted
            else -> this
        }

    public companion object {
        /** All that the device's version of Android can draw. */
        public val Best: GlassEffects get() = Refracted.supported
    }
}

/**
 * Makes this [glass], cut to [shape]. Its content isn't clipped; add `Modifier.clip` for that.
 *
 * @param elevated whether it casts a soft shadow on what's behind.
 */
public fun Modifier.glass(glass: Glass, shape: Shape, elevated: Boolean = false): Modifier =
    this then SurfaceElement(Finish(glass = glass), shape, kind = SurfaceKind.Surface, elevated = elevated)

/** Makes this [finish], cut to [shape]. Its content isn't clipped; add `Modifier.clip` for that. */
public fun Modifier.finish(finish: Finish, shape: Shape, elevated: Boolean = false): Modifier =
    this then SurfaceElement(finish, shape, kind = SurfaceKind.Control, elevated = elevated)
