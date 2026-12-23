package lu.ios.vitral.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn

/**
 * How big a workspace panel may be across: a side panel's width, a bottom panel's height. It opens
 * at [ideal], and a drag resizes it between [min] and [max].
 */
@Immutable
public data class PanelSize(val min: Dp, val ideal: Dp, val max: Dp) {
    /** [size] brought within the panel's limits. */
    public fun clamp(size: Dp): Dp = size.coerceIn(min, max)
}
