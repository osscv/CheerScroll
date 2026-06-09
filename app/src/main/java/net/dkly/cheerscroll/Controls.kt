package net.dkly.cheerscroll

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PanelAccent = Color(0xFFFFD54F)
private val HueStops = listOf(
    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red,
)

private enum class Tab(val titleRes: Int) {
    TEXT(R.string.tab_text),
    STYLE(R.string.tab_style),
    BACKGROUND(R.string.tab_background),
    EFFECTS(R.string.tab_effects),
    MOTION(R.string.tab_motion),
    SAVED(R.string.tab_saved),
}

private fun longToHsv(color: Long): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toInt(), hsv)
    return hsv
}

private fun hsvToLong(h: Float, s: Float, v: Float): Long =
    android.graphics.Color.HSVToColor(255, floatArrayOf(h, s, v)).toLong() and 0xFFFFFFFFL

/**
 * The slide-up editing panel. Stateless except for which tab is open; all sign edits are
 * funnelled through [onConfig] so the single hoisted [SignConfig] stays the source of truth.
 */
@Composable
fun ControlsPanel(
    config: SignConfig,
    onConfig: (SignConfig) -> Unit,
    onLock: () -> Unit,
    onClose: () -> Unit,
    onImportFont: () -> Unit,
    customFonts: List<CustomFont>,
    onSelectCustomFont: (String) -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    currentLanguage: String,
    onSetLanguage: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    templates: List<Template>,
    onSaveTemplate: (String) -> Unit,
    onDeleteTemplate: (Template) -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onImport: (String) -> Unit,
    musicSet: Boolean,
    musicOn: Boolean,
    onPickMusic: () -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onRemoveMusic: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by remember { mutableStateOf(Tab.TEXT) }

    MaterialTheme(colorScheme = darkColorScheme(primary = PanelAccent, secondary = PanelAccent)) {
        Surface(
            modifier = modifier.fillMaxWidth().imePadding(),
            color = Color(0xF20D0D12),
            contentColor = Color(0xFFEDEDED),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            Column(Modifier.fillMaxSize()) {
                // Header — responsive: the hint ellipsizes so the action buttons never wrap.
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("CheerScroll", fontWeight = FontWeight.Black, fontSize = 18.sp, color = PanelAccent, maxLines = 1)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        stringResource(R.string.hint_tap_hide),
                        fontSize = 12.sp, color = Color(0xFF9E9E9E),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onConfig(config.copy(brightnessBoost = !config.brightnessBoost)) }) {
                        SunGlyph(
                            tint = if (config.brightnessBoost) PanelAccent else Color(0xFF8A8A8A),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(onClick = onLock) {
                        LockGlyph(tint = Color(0xFFE6E6E6), modifier = Modifier.size(19.dp))
                    }
                    TextButton(
                        onClick = onClose,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(R.string.act_done), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }

                // Preset quick row
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Presets.forEach { preset ->
                        FilterChip(
                            selected = false,
                            onClick = { onConfig(preset.config.copy(brightnessBoost = config.brightnessBoost)) },
                            label = { Text(preset.name) },
                        )
                    }
                }

                // Tabs (scrollable — there are more than fit on a narrow screen)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Tab.entries.forEach { t ->
                        FilterChip(
                            selected = tab == t,
                            onClick = { tab = t },
                            label = { Text(stringResource(t.titleRes), maxLines = 1, softWrap = false) },
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFF2A2A30))

                // Tab body (weight-fills, scrolls when it overflows the short landscape panel).
                // The footer scrolls WITH the content so it never steals the panel's limited
                // fixed height — otherwise it would collapse the controls in landscape.
                Column(
                    Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (tab) {
                        Tab.TEXT -> TextTab(config, onConfig, onImportFont, customFonts, onSelectCustomFont, onDeleteCustomFont)
                        Tab.STYLE -> StyleTab(config, onConfig)
                        Tab.BACKGROUND -> BackgroundTab(config, onConfig)
                        Tab.EFFECTS -> EffectsTab(config, onConfig)
                        Tab.MOTION -> MotionTab(config, onConfig, musicSet, musicOn, onPickMusic, onToggleMusic, onRemoveMusic)
                        Tab.SAVED -> SavedTab(config, onConfig, templates, onSaveTemplate, onDeleteTemplate, onShare, onCopy, onImport)
                    }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = Color(0xFF2A2A30))
                    Footer(currentLanguage, onSetLanguage, onOpenUrl)
                }
            }
        }
    }
}

@Composable
private fun TextTab(
    config: SignConfig,
    onConfig: (SignConfig) -> Unit,
    onImportFont: () -> Unit,
    customFonts: List<CustomFont>,
    onSelectCustomFont: (String) -> Unit,
    onDeleteCustomFont: (String) -> Unit,
) {
    OutlinedTextField(
        value = config.text,
        onValueChange = { onConfig(config.copy(text = it)) },
        label = { Text(stringResource(R.string.lbl_sign_text)) },
        modifier = Modifier.fillMaxWidth(),
        maxLines = 3,
    )
    // Quick emoji insert (you can also type any emoji straight from your keyboard above).
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        EmojiChoices.forEach { e ->
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x1FFFFFFF))
                    .clickable { onConfig(config.copy(text = config.text + e)) },
                contentAlignment = Alignment.Center,
            ) { Text(e, fontSize = 19.sp) }
        }
    }
    SectionLabel(stringResource(R.string.lbl_font))
    val fonts = listOf(
        SignFont.SANS to stringResource(R.string.font_sans),
        SignFont.CONDENSED to stringResource(R.string.font_condensed),
        SignFont.SERIF to stringResource(R.string.font_serif),
        SignFont.MONO to stringResource(R.string.font_mono),
        SignFont.ROUNDED to stringResource(R.string.font_rounded),
        SignFont.HAND to stringResource(R.string.font_hand),
    )
    OptionChips(fonts, config.font) { onConfig(config.copy(font = it)) }
    if (customFonts.isNotEmpty()) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            customFonts.forEach { cf ->
                FontChip(
                    label = cf.name,
                    selected = config.font == SignFont.CUSTOM && config.customFontId == cf.id,
                    onClick = { onSelectCustomFont(cf.id) },
                    onLongClick = { onDeleteCustomFont(cf.id) },
                )
            }
        }
    }
    OutlinedButton(onClick = onImportFont) { Text(stringResource(R.string.act_import_font)) }
    Text(stringResource(R.string.hint_font_delete), fontSize = 12.sp, color = Color(0xFF9E9E9E))

    SectionLabel(stringResource(R.string.lbl_text_style))
    // Only offer Unicode styles backed by fonts present on every Android device, so a
    // "fancy" style can never render as missing-glyph boxes. (Real bold/italic are the
    // Bold toggle + Italic font; these add genuinely different looks.)
    OptionChips(
        StylishText.safeStyles.filter { it == TextStyleFx.NORMAL || StylishText.isSupported(it) }
            .map { it to if (it == TextStyleFx.NORMAL) "Abc" else StylishText.apply("Abc", it) },
        config.textStyle,
    ) { onConfig(config.copy(textStyle = it)) }

    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        ToggleRow(stringResource(R.string.tgl_bold), config.bold) { onConfig(config.copy(bold = it)) }
        ToggleRow(stringResource(R.string.tgl_caps), config.allCaps) { onConfig(config.copy(allCaps = it)) }
    }
    SectionLabel(stringResource(R.string.lbl_alignment))
    OptionChips(
        listOf(
            TextAlignH.START to stringResource(R.string.align_start),
            TextAlignH.CENTER to stringResource(R.string.align_center),
            TextAlignH.END to stringResource(R.string.align_end),
        ),
        config.textAlign,
    ) { onConfig(config.copy(textAlign = it)) }
    ToggleRow(stringResource(R.string.tgl_vertical), config.verticalText) { onConfig(config.copy(verticalText = it)) }
    LabeledSlider(stringResource(R.string.lbl_size), config.sizeFraction, 0f..1f) {
        onConfig(config.copy(sizeFraction = it))
    }
    LabeledSlider(stringResource(R.string.lbl_letter_spacing), config.letterSpacing, 0f..0.4f) {
        onConfig(config.copy(letterSpacing = it))
    }
    HorizontalDivider(color = Color(0xFF2A2A30))
    SectionLabel(stringResource(R.string.lbl_highlight))
    OutlinedTextField(
        value = config.highlight,
        onValueChange = { onConfig(config.copy(highlight = it)) },
        label = { Text(stringResource(R.string.hint_highlight)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    if (config.highlight.isNotBlank()) {
        ColorRow(stringResource(R.string.lbl_highlight_color), config.highlightColor) {
            onConfig(config.copy(highlightColor = it))
        }
        ToggleRow(stringResource(R.string.tgl_highlight_glow), config.highlightGlow) { onConfig(config.copy(highlightGlow = it)) }
        ToggleRow(stringResource(R.string.tgl_highlight_dwell), config.highlightDwell) { onConfig(config.copy(highlightDwell = it)) }
    }

    HorizontalDivider(color = Color(0xFF2A2A30))
    SectionLabel(stringResource(R.string.lbl_alt))
    OutlinedTextField(
        value = config.altText,
        onValueChange = { onConfig(config.copy(altText = it)) },
        label = { Text(stringResource(R.string.hint_alt)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    if (config.altText.isNotBlank()) {
        ToggleRow(stringResource(R.string.tgl_alternate), config.alternate) { onConfig(config.copy(alternate = it)) }
    }

    HorizontalDivider(color = Color(0xFF2A2A30))
    SectionLabel(stringResource(R.string.lbl_panel))
    OptionChips((1..6).map { it to it.toString() }, config.panelCount) {
        onConfig(config.copy(panelCount = it, panelIndex = config.panelIndex.coerceAtMost(it - 1)))
    }
    if (config.panelCount > 1) {
        SectionLabel(stringResource(R.string.lbl_panel_index))
        OptionChips((0 until config.panelCount).map { it to (it + 1).toString() }, config.panelIndex) {
            onConfig(config.copy(panelIndex = it))
        }
    }

    HorizontalDivider(color = Color(0xFF2A2A30))
    ToggleRow(stringResource(R.string.tgl_decor), config.decor) { onConfig(config.copy(decor = it)) }
    if (config.decor) {
        EmojiPicker(config.decorEmoji) { onConfig(config.copy(decorEmoji = it)) }
    }
}

@Composable
private fun StyleTab(config: SignConfig, onConfig: (SignConfig) -> Unit) {
    SectionLabel(stringResource(R.string.lbl_fill))
    OptionChips(
        listOf(
            FillMode.SOLID to stringResource(R.string.fill_solid),
            FillMode.GRADIENT to stringResource(R.string.fill_gradient),
            FillMode.RAINBOW to stringResource(R.string.fill_rainbow),
            FillMode.CHROME to stringResource(R.string.fill_chrome),
            FillMode.FIRE to stringResource(R.string.fill_fire),
        ),
        config.fillMode,
    ) { onConfig(config.copy(fillMode = it)) }

    if (config.fillMode == FillMode.SOLID || config.fillMode == FillMode.GRADIENT) {
        val label = if (config.fillMode == FillMode.GRADIENT) R.string.lbl_color1 else R.string.lbl_text_color
        ColorRow(stringResource(label), config.color1) { onConfig(config.copy(color1 = it)) }
    }
    if (config.fillMode == FillMode.GRADIENT) {
        ColorRow(stringResource(R.string.lbl_color2), config.color2) { onConfig(config.copy(color2 = it)) }
        SectionLabel(stringResource(R.string.lbl_grad_dir))
        OptionChips(
            listOf(
                GradientDir.VERTICAL to stringResource(R.string.grad_vertical),
                GradientDir.HORIZONTAL to stringResource(R.string.grad_horizontal),
                GradientDir.DIAGONAL to stringResource(R.string.grad_diagonal),
            ),
            config.gradientDir,
        ) { onConfig(config.copy(gradientDir = it)) }
    }

    HorizontalDivider(color = Color(0xFF2A2A30))
    ToggleRow(stringResource(R.string.tgl_glow), config.glow) { onConfig(config.copy(glow = it)) }
    if (config.glow) {
        LabeledSlider(stringResource(R.string.lbl_glow), config.glowStrength, 0f..1f) {
            onConfig(config.copy(glowStrength = it))
        }
    }
    ToggleRow(stringResource(R.string.tgl_outline), config.outline) { onConfig(config.copy(outline = it)) }
    if (config.outline) {
        ColorRow(stringResource(R.string.lbl_outline_color), config.outlineColor) {
            onConfig(config.copy(outlineColor = it))
        }
        LabeledSlider(stringResource(R.string.lbl_outline_width), config.outlineWidth, 0.01f..0.15f) {
            onConfig(config.copy(outlineWidth = it))
        }
        ToggleRow(stringResource(R.string.tgl_outline_dots), config.outlineDots) { onConfig(config.copy(outlineDots = it)) }
    }
    HorizontalDivider(color = Color(0xFF2A2A30))
    ToggleRow(stringResource(R.string.tgl_3d), config.emboss3d) { onConfig(config.copy(emboss3d = it)) }
    ToggleRow(stringResource(R.string.tgl_wavy), config.wavy) { onConfig(config.copy(wavy = it)) }
    ToggleRow(stringResource(R.string.tgl_led), config.led) { onConfig(config.copy(led = it)) }
    ToggleRow(stringResource(R.string.tgl_color_cycle), config.colorCycle) { onConfig(config.copy(colorCycle = it)) }
    ToggleRow(stringResource(R.string.tgl_pulse), config.idlePulse) { onConfig(config.copy(idlePulse = it)) }
    ToggleRow(stringResource(R.string.tgl_sheen), config.sheen) { onConfig(config.copy(sheen = it)) }
    ToggleRow(stringResource(R.string.tgl_mirror), config.mirror) { onConfig(config.copy(mirror = it)) }
}

@Composable
private fun BackgroundTab(config: SignConfig, onConfig: (SignConfig) -> Unit) {
    SectionLabel(stringResource(R.string.lbl_background))
    OptionChips(
        listOf(
            BgMode.SOLID to stringResource(R.string.bg_solid),
            BgMode.GRADIENT to stringResource(R.string.bg_gradient),
            BgMode.RAINBOW to stringResource(R.string.bg_rainbow),
            BgMode.DISCO to stringResource(R.string.bg_disco),
            BgMode.PULSE to stringResource(R.string.bg_pulse),
        ),
        config.bgMode,
    ) { onConfig(config.copy(bgMode = it)) }

    when (config.bgMode) {
        BgMode.SOLID -> ColorRow(stringResource(R.string.lbl_color), config.bgColor1) {
            onConfig(config.copy(bgColor1 = it))
        }
        BgMode.GRADIENT, BgMode.PULSE -> {
            ColorRow(stringResource(R.string.lbl_color1), config.bgColor1) { onConfig(config.copy(bgColor1 = it)) }
            ColorRow(stringResource(R.string.lbl_color2), config.bgColor2) { onConfig(config.copy(bgColor2 = it)) }
        }
        BgMode.RAINBOW, BgMode.DISCO -> {}
    }
    if (config.bgAnimated) {
        LabeledSlider(stringResource(R.string.lbl_bg_speed), config.bgSpeed, 0f..1f) {
            onConfig(config.copy(bgSpeed = it))
        }
    }
}

@Composable
private fun EffectsTab(config: SignConfig, onConfig: (SignConfig) -> Unit) {
    SectionLabel(stringResource(R.string.lbl_effect))
    OptionChips(
        listOf(
            SignEffect.NONE to stringResource(R.string.fx_none),
            SignEffect.EMOJI_RAIN to stringResource(R.string.fx_emoji_rain),
            SignEffect.EMOJI_FLOAT to stringResource(R.string.fx_emoji_float),
            SignEffect.CONFETTI to stringResource(R.string.fx_confetti),
            SignEffect.SNOW to stringResource(R.string.fx_snow),
            SignEffect.FIREWORKS to stringResource(R.string.fx_fireworks),
        ),
        config.effect,
    ) { onConfig(config.copy(effect = it)) }

    if (config.effect == SignEffect.EMOJI_RAIN || config.effect == SignEffect.EMOJI_FLOAT) {
        SectionLabel(stringResource(R.string.lbl_emoji))
        EmojiPicker(config.effectEmoji) { onConfig(config.copy(effectEmoji = it)) }
    }
    if (config.effect != SignEffect.NONE) {
        LabeledSlider(stringResource(R.string.lbl_amount), config.effectAmount, 0f..1f) {
            onConfig(config.copy(effectAmount = it))
        }
        LabeledSlider(stringResource(R.string.lbl_speed), config.effectSpeed, 0f..1f) {
            onConfig(config.copy(effectSpeed = it))
        }
        SectionLabel(stringResource(R.string.lbl_layer))
        OptionChips(
            listOf(
                ParticleLayer.FRONT to stringResource(R.string.layer_front),
                ParticleLayer.BEHIND to stringResource(R.string.layer_behind),
                ParticleLayer.BOTH to stringResource(R.string.layer_both),
            ),
            config.effectLayer,
        ) { onConfig(config.copy(effectLayer = it)) }

        SectionLabel(stringResource(R.string.lbl_flow))
        OptionChips(
            listOf(
                ParticleDir.DEFAULT to stringResource(R.string.pdir_default),
                ParticleDir.DOWN to stringResource(R.string.dir_down),
                ParticleDir.UP to stringResource(R.string.dir_up),
                ParticleDir.LEFT to stringResource(R.string.dir_left),
                ParticleDir.RIGHT to stringResource(R.string.dir_right),
                ParticleDir.OUT to stringResource(R.string.pdir_out),
                ParticleDir.IN to stringResource(R.string.pdir_in),
                ParticleDir.MIXED to stringResource(R.string.pdir_mixed),
                ParticleDir.SWIRL to stringResource(R.string.pdir_swirl),
            ),
            config.effectDir,
        ) { onConfig(config.copy(effectDir = it)) }
        ToggleRow(stringResource(R.string.tgl_trails), config.particleTrails) { onConfig(config.copy(particleTrails = it)) }
    }
}

/**
 * Multi-select emoji picker: tap to add/remove emojis (each particle picks one at random),
 * or type any mix in the field for a fully custom rain.
 */
@Composable
private fun EmojiPicker(selected: String, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            EmojiChoices.forEach { e ->
                val isSelected = selected.contains(e)
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) PanelAccent.copy(alpha = 0.25f) else Color(0x1FFFFFFF))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) PanelAccent else Color(0x33FFFFFF),
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable {
                            onPick(if (isSelected) selected.replaceFirst(e, "") else selected + e)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(e, fontSize = 22.sp)
                }
            }
        }
        OutlinedTextField(
            value = selected,
            onValueChange = onPick,
            label = { Text(stringResource(R.string.lbl_emoji)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SavedTab(
    config: SignConfig,
    onConfig: (SignConfig) -> Unit,
    templates: List<Template>,
    onSaveTemplate: (String) -> Unit,
    onDeleteTemplate: (Template) -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onImport: (String) -> Unit,
) {
    SectionLabel(stringResource(R.string.lbl_save_template))
    var name by remember { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.hint_template_name)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        Button(onClick = { onSaveTemplate(name); name = "" }, enabled = name.isNotBlank()) {
            Text(stringResource(R.string.act_save))
        }
    }

    SectionLabel(stringResource(R.string.lbl_my_templates))
    if (templates.isEmpty()) {
        Text(stringResource(R.string.no_templates), fontSize = 13.sp, color = Color(0xFF9E9E9E))
    } else {
        templates.forEach { t ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(t.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = { onConfig(t.config.copy(brightnessBoost = config.brightnessBoost)) }) {
                    Text(stringResource(R.string.act_apply))
                }
                TextButton(onClick = { onDeleteTemplate(t) }) {
                    Text(stringResource(R.string.act_delete), color = Color(0xFFEF9A9A))
                }
            }
        }
    }

    HorizontalDivider(color = Color(0xFF2A2A30))
    SectionLabel(stringResource(R.string.lbl_share))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onShare) { Text(stringResource(R.string.act_share)) }
        OutlinedButton(onClick = onCopy) { Text(stringResource(R.string.act_copy)) }
    }

    SectionLabel(stringResource(R.string.lbl_import))
    var code by remember { mutableStateOf("") }
    OutlinedTextField(
        value = code,
        onValueChange = { code = it },
        label = { Text(stringResource(R.string.hint_paste_code)) },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
    Button(onClick = { onImport(code); code = "" }, enabled = code.isNotBlank()) {
        Text(stringResource(R.string.act_import))
    }
}

@Composable
private fun MotionTab(
    config: SignConfig,
    onConfig: (SignConfig) -> Unit,
    musicSet: Boolean,
    musicOn: Boolean,
    onPickMusic: () -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onRemoveMusic: () -> Unit,
) {
    SectionLabel(stringResource(R.string.lbl_motion))
    OptionChips(
        listOf(
            MotionMode.STATIC to stringResource(R.string.motion_static),
            MotionMode.SCROLL to stringResource(R.string.motion_scroll),
            MotionMode.BOUNCE to stringResource(R.string.motion_bounce),
        ),
        config.motion,
    ) { onConfig(config.copy(motion = it)) }

    if (config.motion != MotionMode.STATIC) {
        LabeledSlider(stringResource(R.string.lbl_speed), config.scrollSpeed, 0f..1f) {
            onConfig(config.copy(scrollSpeed = it))
        }
    }
    if (config.motion == MotionMode.SCROLL) {
        SectionLabel(stringResource(R.string.lbl_direction))
        OptionChips(
            listOf(
                ScrollDir.LEFT to stringResource(R.string.dir_left),
                ScrollDir.RIGHT to stringResource(R.string.dir_right),
                ScrollDir.UP to stringResource(R.string.dir_up),
                ScrollDir.DOWN to stringResource(R.string.dir_down),
            ),
            config.scrollDir,
        ) { onConfig(config.copy(scrollDir = it)) }
    }
    HorizontalDivider(color = Color(0xFF2A2A30))
    SectionLabel(stringResource(R.string.lbl_orientation))
    OptionChips(
        listOf(
            SignOrientation.LANDSCAPE to stringResource(R.string.orient_landscape),
            SignOrientation.PORTRAIT to stringResource(R.string.orient_portrait),
            SignOrientation.AUTO to stringResource(R.string.orient_auto),
        ),
        config.orientation,
    ) { onConfig(config.copy(orientation = it)) }
    HorizontalDivider(color = Color(0xFF2A2A30))
    ToggleRow(stringResource(R.string.tgl_flash), config.flash) { onConfig(config.copy(flash = it)) }
    Text(stringResource(R.string.flash_note), fontSize = 12.sp, color = Color(0xFF9E9E9E))
    ToggleRow(stringResource(R.string.tgl_beat), config.beat) { onConfig(config.copy(beat = it)) }
    Text(stringResource(R.string.beat_note), fontSize = 12.sp, color = Color(0xFF9E9E9E))

    HorizontalDivider(color = Color(0xFF2A2A30))
    SectionLabel(stringResource(R.string.lbl_music))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onPickMusic) {
            Text(stringResource(if (musicSet) R.string.act_change_music else R.string.act_pick_music))
        }
        if (musicSet) {
            Switch(checked = musicOn, onCheckedChange = onToggleMusic)
            TextButton(onClick = onRemoveMusic) { Text(stringResource(R.string.act_remove)) }
        }
    }
}

@Composable
private fun Footer(currentLanguage: String, onSetLanguage: (String) -> Unit, onOpenUrl: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SectionLabel(stringResource(R.string.lbl_language))
        val langs = listOf(
            LocaleStore.SYSTEM to stringResource(R.string.lang_system),
            "en" to "English",
            "zh-CN" to "中文",
            "ms" to "Bahasa Melayu",
        )
        OptionChips(langs, currentLanguage) { onSetLanguage(it) }
        Row(
            Modifier.clickable { onOpenUrl("https://www.dkly.net") },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.made_by), fontSize = 12.sp, color = Color(0xFF9E9E9E))
            Text("  ·  www.dkly.net", fontSize = 12.sp, color = PanelAccent, fontWeight = FontWeight.Medium)
        }
    }
}

// ---- Reusable building blocks ----

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFBDBDBD))
}

@Composable
private fun <T> OptionChips(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) ->
            FilterChip(selected = value == selected, onClick = { onSelect(value) }, label = { Text(label) })
        }
    }
}

/** A chip for an imported font: tap to select, long-press to delete. */
@Composable
private fun FontChip(label: String, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) PanelAccent.copy(alpha = 0.25f) else Color(0x1FFFFFFF))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) PanelAccent else Color(0x33FFFFFF),
                shape = RoundedCornerShape(8.dp),
            )
            .pointerInput(label) { detectTapGestures(onTap = { onClick() }, onLongPress = { onLongClick() }) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(label, fontSize = 14.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Switch(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, fontSize = 14.sp)
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Text(label, fontSize = 13.sp, color = Color(0xFFBDBDBD))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
        )
    }
}

/** A swatch palette plus a full HSV picker (saturation/value square + hue strip). */
@Composable
private fun ColorRow(label: String, selected: Long, onPick: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(label)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SwatchPalette.forEach { c ->
                val isSelected = c == selected
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) PanelAccent else Color(0x55FFFFFF),
                            shape = CircleShape,
                        )
                        .clickable { onPick(c) },
                )
            }
        }
        CustomColorPicker(selected, onPick)
    }
}

/**
 * Saturation/Value square + hue strip. HSV is kept in local state so dragging is smooth;
 * an external color change (swatch tap, preset) re-syncs it. The gesture is handled in a
 * single [awaitEachGesture] (down + drag) which reliably catches both taps and drags —
 * the previous two-detector approach could swallow taps.
 */
@Composable
private fun CustomColorPicker(selected: Long, onPick: (Long) -> Unit) {
    var h by remember { mutableFloatStateOf(0f) }
    var s by remember { mutableFloatStateOf(0f) }
    var v by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selected) {
        if (hsvToLong(h, s, v) != selected) {
            val hsv = longToHsv(selected)
            h = hsv[0]; s = hsv[1]; v = hsv[2]
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val base = Color.hsv(h, 1f, 1f)
        Canvas(
            Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun emit(p: Offset) {
                            s = (p.x / size.width).coerceIn(0f, 1f)
                            v = (1f - p.y / size.height).coerceIn(0f, 1f)
                            onPick(hsvToLong(h, s, v))
                        }
                        emit(down.position); down.consume()
                        do {
                            val e = awaitPointerEvent()
                            e.changes.firstOrNull()?.let { if (it.pressed) { emit(it.position); it.consume() } }
                        } while (e.changes.any { it.pressed })
                    }
                },
        ) {
            drawRect(Brush.horizontalGradient(listOf(Color.White, base)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val cx = s * size.width
            val cy = (1f - v) * size.height
            drawCircle(Color.Black, radius = 7.dp.toPx(), center = Offset(cx, cy), style = Stroke(4.dp.toPx()))
            drawCircle(Color.White, radius = 7.dp.toPx(), center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
        }
        Canvas(
            Modifier.fillMaxWidth().height(26.dp).clip(RoundedCornerShape(7.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun emit(p: Offset) {
                            h = (p.x / size.width).coerceIn(0f, 1f) * 360f
                            onPick(hsvToLong(h, s, v))
                        }
                        emit(down.position); down.consume()
                        do {
                            val e = awaitPointerEvent()
                            e.changes.firstOrNull()?.let { if (it.pressed) { emit(it.position); it.consume() } }
                        } while (e.changes.any { it.pressed })
                    }
                },
        ) {
            drawRect(Brush.horizontalGradient(HueStops))
            val cx = (h / 360f) * size.width
            drawRect(
                Color.White,
                topLeft = Offset(cx - 3.dp.toPx(), 0f),
                size = Size(6.dp.toPx(), size.height),
            )
        }
    }
}
