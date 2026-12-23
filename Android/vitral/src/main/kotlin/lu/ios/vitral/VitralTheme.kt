package lu.ios.vitral

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import lu.ios.vitral.tokens.Accent
import lu.ios.vitral.tokens.Radii
import lu.ios.vitral.tokens.VitralColors
import lu.ios.vitral.tokens.VitralTypography
import lu.ios.vitral.tokens.darkVitralColors
import lu.ios.vitral.tokens.lightVitralColors
import lu.ios.vitral.tokens.primaryAccent

/**
 * Vitral's theme: what every component under it is drawn with. It sits happily inside or around a
 * `MaterialTheme`; neither changes the other.
 *
 * ```
 * VitralTheme {
 *     GlassScene(backdrop = { Backdrop(BackdropStyle.Aurora()) }) {
 *         PrimaryButton(onClick = save) { Text("Save") }
 *     }
 * }
 * ```
 *
 * @param darkTheme whether to draw in the dark. Follows the system unless the app says otherwise;
 *   an app that keeps its appearance in its own state passes it here, and nothing below asks the
 *   system again.
 * @param colors the palette. Start from [lightVitralColors] or [darkVitralColors] and `copy` it.
 * @param accent what active and chosen things are marked with. Change it for part of a screen with
 *   [ProvideAccent].
 * @param surfaceGlass the glass of every surface that isn't given its own: lightly veiled when `null`.
 * @param controlFinish what buttons and thumbs are made of when not given their own.
 * @param glassEffects how much of the glass to draw. [GlassEffects.Best] suits the device's Android
 *   version; a lower one costs less, and [GlassEffects.Solid] is for readers who want no transparency.
 */
@Composable
public fun VitralTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colors: VitralColors = remember(darkTheme) { if (darkTheme) darkVitralColors() else lightVitralColors() },
    typography: VitralTypography = VitralTheme.typography,
    shapes: VitralShapes = VitralTheme.shapes,
    accent: Accent = colors.primaryAccent,
    surfaceGlass: Glass? = null,
    controlFinish: Finish? = null,
    glassEffects: GlassEffects = GlassEffects.Best,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalVitralColors provides colors,
        LocalVitralTypography provides typography,
        LocalVitralShapes provides shapes,
        LocalAccent provides accent,
        LocalSurfaceGlass provides surfaceGlass,
        LocalControlFinish provides controlFinish,
        LocalGlassEffects provides glassEffects,
        LocalContentColor provides colors.ink,
        LocalTextStyle provides typography.body,
        content = content,
    )
}

/** The theme's values where a component is drawn. */
public object VitralTheme {
    public val colors: VitralColors
        @Composable @ReadOnlyComposable get() = LocalVitralColors.current
    public val typography: VitralTypography
        @Composable @ReadOnlyComposable get() = LocalVitralTypography.current
    public val shapes: VitralShapes
        @Composable @ReadOnlyComposable get() = LocalVitralShapes.current

    /** What active and chosen things are marked with here. */
    public val accent: Accent
        @Composable @ReadOnlyComposable get() = LocalAccent.current

    /** The glass surfaces are made of here. */
    public val surfaceGlass: Glass
        @Composable @ReadOnlyComposable get() = LocalSurfaceGlass.current ?: GlassDefaults.veiled()

    /** What controls are made of here; `null` leaves each to its own default. */
    public val controlFinish: Finish?
        @Composable @ReadOnlyComposable get() = LocalControlFinish.current

    /** How much of the glass is drawn here. */
    public val glassEffects: GlassEffects
        @Composable @ReadOnlyComposable get() = LocalGlassEffects.current
}

/** The corner shapes surfaces are cut to. A nested shape takes the next one down. */
@Immutable
public class VitralShapes(
    public val extraSmall: CornerBasedShape = RoundedCornerShape(Radii.ExtraSmall),
    public val small: CornerBasedShape = RoundedCornerShape(Radii.Small),
    public val medium: CornerBasedShape = RoundedCornerShape(Radii.Medium),
    public val large: CornerBasedShape = RoundedCornerShape(Radii.Large),
    public val card: CornerBasedShape = RoundedCornerShape(Radii.Card),
    public val sheet: CornerBasedShape = RoundedCornerShape(Radii.Sheet),
)

/** Marks everything in [content] with [accent]. */
@Composable
public fun ProvideAccent(accent: Accent, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAccent provides accent, content = content)
}

/** Makes every surface in [content] of [glass], unless it asks for its own. */
@Composable
public fun ProvideSurfaceGlass(glass: Glass, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSurfaceGlass provides glass, content = content)
}

/** Makes every control in [content] of [finish], unless it asks for its own. */
@Composable
public fun ProvideControlFinish(finish: Finish?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalControlFinish provides finish, content = content)
}

internal val LocalVitralColors = compositionLocalOf { lightVitralColors() }
internal val LocalVitralTypography = compositionLocalOf { VitralTypography() }
internal val LocalVitralShapes = compositionLocalOf { VitralShapes() }
internal val LocalAccent = compositionLocalOf { lightVitralColors().primaryAccent }
internal val LocalSurfaceGlass = compositionLocalOf<Glass?> { null }
internal val LocalControlFinish = compositionLocalOf<Finish?> { null }
internal val LocalGlassEffects = compositionLocalOf { GlassEffects.Best }

/** Sets the colour and style text and icons take in [content]. */
@Composable
internal fun ProvideContent(color: Color, style: TextStyle = LocalTextStyle.current, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContentColor provides color, LocalTextStyle provides style, content = content)
}

/**
 * Vitral's colours for the Material parts Vitral uses inside (menus, date pickers, sheets). Only
 * those parts are wrapped, so an app's own `MaterialTheme` is left alone.
 */
@Composable
internal fun MaterialParts(content: @Composable () -> Unit) {
    val colors = VitralTheme.colors
    val accent = VitralTheme.accent
    val base = if (colors.isDark) darkColorScheme() else lightColorScheme()
    val panel = if (colors.isDark) Color(0xFF26262A) else Color(0xFFFAFAFA)
    MaterialTheme(
        colorScheme = base.copy(
            primary = accent.base,
            onPrimary = colors.onAccent,
            secondaryContainer = accent.base.copy(alpha = 0.18f),
            onSecondaryContainer = colors.ink,
            surface = panel,
            surfaceContainer = panel,
            surfaceContainerLow = panel,
            surfaceContainerHigh = panel,
            surfaceContainerHighest = colors.neutralSurface,
            onSurface = colors.ink,
            onSurfaceVariant = colors.inkMuted,
            outline = colors.outline,
            outlineVariant = colors.hairline,
            error = colors.danger,
        ),
        typography = Typography(),
        content = content,
    )
}
