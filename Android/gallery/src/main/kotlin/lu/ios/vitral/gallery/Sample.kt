package lu.ios.vitral.gallery

import android.content.res.AssetManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import lu.ios.vitral.Backdrop
import lu.ios.vitral.BackdropStyle
import lu.ios.vitral.CodeSpan
import lu.ios.vitral.GlassScene
import lu.ios.vitral.LabelledGroup
import lu.ios.vitral.VitralIcons
import lu.ios.vitral.VitralTheme
import lu.ios.vitral.tokens.CodeRole
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing
import lu.ios.vitral.tokens.ValueScale

/** One thing a page shows, under its name, with a button for the code it's made of. */
@Composable
fun GalleryScope.Sample(title: String, content: @Composable ColumnScope.() -> Unit) {
    LabelledGroup(
        title,
        accessory = {
            Box(Modifier.size(Sizes.HitTarget, Sizes.ControlSmall).clip(CircleShape).clickable(role = Role.Button) { showCode(title) }, Alignment.Center) {
                Icon(painterResource(VitralIcons.Info), "Code", Modifier.size(18.dp), VitralTheme.colors.inkFaint)
            }
        },
        content = content,
    )
}

/** Whether the window is as narrow as a phone's. */
@Composable
fun isCompact(): Boolean = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() < 600.dp }

/** As many equal columns as fit, each at least [minWidth]. */
@Composable
fun Adaptive(minWidth: Dp, gap: Dp = Spacing.Small, content: @Composable () -> Unit) {
    Layout(content, Modifier.fillMaxWidth()) { measurables, constraints ->
        val space = gap.roundToPx()
        val columns = max((constraints.maxWidth + space) / (minWidth.roundToPx() + space), 1)
        val width = (constraints.maxWidth - space * (columns - 1)) / columns
        val rows = measurables.map { it.measure(Constraints(minWidth = width, maxWidth = width)) }.chunked(columns)
        layout(constraints.maxWidth, rows.sumOf { row -> row.maxOf { it.height } } + space * max(rows.size - 1, 0)) {
            var y = 0
            rows.forEach { row ->
                row.forEachIndexed { column, it -> it.placeRelative(column * (width + space), y) }
                y += row.maxOf { it.height } + space
            }
        }
    }
}

/** A piece of glass's worth of backdrop, for glass to sit on inside a page. */
@Composable
fun OnBackdrop(backdrop: BackdropStyle, modifier: Modifier = Modifier, padding: Dp = Spacing.Large, content: @Composable ColumnScope.() -> Unit) {
    GlassScene({ Backdrop(backdrop) }, modifier.fillMaxWidth().clip(VitralTheme.shapes.card)) {
        Column(Modifier.fillMaxWidth().padding(padding), Arrangement.spacedBy(Spacing.Medium), content = content)
    }
}

/**
 * Writes numbers and dates in one locale, never the device's: Vitral formats nothing itself.
 *
 * Asked twice for the same writer it gives the same one, so a control whose value hasn't changed isn't
 * drawn again just because the page around it is.
 */
class Formats(private val locale: Locale) {
    private val numbers = List(5) { places -> { value: Double -> String.format(locale, "%,.${places}f", value) } }
    private val gains = List(2) { places ->
        { gain: Double ->
            if (gain > 0) ValueScale.decibelsOf(gain).let { (if (it >= 0.05) "+" else "") + numbers[places](if (abs(it) < 0.05) 0.0 else it) } else "−∞"
        }
    }

    fun number(places: Int): (Double) -> String = numbers[places]

    /** A gain in signed decibels, and −∞ for silence. */
    fun decibels(places: Int): (Double) -> String = gains[places]
    val whole: (Int) -> String = { String.format(locale, "%,d", it) }
    val date: (Long) -> String = { LocalDate.ofEpochDay(it).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)) }
    val time: (Int) -> String = { String.format(locale, "%02d:%02d", it / 60, it % 60) }
}

/** What's between a sample's braces in the page's own source, coloured. */
fun sampleCode(assets: AssetManager, title: String): List<CodeSpan> {
    val opening = "Sample(\"$title\")"
    val source = assets.list("samples").orEmpty().firstNotNullOfOrNull { name ->
        assets.open("samples/$name").bufferedReader().use { it.readText() }.takeIf { opening in it }
    } ?: return listOf(CodeSpan("Sample(\"$title\")"))
    val start = source.indexOf('{', source.indexOf(opening) + opening.length) + 1
    var depth = 1
    var end = start
    while (depth > 0 && end < source.length) {
        when (source[end]) {
            '{' -> depth++
            '}' -> depth--
        }
        end++
    }
    return highlighted(source.substring(start, end - 1).trimIndent().trim())
}

private val Tokens = Regex("""(//[^\n]*)|("(?:\\.|[^"\\])*")|\b(val|var|fun|if|else|when|true|false|null|listOf|it|is|in)\b|\b(\d[\d_.]*[fL]?)\b|\b([A-Z]\w*)""")
private val Roles = listOf(CodeRole.Comment, CodeRole.String, CodeRole.Keyword, CodeRole.Number, CodeRole.Type)

private fun highlighted(code: String): List<CodeSpan> = buildList {
    var last = 0
    Tokens.findAll(code).forEach { match ->
        if (match.range.first > last) add(CodeSpan(code.substring(last, match.range.first)))
        add(CodeSpan(match.value, Roles[match.groupValues.drop(1).indexOfFirst { it.isNotEmpty() }]))
        last = match.range.last + 1
    }
    if (last < code.length) add(CodeSpan(code.substring(last)))
}
