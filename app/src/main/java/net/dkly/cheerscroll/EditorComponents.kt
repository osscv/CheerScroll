package net.dkly.cheerscroll

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** The rounded outline every text field shares. */
val FieldShape = RoundedCornerShape(14.dp)

/** A titled group of related controls. */
@Composable
fun SectionCard(
    title: String?,
    modifier: Modifier = Modifier,
    note: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (title != null) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    if (note != null) Note(note)
                }
            }
            content()
        }
    }
}

@Composable
fun Note(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Pick exactly one. Wraps onto new lines so no option is ever hidden off-screen. */
@Composable
fun <T> ChoiceChips(
    options: List<Pair<T, String>>,
    selected: T,
    label: String? = null,
    fontOf: (T) -> FontFamily? = { null },
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label != null) FieldLabel(label)
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (value, text) -> ChoiceChip(text, value == selected, fontOf(value)) { onSelect(value) } }
        }
    }
}

@Composable
fun ChoiceChip(text: String, selected: Boolean, fontFamily: FontFamily? = null, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text, fontFamily = fontFamily, maxLines = 1, softWrap = false) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier.semantics { role = Role.RadioButton },
    )
}

/** One on/off option in a [ToggleChips] group. */
data class Toggle(val label: String, val on: Boolean, val set: (Boolean) -> Unit)

/** Switch any number on. The tick sets these apart from the pick-one [ChoiceChips]. */
@Composable
fun ToggleChips(vararg toggles: Toggle) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        toggles.forEach { t ->
            FilterChip(
                selected = t.on,
                onClick = { t.set(!t.on) },
                label = { Text(t.label, maxLines = 1, softWrap = false) },
                leadingIcon = if (!t.on) null else {
                    { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(FilterChipDefaults.IconSize)) }
                },
            )
        }
    }
}

/** A full-width switch; the whole row is the touch target. */
@Composable
fun ToggleRow(label: String, checked: Boolean, note: String? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (note != null) Note(note)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Controls that only matter once something is switched on. */
@Composable
fun Reveal(visible: Boolean, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(visible) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    onChange: (Float) -> Unit,
) {
    val v = value.coerceIn(range.start, range.endInclusive)
    val percent = "${((v - range.start) / (range.endInclusive - range.start) * 100).roundToInt()}%"
    Column {
        Row {
            Box(Modifier.weight(1f)) { FieldLabel(label) }
            Text(percent, style = MaterialTheme.typography.labelLarge)
        }
        val state = remember(range) { SliderState(v, trackRange = range) }
        state.value = v   // the sign decides, so undo and new looks move the slider too
        Slider(
            state = state,
            onValueChange = onChange,
            modifier = Modifier.semantics { contentDescription = label; stateDescription = percent },
        )
    }
}

/** A grid of picture tiles for choosing a visual style by eye rather than by name. */
@Composable
fun <T> TileGrid(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    minTile: Dp = 84.dp,
    picture: @Composable (T) -> Unit,
) {
    val gap = 8.dp
    BoxWithConstraints {
        val columns = ((maxWidth + gap) / (minTile + gap)).toInt().coerceAtLeast(2)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(gap)) {
            options.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { (value, label) ->
                        Tile(label, value == selected, { onSelect(value) }, Modifier.weight(1f)) { picture(value) }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Tile(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier, picture: @Composable () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).selectable(selected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(48.dp).tileFrame(selected), contentAlignment = Alignment.Center) { picture() }
        TileLabel(label, selected)
    }
}

@Composable
fun TileLabel(label: String, selected: Boolean, modifier: Modifier = Modifier) {
    Text(
        label,
        modifier.padding(vertical = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun Modifier.tileFrame(selected: Boolean): Modifier {
    val shape = RoundedCornerShape(12.dp)
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    return clip(shape).background(Color.Black).border(if (selected) 3.dp else 1.dp, color, shape)
}

/** Multi-select emoji: tap to add or remove, or type any mix in the field. */
@Composable
fun EmojiPicker(selected: String, onPick: (String) -> Unit) {
    EmojiRow(isSelected = { selected.contains(it) }) { e ->
        onPick(if (selected.contains(e)) selected.replaceFirst(e, "") else selected + e)
    }
    OutlinedTextField(
        value = selected,
        onValueChange = onPick,
        label = { Text(stringResource(R.string.lbl_emoji)) },
        singleLine = true,
        shape = FieldShape,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun EmojiRow(isSelected: (String) -> Boolean = { false }, onTap: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        EmojiChoices.forEach { e ->
            val on = isSelected(e)
            Surface(
                onClick = { onTap(e) },
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                border = if (on) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
            ) {
                Box(contentAlignment = Alignment.Center) { Text(e, fontSize = 22.sp) }
            }
        }
    }
}

/** Ask before something that can't be undone. */
@Composable
fun ConfirmDialog(title: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(stringResource(R.string.dlg_no_undo)) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.act_cancel)) } },
    )
}

// ---- Colour ----

private val HueStops = listOf(
    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red,
)

private fun longToHsv(color: Long): FloatArray =
    FloatArray(3).also { android.graphics.Color.colorToHSV(color.toInt(), it) }

private fun hsvToLong(h: Float, s: Float, v: Float): Long =
    android.graphics.Color.HSVToColor(255, floatArrayOf(h, s, v)).toLong() and 0xFFFFFFFFL

/** A swatch palette. The first swatch opens the full picker, which stays out of the way until asked for. */
@Composable
fun ColorField(label: String, selected: Long, onPick: (Long) -> Unit) {
    var custom by rememberSaveable { mutableStateOf(false) }
    val names = stringArrayResource(R.array.swatch_names)
    val isCustom = selected !in SwatchPalette
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FieldLabel(label)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            val customName = stringResource(R.string.cd_swatch_custom)
            Swatch(
                fill = Brush.sweepGradient(HueStops),
                dot = if (isCustom) Color(selected) else null,
                ringed = isCustom || custom,
                modifier = Modifier
                    .toggleable(custom, role = Role.Button) { custom = it }
                    .semantics { contentDescription = customName },
            )
            SwatchPalette.forEachIndexed { i, c ->
                Swatch(
                    fill = Brush.verticalGradient(listOf(Color(c), Color(c))),
                    tick = if (c == selected) (if (Color(c).luminance() > 0.4f) Color.Black else Color.White) else null,
                    ringed = c == selected,
                    modifier = Modifier
                        .selectable(c == selected, role = Role.RadioButton) { onPick(c) }
                        .semantics { contentDescription = names.getOrElse(i) { "" } },
                )
            }
        }
        AnimatedVisibility(custom) { HsvPicker(selected, onPick) }
    }
}

@Composable
private fun Swatch(fill: Brush, ringed: Boolean, modifier: Modifier, dot: Color? = null, tick: Color? = null) {
    Box(Modifier.size(48.dp).clip(CircleShape).then(modifier), contentAlignment = Alignment.Center) {
        if (ringed) Box(Modifier.size(44.dp).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape))
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(fill)
                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (dot != null) Box(Modifier.size(20.dp).clip(CircleShape).background(dot).border(2.dp, Color.White, CircleShape))
            if (tick != null) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(20.dp), tint = tick)
        }
    }
}

/**
 * Saturation/value square and hue strip. HSV lives in local state so dragging stays smooth; an
 * outside change (a swatch tap, a new look) re-syncs it.
 */
@Composable
private fun HsvPicker(selected: Long, onPick: (Long) -> Unit) {
    var h by remember { mutableFloatStateOf(0f) }
    var s by remember { mutableFloatStateOf(0f) }
    var v by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selected) {
        if (hsvToLong(h, s, v) != selected) {
            val hsv = longToHsv(selected)
            h = hsv[0]; s = hsv[1]; v = hsv[2]
        }
    }

    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val base = Color.hsv(h, 1f, 1f)
        DragArea(
            Modifier.height(132.dp),
            onDrag = { x, y -> s = x; v = 1f - y; onPick(hsvToLong(h, s, v)) },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.horizontalGradient(listOf(Color.White, base)))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val at = Offset(s * size.width, (1f - v) * size.height)
                drawCircle(Color.Black, radius = 9.dp.toPx(), center = at, style = Stroke(5.dp.toPx()))
                drawCircle(Color.White, radius = 9.dp.toPx(), center = at, style = Stroke(2.5.dp.toPx()))
            }
        }
        DragArea(
            Modifier.height(40.dp),
            onDrag = { x, _ -> h = x * 360f; onPick(hsvToLong(h, s, v)) },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.horizontalGradient(HueStops))
                val x = (h / 360f) * size.width
                drawRect(Color.White, topLeft = Offset(x - 3.dp.toPx(), 0f), size = Size(6.dp.toPx(), size.height))
            }
        }
    }
}

/** Reports the finger position as 0..1 fractions, for both taps and drags. */
@Composable
private fun DragArea(modifier: Modifier, onDrag: (Float, Float) -> Unit, content: @Composable () -> Unit) {
    val callback by rememberUpdatedState(onDrag)
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pointerInput(Unit) {
            awaitEachGesture {
                fun emit(p: Offset) =
                    callback((p.x / size.width).coerceIn(0f, 1f), (p.y / size.height).coerceIn(0f, 1f))
                val down = awaitFirstDown()
                emit(down.position); down.consume()
                do {
                    val e = awaitPointerEvent()
                    e.changes.firstOrNull()?.let { if (it.pressed) { emit(it.position); it.consume() } }
                } while (e.changes.any { it.pressed })
            }
        },
    ) { content() }
}
