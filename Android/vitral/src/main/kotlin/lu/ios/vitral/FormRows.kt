package lu.ios.vitral

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import kotlin.math.max
import lu.ios.vitral.tokens.Sizes
import lu.ios.vitral.tokens.Spacing

/** One line of a form: a label, and a control at its end. */
@Composable
internal fun FormRow(modifier: Modifier, label: @Composable () -> Unit, control: @Composable RowScope.() -> Unit) {
    Row(modifier.fillMaxWidth().heightIn(min = Sizes.HitTarget).padding(vertical = Spacing.Small), Arrangement.spacedBy(Spacing.Medium), Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { ProvideContent(VitralTheme.colors.ink, VitralTheme.typography.body, label) }
        control()
    }
}

/**
 * A choice from a menu, on one line: the label, and the chosen option, which opens the menu. For many
 * options or long ones, where a [SegmentedControl] won't fit and a [RadioGroup] would take the screen.
 */
@Composable
public fun <T> MenuField(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    optionText: (T) -> String = { it.toString() },
    label: @Composable () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        FormRow(Modifier.clickable(enabled = enabled, role = Role.DropdownList) { open = true }.alpha(if (enabled) 1f else DISABLED), label) {
            Text(optionText(selected), color = VitralTheme.accent.base, style = VitralTheme.typography.body)
            VitralIcon(R.drawable.vitral_ic_unfold_more, null, size = 18.dp, tint = VitralTheme.accent.base)
        }
        Box(Modifier.align(Alignment.BottomEnd)) {
            VitralMenu(open, { open = false }) {
                options.forEach { option ->
                    MenuItem(
                        optionText(option),
                        onClick = {
                            open = false
                            onSelect(option)
                        },
                        modifier = Modifier.semantics { this.selected = option == selected },
                        trailingIcon = { if (option == selected) VitralIcon(VitralIcons.Checkmark, null, tint = VitralTheme.accent.base) },
                    )
                }
            }
        }
    }
}

/** The system's drop-down menu in Vitral's colours; fill it with [MenuItem]s. */
@Composable
public fun VitralMenu(expanded: Boolean, onDismissRequest: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    MaterialParts { DropdownMenu(expanded, onDismissRequest, modifier, shape = VitralTheme.shapes.large, content = content) }
}

/** One line of a [VitralMenu]. */
@Composable
public fun MenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val color = if (destructive) VitralTheme.colors.danger else VitralTheme.colors.ink
    DropdownMenuItem(
        text = { Text(text, color = color, style = VitralTheme.typography.body) },
        onClick = onClick,
        modifier = modifier,
        leadingIcon = leadingIcon?.let { { ProvideContent(color, content = it) } },
        trailingIcon = trailingIcon?.let { { ProvideContent(color, content = it) } },
        enabled = enabled,
    )
}

/** A value to read, on one line: for what a form shows but doesn't edit here. */
@Composable
public fun ValueField(modifier: Modifier = Modifier, label: @Composable () -> Unit, value: @Composable () -> Unit) {
    FormRow(modifier.semantics(mergeDescendants = true) { }, label) { ProvideContent(VitralTheme.colors.inkMuted, VitralTheme.typography.body, value) }
}

/**
 * A number to type, on one line: the label, the number, and an optional unit after it.
 *
 * The text is the app's both ways: it writes the value in its own locale and reads back what was typed,
 * keeping the draft until [onEditingEnd], so nothing is rewritten under the cursor.
 */
@Composable
public fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    suffix: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
    onEditingEnd: () -> Unit = {},
) {
    val focus = LocalFocusManager.current
    FormRow(modifier, { Text(label, Modifier.clearAndSetSemantics { }) }) {
        PlainInput(
            value,
            onValueChange,
            placeholder = label,
            modifier = Modifier.width(110.dp),
            enabled = enabled,
            textStyle = VitralTheme.typography.body.copy(textAlign = TextAlign.End, fontFeatureSettings = "tnum"),
            keyboardOptions = keyboardOptions,
            keyboardActions = KeyboardActions { focus.clearFocus() },
            onEditingEnd = onEditingEnd,
        )
        if (suffix != null) ProvideContent(VitralTheme.colors.inkMuted, VitralTheme.typography.body, suffix)
    }
}

/**
 * A number stepped up and down, on one line: its label (which usually says the value) and the minus
 * and plus. The step moves by [step], within [range].
 */
@Composable
public fun StepperField(
    value: Double,
    onValueChange: (Double) -> Unit,
    range: ClosedFloatingPointRange<Double>,
    decreaseDescription: String,
    increaseDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    step: Double = 1.0,
    label: @Composable () -> Unit,
) {
    FormRow(modifier, label) {
        Row(Modifier.glass(Glass.Regular, CircleShape).clip(CircleShape), verticalAlignment = Alignment.CenterVertically) {
            @Composable
            fun Step(by: Double, @DrawableRes icon: Int, description: String) {
                val canStep = enabled && if (by < 0) value > range.start else value < range.endInclusive
                Box(Modifier.size(Sizes.HitTarget, Sizes.ControlMedium).clickable(enabled = canStep, role = Role.Button) { onValueChange((value + by).coerceIn(range)) }, Alignment.Center) {
                    VitralIcon(icon, description, tint = if (canStep) VitralTheme.colors.ink else VitralTheme.colors.inkFaint)
                }
            }
            Step(-step, R.drawable.vitral_ic_remove, decreaseDescription)
            Hairline(Modifier.height(18.dp), Orientation.Vertical)
            Step(step, VitralIcons.Add, increaseDescription)
        }
    }
}

/**
 * A date to pick, on one line: the label, and the date as the app writes it. Tapping it opens the
 * system's calendar below; whether it's open is the app's ([picking]).
 *
 * @param epochDay the day, counted from 1 January 1970 (`LocalDate.toEpochDay()`): a day of the
 *   calendar, with no time and so no time zone to get wrong.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun DateField(
    epochDay: Long,
    onDateChange: (Long) -> Unit,
    picking: Boolean,
    onPickingChange: (Boolean) -> Unit,
    dateText: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable () -> Unit,
) {
    Column(modifier) {
        FormRow(Modifier.clickable(enabled = enabled, role = Role.DropdownList) { onPickingChange(!picking) }, label) {
            Text(dateText, color = if (picking) VitralTheme.accent.base else VitralTheme.colors.inkMuted, style = VitralTheme.typography.body)
        }
        AnimatedVisibility(picking, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            MaterialParts {
                val state = rememberDatePickerState(epochDay * DAY)
                val change by rememberUpdatedState(onDateChange)
                LaunchedEffect(state) { snapshotFlow { state.selectedDateMillis }.collect { picked -> picked?.floorDiv(DAY)?.let { if (it != epochDay) change(it) } } }
                DatePicker(state, title = null, headline = null, showModeToggle = false, colors = DatePickerDefaults.colors(containerColor = Color.Transparent))
            }
        }
    }
}

/**
 * A time to pick, on one line, the same way as [DateField].
 *
 * @param minuteOfDay minutes since midnight.
 * @param is24Hour how the clock reads: the app's to say (`DateFormat.is24HourFormat(context)`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun TimeField(
    minuteOfDay: Int,
    onTimeChange: (Int) -> Unit,
    picking: Boolean,
    onPickingChange: (Boolean) -> Unit,
    timeText: String,
    is24Hour: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable () -> Unit,
) {
    Column(modifier) {
        FormRow(Modifier.clickable(enabled = enabled, role = Role.DropdownList) { onPickingChange(!picking) }, label) {
            Text(timeText, color = if (picking) VitralTheme.accent.base else VitralTheme.colors.inkMuted, style = VitralTheme.typography.body)
        }
        AnimatedVisibility(picking, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            MaterialParts {
                val state = rememberTimePickerState(minuteOfDay / 60, minuteOfDay % 60, is24Hour)
                val change by rememberUpdatedState(onTimeChange)
                LaunchedEffect(state) { snapshotFlow { state.hour * 60 + state.minute }.collect { if (it != minuteOfDay) change(it) } }
                Box(Modifier.fillMaxWidth(), Alignment.Center) { TimePicker(state) }
            }
        }
    }
}

private const val DAY = 86_400_000L

/**
 * A list of short entries to keep (names, aliases, tags): each removable, and a field at the end to
 * add another. The entries and the [draft] being typed are the app's.
 */
@Composable
public fun EntryList(
    entries: List<String>,
    onRemove: (Int) -> Unit,
    draft: String,
    onDraftChange: (String) -> Unit,
    onAdd: () -> Unit,
    placeholder: String,
    addText: String,
    removeDescription: (String) -> String,
    modifier: Modifier = Modifier,
) {
    val canAdd = draft.isNotBlank()
    Column(modifier) {
        entries.forEachIndexed { index, entry ->
            FormRow(Modifier, { Text(entry) }) {
                Box(Modifier.size(Sizes.HitTarget).clip(CircleShape).clickable(role = Role.Button) { onRemove(index) }, Alignment.Center) {
                    VitralIcon(R.drawable.vitral_ic_do_not_disturb_on, removeDescription(entry), size = 22.dp, tint = VitralTheme.colors.danger)
                }
            }
            Hairline()
        }
        FormRow(
            Modifier,
            {
                PlainInput(
                    draft,
                    onDraftChange,
                    placeholder,
                    Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions { if (canAdd) onAdd() },
                )
            },
        ) {
            Box(Modifier.heightIn(min = Sizes.HitTarget).clip(CircleShape).clickable(enabled = canAdd, role = Role.Button, onClick = onAdd).padding(horizontal = Spacing.Medium), Alignment.Center) {
                Text(addText, color = if (canAdd) VitralTheme.accent.base else VitralTheme.colors.inkFaint, style = VitralTheme.typography.control)
            }
        }
    }
}

/**
 * One of many options laid out as a grid, the chosen one marked by the cell itself. The base of
 * [SwatchPicker] and [IconPicker].
 *
 * It isn't lazy: every option is drawn, so it can sit in a scrolling form.
 *
 * @param minCellWidth the narrowest a column may be; as many fit as the width allows.
 * @param description what TalkBack says for an option.
 */
@Composable
public fun <T> ChoiceGrid(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    minCellWidth: Dp,
    description: (T) -> String,
    modifier: Modifier = Modifier,
    cell: @Composable (option: T, selected: Boolean) -> Unit,
) {
    Layout(
        content = {
            options.forEach { option ->
                Box(
                    Modifier
                        .clip(VitralTheme.shapes.small)
                        .selectable(option == selected, role = Role.RadioButton) { onSelect(option) }
                        .semantics { contentDescription = description(option) },
                    Alignment.Center,
                ) { cell(option, option == selected) }
            }
        },
        modifier = modifier.fillMaxWidth().padding(vertical = Spacing.Small).selectableGroup(),
    ) { measurables, constraints ->
        val gap = Spacing.Medium.roundToPx()
        val columns = max((constraints.maxWidth + gap) / (minCellWidth.roundToPx() + gap), 1)
        val width = (constraints.maxWidth - gap * (columns - 1)) / columns
        val rows = measurables.map { it.measure(Constraints(minWidth = width, maxWidth = width)) }.chunked(columns)
        val heights = rows.map { row -> row.maxOf { it.height } }
        layout(constraints.maxWidth, heights.sum() + gap * max(rows.size - 1, 0)) {
            var y = 0
            rows.forEachIndexed { index, row ->
                row.forEachIndexed { column, it -> it.placeRelative(column * (width + gap), y) }
                y += heights[index] + gap
            }
        }
    }
}

/** A colour to choose from a grid of discs, the chosen one ticked. */
@Composable
public fun <T> SwatchPicker(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    color: (T) -> Color,
    description: (T) -> String,
    modifier: Modifier = Modifier,
    diameter: Dp = Sizes.ControlMedium,
) {
    ChoiceGrid(options, selected, onSelect, max(diameter + Spacing.Small, Sizes.HitTarget), description, modifier) { option, isSelected ->
        Box(Modifier.heightIn(min = Sizes.HitTarget), Alignment.Center) {
            Swatch(color(option), diameter = diameter) { if (isSelected) VitralIcon(VitralIcons.Checkmark, null, size = diameter * 0.6f, tint = Color.White) }
        }
    }
}

/** A picture to choose from a grid: each option's icon over its name, the chosen one on a wash of the accent. */
@Composable
public fun <T> IconPicker(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    text: (T) -> String,
    modifier: Modifier = Modifier,
    minCellWidth: Dp = 64.dp,
    icon: @Composable (T) -> Unit,
) {
    ChoiceGrid(options, selected, onSelect, minCellWidth, text, modifier) { option, isSelected ->
        Column(
            Modifier.fillMaxWidth().background(if (isSelected) VitralTheme.accent.base.copy(alpha = 0.18f) else Color.Transparent).heightIn(min = Sizes.HitTarget).padding(Spacing.ExtraSmall),
            Arrangement.spacedBy(Spacing.Hairline),
            Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(30.dp), Alignment.Center) { ProvideContent(VitralTheme.colors.ink) { icon(option) } }
            Text(text(option), Modifier.clearAndSetSemantics { }, VitralTheme.colors.ink, style = VitralTheme.typography.captionSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
