package net.dkly.cheerscroll

import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Gallery filter: everything, the user's own saved signs, or one [LookCategory]. */
private const val ALL = "ALL"
private const val SAVED = "SAVED"

/**
 * The whole simple flow on one screen: type the words, tap a look. Everything in the other tabs
 * is optional fine-tuning.
 */
@Composable
fun StartTab(
    config: SignConfig,
    onConfig: (SignConfig) -> Unit,
    saved: List<Template>,
    customTypeface: (String) -> Typeface?,
    autoplaySeconds: Int,
    actions: EditorActions,
    onSave: () -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(ALL) }
    var keepWords by rememberSaveable { mutableStateOf(true) }
    var deleting by remember { mutableStateOf<Template?>(null) }

    fun Preset.dressed() = if (keepWords) withWordsOf(config) else withOwnWords(config)
    val looks = remember(filter) { Presets.filter { filter == ALL || it.category.name == filter } }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        fullWidth("message") { MessageCard(config, onConfig) }
        fullWidth("looks") { LooksHeader(keepWords) { keepWords = it } }
        stickyHeader(key = "filters") {
            Row(
                Modifier.background(MaterialTheme.colorScheme.surface)
                    .horizontalScroll(rememberScrollState()).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AssistChip(
                    onClick = {
                        val pool = looks.ifEmpty { Presets }
                        onConfig(pool.filter { it.dressed() != config }.ifEmpty { pool }.random().dressed())
                    },
                    label = { Text(stringResource(R.string.act_surprise)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_shuffle), null, Modifier.size(AssistChipDefaults.IconSize)) },
                )
                ChoiceChip(stringResource(R.string.cat_all), filter == ALL) { filter = ALL }
                ChoiceChip(stringResource(R.string.cat_saved), filter == SAVED) { filter = SAVED }
                LookCategory.entries.forEach { c ->
                    ChoiceChip(stringResource(c.titleRes), filter == c.name) { filter = c.name }
                }
            }
        }
        if (filter == SAVED) {
            fullWidth("save") {
                Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (saved.isEmpty()) Note(stringResource(R.string.no_saved))
                    IconTextButton(R.drawable.ic_save, stringResource(R.string.act_save_sign), onSave)
                }
            }
            items(saved, key = { "saved:${it.name}" }) { t ->
                val sign = t.config.copy(brightnessBoost = config.brightnessBoost)
                LookTile(t.name, sign, sign == config, customTypeface(t.config.customFontId), { onConfig(sign) }) { deleting = t }
            }
            if (saved.size > 1) fullWidth("autoplay") {
                SectionCard(stringResource(R.string.lbl_autoplay)) {
                    ChoiceChips(
                        AUTOPLAY_CHOICES.map {
                            it to if (it == 0) stringResource(R.string.autoplay_off) else stringResource(R.string.autoplay_every, it)
                        },
                        autoplaySeconds,
                        onSelect = actions.setAutoplay,
                    )
                }
            }
        } else {
            items(looks, key = { it.name }) { look ->
                val sign = look.dressed()
                LookTile(look.name, sign, sign == config, null, { onConfig(sign) })
            }
        }
    }

    deleting?.let { t ->
        ConfirmDialog(
            stringResource(R.string.dlg_delete_sign, t.name), stringResource(R.string.act_delete),
            onConfirm = { actions.deleteSign(t) }, onDismiss = { deleting = null },
        )
    }
}

val AUTOPLAY_CHOICES = listOf(0, 5, 10, 20, 30)

private fun LazyGridScope.fullWidth(key: String, content: @Composable () -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
private fun MessageCard(config: SignConfig, onConfig: (SignConfig) -> Unit) {
    SectionCard(null) {
        OutlinedTextField(
            value = config.text,
            onValueChange = { onConfig(config.copy(text = it)) },
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.titleLarge,
            label = { Text(stringResource(R.string.lbl_sign_text)) },
            maxLines = 3,
            shape = FieldShape,
            trailingIcon = if (config.text.isEmpty()) null else {
                {
                    IconButton(onClick = { onConfig(config.copy(text = "")) }) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.cd_clear))
                    }
                }
            },
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            stringArrayResource(R.array.quick_phrases).forEach { phrase ->
                SuggestionChip(onClick = { onConfig(config.copy(text = phrase)) }, label = { Text(phrase) })
            }
        }
        EmojiRow { onConfig(config.copy(text = config.text + it)) }
    }
}

@Composable
private fun LooksHeader(keepWords: Boolean, onKeepWords: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.lbl_looks),
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        ToggleChips(Toggle(stringResource(R.string.tgl_keep_words), keepWords, onKeepWords))
    }
}

/** A live thumbnail of [sign]; tap to use it. */
@Composable
private fun LookTile(
    name: String,
    sign: SignConfig,
    selected: Boolean,
    typeface: Typeface?,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    Column {
        Box(
            Modifier.clip(RoundedCornerShape(12.dp)).selectable(selected, role = Role.RadioButton, onClick = onClick),
        ) {
            Box(Modifier.fillMaxWidth().aspectRatio(THUMB_W / THUMB_H.toFloat()).tileFrame(selected)) {
                rememberStill(sign, typeface)?.let {
                    Image(it, name, Modifier.fillMaxSize().padding(if (selected) 3.dp else 1.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = if (onDelete == null) Alignment.Center else Alignment.CenterStart) {
                TileLabel(name, selected)
            }
            if (onDelete != null) IconButton(onClick = onDelete) {
                Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.cd_delete_sign, name), Modifier.size(20.dp))
            }
        }
    }
}

private const val THUMB_W = 400
private const val THUMB_H = 180
private val ThumbDispatcher = Dispatchers.Default.limitedParallelism(2)

/** Bakes the thumbnail off the main thread, waiting for a pause in typing before redrawing. */
@Composable
private fun rememberStill(sign: SignConfig, typeface: Typeface?): ImageBitmap? {
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    // Only the drawing matters here, so screen settings don't cause a redraw.
    val still = sign.copy(verticalText = false, brightnessBoost = false, countdown = Countdown.OFF)
    LaunchedEffect(still, typeface) {
        if (image != null) delay(250)
        image = withContext(ThumbDispatcher) {
            runCatching { renderStill(still, THUMB_W, THUMB_H, typeface).asImageBitmap() }.getOrNull()
        }
    }
    return image
}

@Composable
fun IconTextButton(icon: Int, text: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
        Icon(painterResource(icon), null, Modifier.padding(end = ButtonDefaults.IconSpacing).size(ButtonDefaults.IconSize))
        Text(text)
    }
}

/** Ask what to call a sign before saving it. */
@Composable
fun NameDialog(suggestion: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(suggestion) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.act_save_sign)) },
        text = {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true,
                label = { Text(stringResource(R.string.hint_sign_name)) }, modifier = Modifier.fillMaxWidth(), shape = FieldShape,
            )
        },
        confirmButton = {
            Button(onClick = { onSave(name); onDismiss() }, enabled = name.isNotBlank()) { Text(stringResource(R.string.act_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.act_cancel)) } },
    )
}
