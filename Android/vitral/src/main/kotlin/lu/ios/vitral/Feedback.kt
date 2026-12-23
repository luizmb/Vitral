package lu.ios.vitral

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing

/** How a banner looks: a preset for each kind of message, or [Custom] with every part chosen. */
@Immutable
public sealed class BannerStyle(@param:DrawableRes internal val icon: Int?) {
    /** Something to know. */
    public data object Info : BannerStyle(VitralIcons.Info)

    /** Something that worked. */
    public data object Success : BannerStyle(VitralIcons.Success)

    /** Something to watch. */
    public data object Warning : BannerStyle(VitralIcons.Warning)

    /** Something that went wrong. */
    public data object Error : BannerStyle(VitralIcons.Error)

    /** Quiet: a note in ink, no colour of its own. */
    public data object Neutral : BannerStyle(VitralIcons.Info)
    public data class Custom(val foreground: Color, val background: Color, @param:DrawableRes val iconRes: Int?) : BannerStyle(iconRes)

    @Composable
    @ReadOnlyComposable
    internal fun foreground(): Color = VitralTheme.colors.let {
        when (this) {
            Info -> it.info
            Success -> it.success
            Warning -> it.warning
            Error -> it.danger
            Neutral -> it.inkMuted
            is Custom -> foreground
        }
    }

    @Composable
    @ReadOnlyComposable
    internal fun background(): Color = VitralTheme.colors.let {
        when (this) {
            Info -> it.infoSurface
            Success -> it.successSurface
            Warning -> it.warningSurface
            Error -> it.dangerSurface
            Neutral -> it.neutralSurface
            is Custom -> background
        }
    }
}

/** A message across the content. Anything to do about it goes in [trailing]. */
@Composable
public fun Banner(style: BannerStyle, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null, message: @Composable () -> Unit) {
    val shape = VitralTheme.shapes.medium
    Row(
        modifier.fillMaxWidth().clip(shape).background(style.background()).border(Sizes.Hairline, VitralTheme.colors.hairline, shape).heightIn(min = Sizes.HitTarget).padding(horizontal = Spacing.Large, vertical = Spacing.Small),
        Arrangement.spacedBy(Spacing.Small),
        Alignment.CenterVertically,
    ) {
        ProvideContent(style.foreground(), VitralTheme.typography.subtitle.copy(fontWeight = FontWeight.Medium)) {
            style.icon?.let { VitralIcon(it, null) }
            Box(Modifier.weight(1f)) { message() }
            trailing?.invoke()
        }
    }
}

/** The pictures Vitral ships for a screen with nothing to show. */
public enum class Illustration(@param:DrawableRes internal val image: Int) {
    Empty(R.drawable.vitral_illustration_empty),
    NoResults(R.drawable.vitral_illustration_no_results),
    Offline(R.drawable.vitral_illustration_offline),
    Error(R.drawable.vitral_illustration_error),
}

/** An [Illustration] at its natural size, or smaller to fit. */
@Composable
public fun IllustrationImage(illustration: Illustration, modifier: Modifier = Modifier) {
    Image(painterResource(illustration.image), null, modifier.sizeIn(maxWidth = 160.dp, maxHeight = 160.dp))
}

/**
 * What a screen or a column shows when there's nothing to show: a picture, a title, an optional message,
 * and anything to do about it. A blank space reads as broken; this says what's going on.
 *
 * @param artwork an illustration, or an icon where space is tighter.
 */
@Composable
public fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    artwork: @Composable () -> Unit = { IllustrationImage(Illustration.Empty) },
    actions: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Column(
        modifier.widthIn(max = 440.dp).padding(horizontal = Spacing.ExtraLarge),
        Arrangement.spacedBy(Spacing.Medium, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        ProvideContent(VitralTheme.colors.inkFaint, content = artwork)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
            Text(title, Modifier.semantics { heading() }, VitralTheme.colors.ink, style = VitralTheme.typography.title, textAlign = TextAlign.Center)
            if (message != null) Text(message, color = VitralTheme.colors.inkMuted, style = VitralTheme.typography.body, textAlign = TextAlign.Center)
        }
        actions?.invoke(this)
    }
}

/**
 * Something went wrong: what happened, in the reader's terms, and a way to try again when there is one
 * ([retryText] and [onRetry] together).
 */
@Composable
public fun ErrorState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    artwork: @Composable () -> Unit = { IllustrationImage(Illustration.Error) },
    retryText: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    EmptyState(title, modifier, message, artwork) {
        if (retryText != null && onRetry != null) {
            PrimaryButton(onRetry) {
                VitralIcon(VitralIcons.Retry, null)
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(retryText)
            }
        }
    }
}

/**
 * What the screen is waiting for, on frosted glass: a title, an optional detail, and a bar for
 * [progress] (0..1) or a spinner without one. Usually in a [GlassOverlay].
 *
 * For a job made of tasks, [overall] is the whole job and [progress] the task under way: the title sits
 * over the overall bar, the detail over a thinner one of its own.
 */
@Composable
public fun ProgressPanel(title: String, modifier: Modifier = Modifier, detail: String? = null, progress: (() -> Float)? = null, overall: (() -> Float)? = null) {
    val accent = VitralTheme.accent.base
    GlassPanel(modifier.widthIn(max = Sizes.FloatingPanel).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, Glass.Regular) {
        Column(Modifier.align(Alignment.CenterHorizontally), Arrangement.spacedBy(Spacing.Medium), Alignment.CenterHorizontally) {
            @Composable
            fun Title() = Text(title, style = VitralTheme.typography.bodyStrong, textAlign = TextAlign.Center)

            @Composable
            fun Detail() {
                if (detail != null) Text(detail, color = VitralTheme.colors.inkMuted, style = VitralTheme.typography.detail, textAlign = TextAlign.Center, maxLines = 2)
            }
            if (overall == null && progress == null) Spinner(Modifier.size(36.dp))
            Title()
            (overall ?: progress)?.let { Bar(it, accent, 4.dp) }
            Detail()
            if (overall != null && progress != null) Bar(progress, VitralTheme.colors.inkMuted, 2.dp)
        }
    }
}

@Composable
private fun Bar(progress: () -> Float, color: Color, thickness: Dp) {
    LinearProgressIndicator(progress, Modifier.fillMaxWidth().height(thickness), color, VitralTheme.colors.neutralSurface, StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {})
}
