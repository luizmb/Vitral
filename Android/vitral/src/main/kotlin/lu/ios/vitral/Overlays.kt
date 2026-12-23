package lu.ios.vitral

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import lu.ios.vitral.tokens.Spacing

/** How much an overlay hides what's underneath, beyond its glass. */
@Immutable
public data class Obscuring(val blur: Dp = 0.dp, val dim: Float = 0f) {
    public companion object {
        /** The glass alone. */
        public val None: Obscuring = Obscuring()

        /** What's underneath recedes, still recognisable. */
        public val Soft: Obscuring = Obscuring(3.dp, 0.06f)

        /** Only shapes and colours remain. */
        public val Strong: Obscuring = Obscuring(14.dp, 0.12f)

        /** Darkened: the content on top stands alone. */
        public val Dark: Obscuring = Obscuring(4.dp, 0.5f)
    }
}

/**
 * [content], and while [visible] a layer of glass over all of it that takes no taps through, with
 * [overlay] on top.
 *
 * Unlike a `Dialog` it stays in the same window, so its glass blurs the real content. Back asks to
 * dismiss it, and on Android 14 and later it follows the back gesture before that. Whether it goes is
 * the app's: change [visible].
 *
 * @param onDismissRequest called on Back and on a tap outside the overlay's content; `null` when it
 *   can't be dismissed, and then Back is left to the screen.
 */
@Composable
public fun GlassOverlay(
    visible: Boolean,
    onDismissRequest: (() -> Unit)?,
    overlay: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    glass: Glass = GlassDefaults.scrim(),
    obscuring: Obscuring = Obscuring.None,
    content: @Composable BoxScope.() -> Unit,
) {
    val scene = rememberGlassSceneState()
    val back = remember { Animatable(0f) }
    val dismiss by rememberUpdatedState(onDismissRequest)
    BackProgress(visible && onDismissRequest != null, back) { dismiss?.invoke() }
    Box(modifier) {
        Box(if (visible) Modifier.glassSource(scene).clearAndSetSemantics { } else Modifier, content = content)
        AnimatedVisibility(visible, Modifier.matchParentSize(), fadeIn(), fadeOut()) {
            ProvideGlassScene(scene) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 1 - back.value * 0.3f }
                        .then(SurfaceElement(Finish(glass = glass), RectangleShape, kind = SurfaceKind.Plain, elevated = false, extraBlur = obscuring.blur))
                        .background(Color.Black.copy(alpha = obscuring.dim))
                        .pointerInput(Unit) { detectTapGestures { dismiss?.invoke() } },
                )
                Box(Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.ExtraLarge), alignment) {
                    Box(
                        Modifier.graphicsLayer {
                            val scale = 1 - back.value * 0.1f
                            scaleX = scale
                            scaleY = scale
                        }.semantics { isTraversalGroup = true },
                        content = overlay,
                    )
                }
            }
        }
    }
}

/** Follows the back gesture in [progress] (0..1), and calls [onBack] when it's made. */
@Composable
internal fun BackProgress(enabled: Boolean, progress: Animatable<Float, *>, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    PredictiveBackHandler(enabled) { events ->
        try {
            events.collect { progress.snapTo(it.progress) }
            onBack()
            scope.launch { progress.animateTo(0f) }
        } catch (cancelled: CancellationException) {
            scope.launch { progress.animateTo(0f) }
            throw cancelled
        }
    }
}

/**
 * A sheet that suits where it's shown: a bottom sheet in a [compact] width (a phone), a panel in the
 * middle otherwise (a tablet, a desktop window), where a bottom sheet would be a wide strip. Whether
 * the width is compact is the app's to say.
 *
 * Show it by calling it, and stop when [onDismissRequest] is called; both kinds follow Back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun AdaptiveSheet(onDismissRequest: () -> Unit, compact: Boolean, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    MaterialParts {
        if (compact) {
            ModalBottomSheet(onDismissRequest, modifier, shape = VitralTheme.shapes.sheet.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp))) {
                ProvideContent(VitralTheme.colors.ink, VitralTheme.typography.body) { content() }
            }
        } else {
            Dialog(onDismissRequest, DialogProperties(usePlatformDefaultWidth = false)) {
                Column(modifier.widthIn(max = 640.dp).heightIn(max = 760.dp).clip(VitralTheme.shapes.sheet).background(MaterialTheme.colorScheme.surface)) {
                    ProvideContent(VitralTheme.colors.ink, VitralTheme.typography.body) { content() }
                }
            }
        }
    }
}
