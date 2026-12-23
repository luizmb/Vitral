package lu.ios.vitral.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The colour that marks what's active or chosen, in the shades components draw it with.
 *
 * @property base the accent itself.
 * @property top the top of a filled mark's gradient.
 * @property bottom the bottom of it.
 * @property glow the glow under a filled mark.
 */
@Immutable
public class Accent(
    public val base: Color,
    public val top: Color = base,
    public val bottom: Color = base,
    public val glow: Color = base.copy(alpha = 0.45f),
)

/** Vitral's blue: the accent unless the theme is given another. */
public val VitralColors.primaryAccent: Accent
    get() = Accent(accent, accentTop, accentBottom, accentGlow)

/**
 * The accent's warm opposite, for when two things must be told apart at a glance (two series,
 * before and after). Blue against coral stays apart for the common colour-vision deficiencies.
 */
public val VitralColors.counterAccents: Accent
    get() = Accent(counterAccent, counterAccentTop, counterAccentBottom, counterAccentGlow)
