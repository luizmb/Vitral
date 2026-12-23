package lu.ios.vitral

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing
import lu.ios.vitral.tokens.initialsOf
import lu.ios.vitral.tokens.stableColorFor

/**
 * A disc of colour with a fine ring, so light colours still show on light glass, and anything on it.
 * Says nothing to TalkBack: what it's beside does.
 */
@Composable
public fun Swatch(color: Color, modifier: Modifier = Modifier, diameter: Dp = Sizes.Swatch, content: (@Composable () -> Unit)? = null) {
    Disc(SolidColor(color), modifier, diameter, content)
}

@Composable
private fun Disc(fill: Brush, modifier: Modifier, diameter: Dp, content: (@Composable () -> Unit)?) {
    Box(modifier.size(diameter).clip(CircleShape).background(fill).border(1.dp, VitralTheme.colors.hairline, CircleShape).clearAndSetSemantics { }, Alignment.Center) {
        if (content != null) ProvideContent(VitralTheme.colors.onAccent, initialsStyle(diameter), content)
    }
}

/** Letters on a disc: a share of its size, not the text size's, or they'd spill over the edge. */
@Composable
private fun initialsStyle(diameter: Dp) = TextStyle(
    fontSize = with(LocalDensity.current) { (diameter * 0.38f).toSp() },
    fontWeight = FontWeight.Bold,
    shadow = Shadow(Color.Black.copy(alpha = 0.33f), blurRadius = 3f),
)

/** Where a swatch would be: a dashed circle. */
@Composable
public fun SwatchPlaceholder(modifier: Modifier = Modifier, diameter: Dp = Sizes.Swatch) {
    Spacer(modifier.size(diameter).dashedBorder(VitralTheme.colors.outline, CircleShape, 4.dp, 3.dp))
}

/**
 * Something on a disc of its own colour, at arm's length: a picture, a symbol, an emoji. The colour is
 * the identity, so it fills the disc rather than tinting the symbol.
 *
 * @param gradient a soft top-to-bottom gradient of the colour instead of a flat fill.
 */
@Composable
public fun Badge(modifier: Modifier = Modifier, color: Color = VitralTheme.accent.base, diameter: Dp = Sizes.Icon, gradient: Boolean = false, content: @Composable () -> Unit) {
    val fill = if (gradient) Brush.verticalGradient(listOf(lerp(color, Color.White, 0.18f), color)) else SolidColor(color)
    Disc(fill, modifier, diameter, content)
}

/**
 * A name's initials on a disc of its own colour, the same one every time, for things with no picture: a
 * band, a person, a project.
 */
@Composable
public fun Monogram(name: String, modifier: Modifier = Modifier, color: Color = VitralTheme.colors.stableColorFor(name), diameter: Dp = Sizes.Icon) {
    Swatch(color, modifier, diameter) { Text(initialsOf(name), maxLines = 1) }
}

/**
 * Discs overlapping like a fanned hand, the first on top. Past [maxShown], a count of the rest ("+3");
 * with none at all, a dashed circle.
 *
 * @param label something short on each disc: initials, a number.
 */
@Composable
public fun SwatchStack(colors: List<Color>, modifier: Modifier = Modifier, maxShown: Int = 5, diameter: Dp = Sizes.Swatch, label: ((Int) -> String)? = null) {
    val ground = VitralTheme.colors.backdrop
    Row(modifier.clearAndSetSemantics { }, Arrangement.spacedBy(-diameter / 3), Alignment.CenterVertically) {
        if (colors.isEmpty()) SwatchPlaceholder(diameter = diameter)
        colors.take(maxShown).forEachIndexed { index, color ->
            // A ring in the backdrop colour cuts each disc out of the one beneath.
            val cut = Modifier.zIndex((maxShown - index).toFloat()).drawBehind { drawCircle(ground, size.minDimension / 2 + 1.5.dp.toPx()) }
            Swatch(color, cut, diameter, label?.let { { Text(it(index), maxLines = 1) } })
        }
        if (colors.size > maxShown) {
            Text("+${colors.size - maxShown}", Modifier.padding(start = diameter / 3 + Spacing.ExtraSmall), VitralTheme.colors.inkMuted, style = VitralTheme.typography.detail)
        }
    }
}

/** Names as overlapping monograms, each in its own colour, the first on top. */
@Composable
public fun MonogramStack(names: List<String>, modifier: Modifier = Modifier, maxShown: Int = 3, diameter: Dp = Sizes.ControlMedium) {
    val colors = VitralTheme.colors
    SwatchStack(names.map { colors.stableColorFor(it) }, modifier, maxShown, diameter) { initialsOf(names[it]) }
}
