package net.dkly.cheerscroll

import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TextTab(
    config: SignConfig,
    onConfig: (SignConfig) -> Unit,
    customFonts: List<CustomFont>,
    typeface: (String) -> Typeface?,
    actions: EditorActions,
) {
    SectionCard(stringResource(R.string.lbl_font)) {
        // Built-in and imported fonts are one list, each written in itself.
        val builtIn = listOf(
            SignFont.SANS to stringResource(R.string.font_sans),
            SignFont.CONDENSED to stringResource(R.string.font_condensed),
            SignFont.SERIF to stringResource(R.string.font_serif),
            SignFont.MONO to stringResource(R.string.font_mono),
            SignFont.ROUNDED to stringResource(R.string.font_rounded),
            SignFont.HAND to stringResource(R.string.font_hand),
        ).map { (font, name) -> (font to "") to name }
        ChoiceChips(
            options = builtIn + customFonts.map { (SignFont.CUSTOM to it.id) to it.name },
            selected = config.font to if (config.font == SignFont.CUSTOM) config.customFontId else "",
            fontOf = { (font, id) -> FontFamily(signTypeface(font, false, typeface(id))) },
        ) { (font, id) -> onConfig(config.copy(font = font, customFontId = id)) }

        val current = customFonts.firstOrNull { config.font == SignFont.CUSTOM && it.id == config.customFontId }
        var removing by remember { mutableStateOf<CustomFont?>(null) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            IconTextButton(R.drawable.ic_add, stringResource(R.string.act_import_font), actions.importFont)
            if (current != null) TextButton(onClick = { removing = current }) {
                Text(stringResource(R.string.act_remove_font), color = MaterialTheme.colorScheme.error)
            }
        }
        removing?.let { font ->
            ConfirmDialog(
                stringResource(R.string.dlg_remove_font, font.name), stringResource(R.string.act_remove),
                onConfirm = { actions.deleteFont(font.id) }, onDismiss = { removing = null },
            )
        }

        // Only styles every Android font set can draw, so letters never turn into empty boxes.
        ChoiceChips(
            StylishText.safeStyles.filter { StylishText.isSupported(it) }.map { it to StylishText.apply("Abc", it) },
            config.textStyle,
            label = stringResource(R.string.lbl_text_style),
        ) { onConfig(config.copy(textStyle = it)) }
    }

    SectionCard(stringResource(R.string.lbl_format)) {
        LabeledSlider(stringResource(R.string.lbl_size), config.sizeFraction) { onConfig(config.copy(sizeFraction = it)) }
        LabeledSlider(stringResource(R.string.lbl_letter_spacing), config.letterSpacing, 0f..0.4f) {
            onConfig(config.copy(letterSpacing = it))
        }
        ToggleChips(
            Toggle(stringResource(R.string.tgl_bold), config.bold) { onConfig(config.copy(bold = it)) },
            Toggle(stringResource(R.string.tgl_caps), config.allCaps) { onConfig(config.copy(allCaps = it)) },
            Toggle(stringResource(R.string.tgl_vertical), config.verticalText) { onConfig(config.copy(verticalText = it)) },
        )
        // Alignment only shows once there is more than one line to line up.
        Reveal('\n' in config.text) {
            ChoiceChips(
                listOf(
                    TextAlignH.START to stringResource(R.string.align_start),
                    TextAlignH.CENTER to stringResource(R.string.align_center),
                    TextAlignH.END to stringResource(R.string.align_end),
                ),
                config.textAlign,
                label = stringResource(R.string.lbl_alignment),
            ) { onConfig(config.copy(textAlign = it)) }
        }
    }

    SectionCard(stringResource(R.string.lbl_highlight), note = stringResource(R.string.hint_highlight)) {
        PlainField(config.highlight) { onConfig(config.copy(highlight = it)) }
        Reveal(config.highlight.isNotBlank()) {
            ColorField(stringResource(R.string.lbl_color), config.highlightColor) { onConfig(config.copy(highlightColor = it)) }
            ToggleChips(
                Toggle(stringResource(R.string.tgl_highlight_glow), config.highlightGlow) { onConfig(config.copy(highlightGlow = it)) },
                Toggle(stringResource(R.string.tgl_highlight_dwell), config.highlightDwell) { onConfig(config.copy(highlightDwell = it)) },
            )
        }
    }

    SectionCard(stringResource(R.string.lbl_alt), note = stringResource(R.string.hint_alternate)) {
        PlainField(config.altText, stringResource(R.string.hint_alt)) {
            // Writing a second message is the request to use it; clearing it switches the swap off.
            val alternate = if (config.altText.isBlank() || it.isBlank()) it.isNotBlank() else config.alternate
            onConfig(config.copy(altText = it, alternate = alternate))
        }
        Reveal(config.altText.isNotBlank()) {
            ToggleRow(stringResource(R.string.tgl_alternate), config.alternate) { onConfig(config.copy(alternate = it)) }
        }
    }

    SectionCard(stringResource(R.string.lbl_countdown), note = stringResource(R.string.hint_countdown)) {
        ChoiceChips(
            listOf(
                Countdown.OFF to stringResource(R.string.cd_off),
                Countdown.S10 to stringResource(R.string.cd_s10),
                Countdown.S30 to stringResource(R.string.cd_s30),
                Countdown.M1 to stringResource(R.string.cd_m1),
                Countdown.M5 to stringResource(R.string.cd_m5),
                Countdown.MIDNIGHT to stringResource(R.string.cd_midnight),
            ),
            config.countdown,
        ) { onConfig(config.copy(countdown = it)) }
    }
}

@Composable
fun StyleTab(config: SignConfig, onConfig: (SignConfig) -> Unit) {
    SectionCard(stringResource(R.string.lbl_fill)) {
        TileGrid(
            listOf(
                FillMode.SOLID to stringResource(R.string.fill_solid),
                FillMode.GRADIENT to stringResource(R.string.fill_gradient),
                FillMode.RAINBOW to stringResource(R.string.fill_rainbow),
                FillMode.LETTERS to stringResource(R.string.fill_letters),
                FillMode.NEON to stringResource(R.string.fill_neon),
                FillMode.STRIPES to stringResource(R.string.fill_stripes),
                FillMode.GOLD to stringResource(R.string.fill_gold),
                FillMode.CHROME to stringResource(R.string.fill_chrome),
                FillMode.ICE to stringResource(R.string.fill_ice),
                FillMode.HOLO to stringResource(R.string.fill_holo),
                FillMode.FIRE to stringResource(R.string.fill_fire),
            ),
            config.fillMode,
            { onConfig(config.copy(fillMode = it)) },
        ) { mode -> Text("Aa", style = fillSample(mode, Color(config.color1), Color(config.color2))) }

        Reveal(config.fillMode.usesColor1) {
            val two = config.fillMode.usesColor2
            ColorField(stringResource(if (two) R.string.lbl_color1 else R.string.lbl_text_color), config.color1) {
                onConfig(config.copy(color1 = it))
            }
            if (two) ColorField(stringResource(R.string.lbl_color2), config.color2) { onConfig(config.copy(color2 = it)) }
        }
        Reveal(config.fillMode == FillMode.GRADIENT) {
            ChoiceChips(
                listOf(
                    GradientDir.VERTICAL to stringResource(R.string.grad_vertical),
                    GradientDir.HORIZONTAL to stringResource(R.string.grad_horizontal),
                    GradientDir.DIAGONAL to stringResource(R.string.grad_diagonal),
                ),
                config.gradientDir,
                label = stringResource(R.string.lbl_grad_dir),
            ) { onConfig(config.copy(gradientDir = it)) }
        }
    }

    SectionCard(null) {
        ToggleRow(stringResource(R.string.tgl_glow), config.glow) { onConfig(config.copy(glow = it)) }
        Reveal(config.glow) {
            LabeledSlider(stringResource(R.string.lbl_glow), config.glowStrength) { onConfig(config.copy(glowStrength = it)) }
        }
        ToggleRow(stringResource(R.string.tgl_outline), config.outline) { onConfig(config.copy(outline = it)) }
        Reveal(config.outline) {
            ColorField(stringResource(R.string.lbl_outline_color), config.outlineColor) { onConfig(config.copy(outlineColor = it)) }
            LabeledSlider(stringResource(R.string.lbl_outline_width), config.outlineWidth, 0.01f..0.15f) {
                onConfig(config.copy(outlineWidth = it))
            }
            ToggleRow(stringResource(R.string.tgl_outline_dots), config.outlineDots) { onConfig(config.copy(outlineDots = it)) }
        }
    }

    SectionCard(stringResource(R.string.lbl_finish)) {
        ToggleChips(
            Toggle(stringResource(R.string.tgl_led), config.led) { onConfig(config.copy(led = it)) },
            Toggle(stringResource(R.string.tgl_3d), config.emboss3d) { onConfig(config.copy(emboss3d = it)) },
            Toggle(stringResource(R.string.tgl_wavy), config.wavy) { onConfig(config.copy(wavy = it)) },
            Toggle(stringResource(R.string.tgl_sheen), config.sheen) { onConfig(config.copy(sheen = it)) },
            Toggle(stringResource(R.string.tgl_pulse), config.idlePulse) { onConfig(config.copy(idlePulse = it)) },
            Toggle(stringResource(R.string.tgl_color_cycle), config.colorCycle) { onConfig(config.copy(colorCycle = it)) },
            Toggle(stringResource(R.string.tgl_mirror), config.mirror) { onConfig(config.copy(mirror = it)) },
        )
    }
}

/** Sample lettering for a fill tile — a light stand-in for what the sign renderer bakes. */
private fun fillSample(mode: FillMode, c1: Color, c2: Color): TextStyle {
    val base = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Black)
    fun down(vararg argb: Long) = base.copy(brush = Brush.verticalGradient(argb.map { Color(it) }))
    return when (mode) {
        FillMode.SOLID -> base.copy(color = c1)
        FillMode.GRADIENT -> base.copy(brush = Brush.verticalGradient(listOf(c1, c2)))
        FillMode.RAINBOW -> base.copy(
            brush = Brush.horizontalGradient(listOf(Color(0xFFFF1744), Color(0xFFFFEA00), Color(0xFF00E676), Color(0xFF2979FF), Color(0xFFD500F9))),
        )
        FillMode.LETTERS -> base.copy(
            brush = Brush.horizontalGradient(0f to Color(0xFFFF5252), 0.52f to Color(0xFFFF5252), 0.52f to Color(0xFF40C4FF), 1f to Color(0xFF40C4FF)),
        )
        FillMode.NEON -> base.copy(color = c1, drawStyle = Stroke(4f), shadow = Shadow(c1, Offset.Zero, 14f))
        FillMode.STRIPES -> base.copy(
            brush = Brush.linearGradient(0f to c1, 0.5f to c1, 0.5f to c2, 1f to c2, start = Offset.Zero, end = Offset(11f, 11f), tileMode = TileMode.Repeated),
        )
        FillMode.GOLD -> down(0xFFFFF8DC, 0xFFFFD54F, 0xFFC98A12, 0xFFFFE9A3, 0xFFB87708)
        FillMode.CHROME -> down(0xFFFFFFFF, 0xFFAEB9C4, 0xFFFFFFFF, 0xFF5B6670, 0xFFE8EEF2)
        FillMode.ICE -> down(0xFFFFFFFF, 0xFFB3ECFF, 0xFF4FC3F7, 0xFFE1F5FE, 0xFF29A8E0)
        FillMode.HOLO -> base.copy(
            brush = Brush.horizontalGradient(listOf(Color(0xFFFF9AE0), Color(0xFFB39DFF), Color(0xFF8CF4FF), Color(0xFFB9FFCB), Color(0xFFFFF3A6))),
        )
        FillMode.FIRE -> down(0xFFFFF59D, 0xFFFFD54F, 0xFFFF9100, 0xFFFF3D00, 0xFFC62828)
    }
}

@Composable
fun BackgroundTab(config: SignConfig, onConfig: (SignConfig) -> Unit) {
    SectionCard(stringResource(R.string.lbl_background)) {
        TileGrid(
            listOf(
                BgMode.SOLID to stringResource(R.string.bg_solid),
                BgMode.GRADIENT to stringResource(R.string.bg_gradient),
                BgMode.STARS to stringResource(R.string.bg_stars),
                BgMode.AURORA to stringResource(R.string.bg_aurora),
                BgMode.SUNBURST to stringResource(R.string.bg_sunburst),
                BgMode.STRIPES to stringResource(R.string.bg_stripes),
                BgMode.DOTS to stringResource(R.string.bg_dots),
                BgMode.GRID to stringResource(R.string.bg_grid),
                BgMode.PULSE to stringResource(R.string.bg_pulse),
                BgMode.RAINBOW to stringResource(R.string.bg_rainbow),
                BgMode.DISCO to stringResource(R.string.bg_disco),
            ),
            config.bgMode,
            { onConfig(config.copy(bgMode = it)) },
        ) { mode -> Canvas(Modifier.fillMaxSize()) { drawSignBackground(config.copy(bgMode = mode), 1.7f) } }

        Reveal(config.bgMode.usesColor1) {
            val two = config.bgMode.usesColor2
            ColorField(stringResource(if (two) R.string.lbl_color1 else R.string.lbl_color), config.bgColor1) {
                onConfig(config.copy(bgColor1 = it))
            }
            if (two) ColorField(stringResource(R.string.lbl_color2), config.bgColor2) { onConfig(config.copy(bgColor2 = it)) }
        }
        Reveal(config.bgAnimated) {
            LabeledSlider(stringResource(R.string.lbl_bg_speed), config.bgSpeed) { onConfig(config.copy(bgSpeed = it)) }
        }
    }
}

@Composable
fun EffectsTab(config: SignConfig, onConfig: (SignConfig) -> Unit) {
    SectionCard(stringResource(R.string.tab_effects)) {
        ChoiceChips(
            listOf(
                SignEffect.NONE to stringResource(R.string.fx_none),
                SignEffect.EMOJI_RAIN to stringResource(R.string.fx_emoji_rain),
                SignEffect.EMOJI_FLOAT to stringResource(R.string.fx_emoji_float),
                SignEffect.CONFETTI to stringResource(R.string.fx_confetti),
                SignEffect.SPARKLES to stringResource(R.string.fx_sparkles),
                SignEffect.HEARTS to stringResource(R.string.fx_hearts),
                SignEffect.PETALS to stringResource(R.string.fx_petals),
                SignEffect.BUBBLES to stringResource(R.string.fx_bubbles),
                SignEffect.SNOW to stringResource(R.string.fx_snow),
                SignEffect.FIREWORKS to stringResource(R.string.fx_fireworks),
            ),
            config.effect,
        ) { onConfig(config.copy(effect = it)) }
        Reveal(config.effect.usesEmoji) {
            EmojiPicker(config.effectEmoji) { onConfig(config.copy(effectEmoji = it)) }
        }
    }

    Reveal(config.effect != SignEffect.NONE) {
        SectionCard(stringResource(R.string.lbl_adjust)) {
            LabeledSlider(stringResource(R.string.lbl_amount), config.effectAmount) { onConfig(config.copy(effectAmount = it)) }
            LabeledSlider(stringResource(R.string.lbl_speed), config.effectSpeed) { onConfig(config.copy(effectSpeed = it)) }
            ChoiceChips(
                listOf(
                    ParticleLayer.FRONT to stringResource(R.string.layer_front),
                    ParticleLayer.BEHIND to stringResource(R.string.layer_behind),
                    ParticleLayer.BOTH to stringResource(R.string.layer_both),
                ),
                config.effectLayer,
                label = stringResource(R.string.lbl_layer),
            ) { onConfig(config.copy(effectLayer = it)) }
            // Fireworks always burst outwards, so a direction would do nothing.
            if (config.effect != SignEffect.FIREWORKS) ChoiceChips(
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
                label = stringResource(R.string.lbl_flow),
            ) { onConfig(config.copy(effectDir = it)) }
            ToggleRow(stringResource(R.string.tgl_trails), config.particleTrails) { onConfig(config.copy(particleTrails = it)) }
        }
    }

    SectionCard(null) {
        ToggleRow(stringResource(R.string.tgl_decor), config.decor) { onConfig(config.copy(decor = it)) }
        Reveal(config.decor) { EmojiPicker(config.decorEmoji) { onConfig(config.copy(decorEmoji = it)) } }
    }
}

@Composable
fun MotionTab(config: SignConfig, onConfig: (SignConfig) -> Unit) {
    SectionCard(stringResource(R.string.lbl_motion)) {
        ChoiceChips(
            listOf(
                MotionMode.STATIC to stringResource(R.string.motion_static),
                MotionMode.SCROLL to stringResource(R.string.motion_scroll),
                MotionMode.BOUNCE to stringResource(R.string.motion_bounce),
            ),
            config.motion,
        ) { onConfig(config.copy(motion = it)) }
        Reveal(config.motion != MotionMode.STATIC) {
            LabeledSlider(stringResource(R.string.lbl_speed), config.scrollSpeed) { onConfig(config.copy(scrollSpeed = it)) }
        }
        Reveal(config.motion == MotionMode.SCROLL) {
            ChoiceChips(
                listOf(
                    ScrollDir.LEFT to stringResource(R.string.dir_left),
                    ScrollDir.RIGHT to stringResource(R.string.dir_right),
                    ScrollDir.UP to stringResource(R.string.dir_up),
                    ScrollDir.DOWN to stringResource(R.string.dir_down),
                ),
                config.scrollDir,
                label = stringResource(R.string.lbl_direction),
            ) { onConfig(config.copy(scrollDir = it)) }
        }
    }
    SectionCard(stringResource(R.string.lbl_orientation)) {
        ChoiceChips(
            listOf(
                SignOrientation.LANDSCAPE to stringResource(R.string.orient_landscape),
                SignOrientation.PORTRAIT to stringResource(R.string.orient_portrait),
                SignOrientation.AUTO to stringResource(R.string.orient_auto),
            ),
            config.orientation,
        ) { onConfig(config.copy(orientation = it)) }
    }
    SectionCard(stringResource(R.string.lbl_rhythm)) {
        ToggleRow(stringResource(R.string.tgl_beat), config.beat, stringResource(R.string.beat_note)) { onConfig(config.copy(beat = it)) }
        ToggleRow(stringResource(R.string.tgl_shake), config.shake, stringResource(R.string.shake_note)) { onConfig(config.copy(shake = it)) }
        ToggleRow(stringResource(R.string.tgl_flash), config.flash, stringResource(R.string.flash_note)) { onConfig(config.copy(flash = it)) }
    }
}

@Composable
fun MoreTab(config: SignConfig, onConfig: (SignConfig) -> Unit, state: EditorState, actions: EditorActions) {
    SectionCard(stringResource(R.string.lbl_share)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            IconTextButton(R.drawable.ic_background, stringResource(R.string.act_share_picture), actions.sharePicture)
            OutlinedButton(onClick = actions.shareCode) { Text(stringResource(R.string.act_share)) }
            OutlinedButton(onClick = actions.copyCode) { Text(stringResource(R.string.act_copy)) }
        }
        var code by remember { mutableStateOf("") }
        FieldLabel(stringResource(R.string.lbl_import))
        PlainField(code, stringResource(R.string.hint_paste_code)) { code = it }
        Reveal(code.isNotBlank()) {
            OutlinedButton(onClick = { actions.importCode(code); code = "" }) { Text(stringResource(R.string.act_import)) }
        }
    }

    SectionCard(stringResource(R.string.lbl_group), note = stringResource(R.string.hint_group)) {
        val justOne = stringResource(R.string.group_one)
        ChoiceChips(
            (1..6).map { it to if (it == 1) justOne else it.toString() },
            config.panelCount,
            label = stringResource(R.string.lbl_panel),
        ) { onConfig(config.copy(panelCount = it, panelIndex = config.panelIndex.coerceAtMost(it - 1))) }
        Reveal(config.panelCount > 1) {
            ChoiceChips(
                (0 until config.panelCount).map { it to (it + 1).toString() },
                config.panelIndex,
                label = stringResource(R.string.lbl_panel_index),
            ) { onConfig(config.copy(panelIndex = it)) }
        }
    }

    SectionCard(stringResource(R.string.lbl_music)) {
        if (state.musicSet) ToggleRow(stringResource(R.string.lbl_music), state.musicOn, onChange = actions.setMusicOn)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = actions.pickMusic) {
                Text(stringResource(if (state.musicSet) R.string.act_change_music else R.string.act_pick_music))
            }
            if (state.musicSet) TextButton(onClick = actions.removeMusic) { Text(stringResource(R.string.act_remove)) }
        }
    }

    SectionCard(stringResource(R.string.lbl_screen)) {
        ToggleRow(stringResource(R.string.tgl_brightness), config.brightnessBoost, stringResource(R.string.brightness_note)) {
            onConfig(config.copy(brightnessBoost = it))
        }
        ChoiceChips(
            LocaleStore.languages.map { (tag, name) -> tag to if (tag == LocaleStore.SYSTEM) stringResource(R.string.lang_system) else name },
            state.language,
            label = stringResource(R.string.lbl_language),
            onSelect = actions.setLanguage,
        )
    }

    var reading by rememberSaveable { mutableStateOf<LegalPage?>(null) }
    SectionCard(stringResource(R.string.lbl_legal)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LegalPage.entries.forEach { page ->
                OutlinedButton(onClick = { reading = page }) { Text(stringResource(page.title)) }
            }
        }
    }
    reading?.let { LegalDialog(it) { reading = null } }

    TextButton(
        onClick = { actions.openUrl("https://www.dkly.net") },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("${stringResource(R.string.made_by)}  ·  www.dkly.net") }
}

@Composable
private fun PlainField(value: String, label: String? = null, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = label?.let { { Text(it) } },
        singleLine = true,
        shape = FieldShape,
        modifier = Modifier.fillMaxWidth(),
    )
}
