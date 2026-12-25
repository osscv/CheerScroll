package net.dkly.cheerscroll

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists a [SignConfig] to [SharedPreferences] as individual primitive keys.
 *
 * One key per field (no serialization library) keeps the whole thing dependency-free and
 * trivially forward/backward compatible: a missing key falls back to the default, so adding
 * fields never breaks an existing install. A small migration maps the old `scroll` boolean
 * onto the newer [MotionMode].
 */
class ConfigStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** True until the first sign is saved — a brand-new user, who should land in the editor. */
    val isFirstRun: Boolean get() = !prefs.contains(K_TEXT)

    fun load(): SignConfig {
        val d = SignConfig()
        return SignConfig(
            text = prefs.getString(K_TEXT, d.text) ?: d.text,
            textStyle = prefs.enum(K_TEXTSTYLE, d.textStyle),
            altText = prefs.getString(K_ALT_TEXT, d.altText) ?: d.altText,
            alternate = prefs.getBoolean(K_ALTERNATE, d.alternate),
            countdown = prefs.enum(K_COUNTDOWN, d.countdown),
            panelCount = prefs.getInt(K_PANEL_COUNT, d.panelCount),
            panelIndex = prefs.getInt(K_PANEL_INDEX, d.panelIndex),
            font = prefs.enum(K_FONT, d.font),
            customFontId = prefs.getString(K_CUSTOM_FONT, d.customFontId) ?: d.customFontId,
            bold = prefs.getBoolean(K_BOLD, d.bold),
            allCaps = prefs.getBoolean(K_CAPS, d.allCaps),
            letterSpacing = prefs.getFloat(K_SPACING, d.letterSpacing),
            sizeFraction = prefs.getFloat(K_SIZE, d.sizeFraction),
            textAlign = prefs.enum(K_ALIGN, d.textAlign),
            verticalText = prefs.getBoolean(K_VERTICAL, d.verticalText),
            decor = prefs.getBoolean(K_DECOR, d.decor),
            decorEmoji = prefs.getString(K_DECOR_EMOJI, d.decorEmoji) ?: d.decorEmoji,
            highlight = prefs.getString(K_HL, d.highlight) ?: d.highlight,
            highlightColor = prefs.getLong(K_HL_COLOR, d.highlightColor),
            highlightGlow = prefs.getBoolean(K_HL_GLOW, d.highlightGlow),
            highlightDwell = prefs.getBoolean(K_HL_DWELL, d.highlightDwell),
            fillMode = prefs.enum(K_FILL, d.fillMode),
            gradientDir = prefs.enum(K_GRAD_DIR, d.gradientDir),
            color1 = prefs.getLong(K_COLOR1, d.color1),
            color2 = prefs.getLong(K_COLOR2, d.color2),
            glow = prefs.getBoolean(K_GLOW, d.glow),
            glowStrength = prefs.getFloat(K_GLOW_STR, d.glowStrength),
            outline = prefs.getBoolean(K_OUTLINE, d.outline),
            outlineColor = prefs.getLong(K_OUTLINE_COLOR, d.outlineColor),
            outlineWidth = prefs.getFloat(K_OUTLINE_W, d.outlineWidth),
            outlineDots = prefs.getBoolean(K_OUTLINE_DOTS, d.outlineDots),
            emboss3d = prefs.getBoolean(K_EMBOSS, d.emboss3d),
            wavy = prefs.getBoolean(K_WAVY, d.wavy),
            led = prefs.getBoolean(K_LED, d.led),
            mirror = prefs.getBoolean(K_MIRROR, d.mirror),
            colorCycle = prefs.getBoolean(K_CYCLE, d.colorCycle),
            idlePulse = prefs.getBoolean(K_PULSE, d.idlePulse),
            sheen = prefs.getBoolean(K_SHEEN, d.sheen),
            beat = prefs.getBoolean(K_BEAT, d.beat),
            shake = prefs.getBoolean(K_SHAKE, d.shake),
            bgMode = prefs.enum(K_BG, d.bgMode),
            bgColor1 = prefs.getLong(K_BG1, d.bgColor1),
            bgColor2 = prefs.getLong(K_BG2, d.bgColor2),
            bgSpeed = prefs.getFloat(K_BG_SPEED, d.bgSpeed),
            effect = prefs.enum(K_EFFECT, d.effect),
            effectEmoji = prefs.getString(K_EMOJI, d.effectEmoji) ?: d.effectEmoji,
            effectAmount = prefs.getFloat(K_EFFECT_AMT, d.effectAmount),
            effectSpeed = prefs.getFloat(K_EFFECT_SPD, d.effectSpeed),
            effectLayer = prefs.enum(K_EFFECT_LAYER, d.effectLayer),
            effectDir = prefs.enum(K_EFFECT_DIR, d.effectDir),
            particleTrails = prefs.getBoolean(K_TRAILS, d.particleTrails),
            motion = loadMotion(d.motion),
            scrollSpeed = prefs.getFloat(K_SPEED, d.scrollSpeed),
            scrollDir = prefs.enum(K_DIR, d.scrollDir),
            flash = prefs.getBoolean(K_FLASH, d.flash),
            orientation = prefs.enum(K_ORIENT, d.orientation),
            brightnessBoost = prefs.getBoolean(K_BRIGHT, d.brightnessBoost),
        )
    }

    fun save(cfg: SignConfig) {
        prefs.edit()
            .putString(K_TEXT, cfg.text)
            .putString(K_TEXTSTYLE, cfg.textStyle.name)
            .putString(K_ALT_TEXT, cfg.altText)
            .putBoolean(K_ALTERNATE, cfg.alternate)
            .putString(K_COUNTDOWN, cfg.countdown.name)
            .putInt(K_PANEL_COUNT, cfg.panelCount)
            .putInt(K_PANEL_INDEX, cfg.panelIndex)
            .putString(K_FONT, cfg.font.name)
            .putString(K_CUSTOM_FONT, cfg.customFontId)
            .putBoolean(K_BOLD, cfg.bold)
            .putBoolean(K_CAPS, cfg.allCaps)
            .putFloat(K_SPACING, cfg.letterSpacing)
            .putFloat(K_SIZE, cfg.sizeFraction)
            .putString(K_ALIGN, cfg.textAlign.name)
            .putBoolean(K_VERTICAL, cfg.verticalText)
            .putBoolean(K_DECOR, cfg.decor)
            .putString(K_DECOR_EMOJI, cfg.decorEmoji)
            .putString(K_HL, cfg.highlight)
            .putLong(K_HL_COLOR, cfg.highlightColor)
            .putBoolean(K_HL_GLOW, cfg.highlightGlow)
            .putBoolean(K_HL_DWELL, cfg.highlightDwell)
            .putString(K_FILL, cfg.fillMode.name)
            .putString(K_GRAD_DIR, cfg.gradientDir.name)
            .putLong(K_COLOR1, cfg.color1)
            .putLong(K_COLOR2, cfg.color2)
            .putBoolean(K_GLOW, cfg.glow)
            .putFloat(K_GLOW_STR, cfg.glowStrength)
            .putBoolean(K_OUTLINE, cfg.outline)
            .putLong(K_OUTLINE_COLOR, cfg.outlineColor)
            .putFloat(K_OUTLINE_W, cfg.outlineWidth)
            .putBoolean(K_OUTLINE_DOTS, cfg.outlineDots)
            .putBoolean(K_EMBOSS, cfg.emboss3d)
            .putBoolean(K_WAVY, cfg.wavy)
            .putBoolean(K_LED, cfg.led)
            .putBoolean(K_MIRROR, cfg.mirror)
            .putBoolean(K_CYCLE, cfg.colorCycle)
            .putBoolean(K_PULSE, cfg.idlePulse)
            .putBoolean(K_SHEEN, cfg.sheen)
            .putBoolean(K_BEAT, cfg.beat)
            .putBoolean(K_SHAKE, cfg.shake)
            .putString(K_BG, cfg.bgMode.name)
            .putLong(K_BG1, cfg.bgColor1)
            .putLong(K_BG2, cfg.bgColor2)
            .putFloat(K_BG_SPEED, cfg.bgSpeed)
            .putString(K_EFFECT, cfg.effect.name)
            .putString(K_EMOJI, cfg.effectEmoji)
            .putFloat(K_EFFECT_AMT, cfg.effectAmount)
            .putFloat(K_EFFECT_SPD, cfg.effectSpeed)
            .putString(K_EFFECT_LAYER, cfg.effectLayer.name)
            .putString(K_EFFECT_DIR, cfg.effectDir.name)
            .putBoolean(K_TRAILS, cfg.particleTrails)
            .putString(K_MOTION, cfg.motion.name)
            .putFloat(K_SPEED, cfg.scrollSpeed)
            .putString(K_DIR, cfg.scrollDir.name)
            .putBoolean(K_FLASH, cfg.flash)
            .putString(K_ORIENT, cfg.orientation.name)
            .putBoolean(K_BRIGHT, cfg.brightnessBoost)
            .apply()
    }

    private fun loadMotion(default: MotionMode): MotionMode {
        prefs.getString(K_MOTION, null)?.let {
            return runCatching { MotionMode.valueOf(it) }.getOrDefault(default)
        }
        // Migrate the legacy boolean if present.
        if (prefs.contains(K_SCROLL_LEGACY)) {
            return if (prefs.getBoolean(K_SCROLL_LEGACY, true)) MotionMode.SCROLL else MotionMode.STATIC
        }
        return default
    }

    private inline fun <reified T : Enum<T>> SharedPreferences.enum(key: String, default: T): T {
        val name = getString(key, null) ?: return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    private companion object {
        const val PREFS = "cheerscroll_sign"
        const val K_TEXT = "text"
        const val K_TEXTSTYLE = "textStyle"
        const val K_ALT_TEXT = "altText"
        const val K_ALTERNATE = "alternate"
        const val K_COUNTDOWN = "countdown"
        const val K_PANEL_COUNT = "panelCount"
        const val K_PANEL_INDEX = "panelIndex"
        const val K_FONT = "font"
        const val K_CUSTOM_FONT = "customFont"
        const val K_BOLD = "bold"
        const val K_CAPS = "caps"
        const val K_SPACING = "spacing"
        const val K_SIZE = "size"
        const val K_ALIGN = "align"
        const val K_VERTICAL = "vertical"
        const val K_DECOR = "decor"
        const val K_DECOR_EMOJI = "decorEmoji"
        const val K_HL = "hl"
        const val K_HL_COLOR = "hlColor"
        const val K_HL_GLOW = "hlGlow"
        const val K_HL_DWELL = "hlDwell"
        const val K_LED = "led"
        const val K_MIRROR = "mirror"
        const val K_CYCLE = "cycle"
        const val K_PULSE = "pulse"
        const val K_TRAILS = "trails"
        const val K_SHEEN = "sheen"
        const val K_BEAT = "beat"
        const val K_SHAKE = "shake"
        const val K_ORIENT = "orient"
        const val K_FILL = "fill"
        const val K_GRAD_DIR = "gradDir"
        const val K_COLOR1 = "color1"
        const val K_COLOR2 = "color2"
        const val K_GLOW = "glow"
        const val K_GLOW_STR = "glowStr"
        const val K_OUTLINE = "outline"
        const val K_OUTLINE_COLOR = "outlineColor"
        const val K_OUTLINE_W = "outlineW"
        const val K_OUTLINE_DOTS = "outlineDots"
        const val K_EMBOSS = "emboss3d"
        const val K_WAVY = "wavy"
        const val K_BG = "bg"
        const val K_BG1 = "bg1"
        const val K_BG2 = "bg2"
        const val K_BG_SPEED = "bgSpeed"
        const val K_EFFECT = "effect"
        const val K_EMOJI = "emoji"
        const val K_EFFECT_AMT = "effectAmt"
        const val K_EFFECT_SPD = "effectSpd"
        const val K_EFFECT_LAYER = "effectLayer"
        const val K_EFFECT_DIR = "effectDir"
        const val K_MOTION = "motion"
        const val K_SCROLL_LEGACY = "scroll"
        const val K_SPEED = "speed"
        const val K_DIR = "dir"
        const val K_FLASH = "flash"
        const val K_BRIGHT = "bright"
    }
}
