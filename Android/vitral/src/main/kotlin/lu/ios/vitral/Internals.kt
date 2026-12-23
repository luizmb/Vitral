package lu.ios.vitral

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import lu.ios.vitral.tokens.Sizes

/** How much of a disabled control still shows. */
internal const val DISABLED: Float = 0.45f

/** Takes at least a finger's room, its content centred, without drawing any bigger. */
internal fun Modifier.touchTarget(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val least = Sizes.HitTarget.roundToPx()
    val width = max(placeable.width, min(least, constraints.maxWidth))
    val height = max(placeable.height, min(least, constraints.maxHeight))
    layout(width, height) { placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2) }
}

@Composable
internal fun Spinner(modifier: Modifier = Modifier, color: Color = VitralTheme.accent.base) {
    CircularProgressIndicator(modifier, color, strokeWidth = 2.dp, trackColor = Color.Transparent)
}

/** One of Vitral's icons, in the content colour. */
@Composable
internal fun VitralIcon(@DrawableRes icon: Int, contentDescription: String?, modifier: Modifier = Modifier, size: Dp = 20.dp, tint: Color = LocalContentColor.current) {
    Icon(painterResource(icon), contentDescription, modifier.size(size), tint)
}

/** A dashed line just inside [shape]. */
internal fun Modifier.dashedBorder(color: Color, shape: Shape, dash: Dp = 6.dp, gap: Dp = 4.dp): Modifier = drawWithCache {
    val width = 1.5.dp.toPx()
    val inner = Size(size.width - width, size.height - width)
    val outline = shape.createOutline(inner, layoutDirection, this)
    val stroke = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), gap.toPx())))
    onDrawBehind { translate(width / 2, width / 2) { drawOutline(outline, color, style = stroke) } }
}
