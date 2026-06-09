package net.dkly.cheerscroll

import androidx.compose.runtime.Immutable

/** How the glyphs themselves are painted. These are mutually exclusive. */
enum class FillMode { SOLID, GRADIENT, RAINBOW, CHROME, FIRE }

/** Direction of a two-stop gradient fill. */
enum class GradientDir { VERTICAL, HORIZONTAL, DIAGONAL }

/**
 * Font family, mapped to a platform [android.graphics.Typeface] in the renderer.
 * [CUSTOM] uses a user-imported font file. Non-Latin scripts (Chinese, etc.) fall back
 * to the system CJK font automatically, so any family still renders 中文 / العربية / etc.
 */
enum class SignFont { SANS, CONDENSED, SERIF, MONO, ROUNDED, HAND, CUSTOM }

/** Background style behind the text. RAINBOW / DISCO / PULSE animate over time. */
enum class BgMode { SOLID, GRADIENT, RAINBOW, DISCO, PULSE }

/** A fun particle overlay drawn over the sign. */
enum class SignEffect { NONE, EMOJI_RAIN, EMOJI_FLOAT, CONFETTI, SNOW, FIREWORKS }

/** Whether the particle effect draws in front of the text, behind it, or split across both. */
enum class ParticleLayer { FRONT, BEHIND, BOTH }

/**
 * Direction/pattern the particles travel. DEFAULT keeps each effect's natural flow (rain falls,
 * rising floats up); the rest override it for creative mixes (sideways, explode out, swirl…).
 */
enum class ParticleDir { DEFAULT, DOWN, UP, LEFT, RIGHT, OUT, IN, MIXED, SWIRL }

/** How the sign holds its orientation. PORTRAIT/AUTO enable tall vertical banners. */
enum class SignOrientation { LANDSCAPE, PORTRAIT, AUTO }

/** How the text is presented over time. */
enum class MotionMode { STATIC, SCROLL, BOUNCE }

/** Direction the text travels when scrolling (horizontal or vertical). */
enum class ScrollDir { LEFT, RIGHT, UP, DOWN }

val ScrollDir.isVertical: Boolean get() = this == ScrollDir.UP || this == ScrollDir.DOWN

/** Horizontal alignment of each line within a multi-line block. */
enum class TextAlignH { START, CENTER, END }

/**
 * A complete, self-contained description of a sign.
 *
 * Effects are modelled as composable layers (a fill mode plus independent glow / outline)
 * rather than one flat enum, so combinations like "rainbow + glow + outline" are
 * expressible with few controls.
 *
 * Colors are ARGB [Long] (e.g. 0xFFFFEB3B) and normalized 0f..1f fractions (size, speed,
 * strengths) are mapped to real pixels by the renderer against the actual screen size, so a
 * sign looks consistent across phones and tablets. The whole object persists to
 * SharedPreferences without any serialization library.
 */
@Immutable
data class SignConfig(
    // --- Text ---
    val text: String = "LET'S GO!",
    val textStyle: TextStyleFx = TextStyleFx.NORMAL,  // stylish unicode transform
    // Call-and-response: auto-swap between [text] and [altText] every few seconds.
    val altText: String = "",
    val alternate: Boolean = false,
    // Group banner: spell one slogan across N phones — this phone shows panel [panelIndex] of [panelCount].
    val panelCount: Int = 1,
    val panelIndex: Int = 0,
    val font: SignFont = SignFont.SANS,
    val customFontId: String = "",      // which imported font to use when font == CUSTOM
    val bold: Boolean = true,
    val allCaps: Boolean = true,
    val letterSpacing: Float = 0.04f,   // em
    val sizeFraction: Float = 0.62f,    // fraction of screen height the text band fills
    val textAlign: TextAlignH = TextAlignH.CENTER,
    val verticalText: Boolean = false,  // stack glyphs top-to-bottom (vertical banner)
    // Neon corner stickers (decorative emoji in the corners).
    val decor: Boolean = false,
    val decorEmoji: String = "❤️",

    // --- Highlight: emphasize a phrase (e.g. a name) in its own color ---
    val highlight: String = "",         // phrase within [text] to emphasize; blank = none
    val highlightColor: Long = 0xFFFF4081,
    val highlightGlow: Boolean = true,  // extra bloom on the highlighted phrase
    val highlightDwell: Boolean = false, // linger when the phrase reaches center (horizontal scroll)

    // --- Fill ---
    val fillMode: FillMode = FillMode.SOLID,
    val gradientDir: GradientDir = GradientDir.VERTICAL,
    val color1: Long = 0xFFFFEB3B,      // primary / gradient start
    val color2: Long = 0xFFFF5722,      // gradient end

    // --- Layers ---
    val glow: Boolean = true,
    val glowStrength: Float = 0.55f,    // 0..1
    val outline: Boolean = false,
    val outlineColor: Long = 0xFF000000,
    val outlineWidth: Float = 0.06f,    // fraction of text size
    val outlineDots: Boolean = false,   // render the outline as a dotted stroke

    // --- Render style ---
    val emboss3d: Boolean = false,      // layered 3D extrude (text emblem)
    val wavy: Boolean = false,          // per-letter bobbing baseline
    val led: Boolean = false,           // render the text as a glowing LED dot-matrix
    val mirror: Boolean = false,        // flip horizontally (hold behind glass)
    val colorCycle: Boolean = false,    // animate the text colour through the spectrum
    val idlePulse: Boolean = false,     // gentle "breathing" glow + scale (lightstick at rest)
    val sheen: Boolean = false,         // glossy light streak gliding across the text
    val beat: Boolean = false,          // tap-the-beat: pump on the tapped tempo
    val shake: Boolean = false,         // shake the phone to fire a confetti burst

    // --- Background ---
    val bgMode: BgMode = BgMode.SOLID,
    val bgColor1: Long = 0xFF000000,
    val bgColor2: Long = 0xFF1A237E,
    val bgSpeed: Float = 0.5f,          // animation rate for RAINBOW / DISCO / PULSE

    // --- Fun particle effect ---
    val effect: SignEffect = SignEffect.NONE,
    val effectEmoji: String = "🎉",     // one or more emojis; each particle picks one at random
    val effectAmount: Float = 0.5f,     // particle density 0..1
    val effectSpeed: Float = 0.5f,      // particle speed 0..1 (slow..fast)
    val effectLayer: ParticleLayer = ParticleLayer.FRONT,
    val effectDir: ParticleDir = ParticleDir.DEFAULT,
    val particleTrails: Boolean = false,  // glowing comet streak behind each particle

    // --- Motion ---
    val motion: MotionMode = MotionMode.SCROLL,
    val scrollSpeed: Float = 0.45f,     // 0..1
    val scrollDir: ScrollDir = ScrollDir.LEFT,
    val flash: Boolean = false,

    // --- Display ---
    val orientation: SignOrientation = SignOrientation.LANDSCAPE,
    val brightnessBoost: Boolean = false,
) {
    /** True when the background style animates over time. */
    val bgAnimated: Boolean
        get() = bgMode == BgMode.RAINBOW || bgMode == BgMode.DISCO || bgMode == BgMode.PULSE

    /** True when any per-frame animation needs to run (drives the frame loop). */
    val isAnimated: Boolean
        get() = motion != MotionMode.STATIC || flash || effect != SignEffect.NONE ||
            bgAnimated || colorCycle || idlePulse || sheen || beat
}

/** A handy set of emojis for the particle effect picker. */
val EmojiChoices: List<String> = listOf(
    "🎉", "🧧", "❤️", "⭐", "🔥", "🎈", "❄️", "💯",
    "👑", "🌟", "🎶", "💖", "🍀", "🎁", "⚽", "🏀",
    "🌸", "✨", "💜", "🤍",
)

/** A curated, vivid palette for both text and backgrounds. */
val SwatchPalette: List<Long> = listOf(
    0xFFFFFFFF, 0xFF000000, 0xFFFFEB3B, 0xFFFFC107,
    0xFFFF9800, 0xFFFF5722, 0xFFF44336, 0xFFE91E63,
    0xFF9C27B0, 0xFF673AB7, 0xFF3F51B5, 0xFF2196F3,
    0xFF03A9F4, 0xFF00BCD4, 0xFF009688, 0xFF4CAF50,
    0xFF8BC34A, 0xFFCDDC39, 0xFF795548, 0xFF607D8B,
)

/** A named, ready-to-use sign the user can apply with one tap. */
data class Preset(val name: String, val config: SignConfig)

/**
 * Built-in presets. Each is a full config so applying one is just a state swap.
 * They deliberately span the feature space (solid/gradient/rainbow, glow, scroll/bounce/static,
 * several fonts and gradient directions) so tapping through them doubles as a feature tour.
 */
val Presets: List<Preset> = listOf(
    Preset(
        "Stadium",
        SignConfig(
            text = "LET'S GO!",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.SOLID, color1 = 0xFFFFEB3B,
            glow = true, glowStrength = 0.5f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF000000,
            motion = MotionMode.SCROLL, scrollSpeed = 0.45f, scrollDir = ScrollDir.LEFT,
        ),
    ),
    Preset(
        "Neon Night",
        SignConfig(
            text = "FANTASTIC!",
            font = SignFont.CONDENSED, bold = true, allCaps = true,
            fillMode = FillMode.SOLID, color1 = 0xFFFF2D95,
            glow = true, glowStrength = 0.85f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF05010F,
            motion = MotionMode.SCROLL, scrollSpeed = 0.4f,
        ),
    ),
    Preset(
        "Pride",
        SignConfig(
            text = "LOVE WINS",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.RAINBOW,
            glow = true, glowStrength = 0.35f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF000000,
            motion = MotionMode.SCROLL, scrollSpeed = 0.4f,
        ),
    ),
    Preset(
        "Golden Hour",
        SignConfig(
            text = "HAPPY\nBIRTHDAY",
            font = SignFont.SERIF, bold = true, allCaps = true,
            fillMode = FillMode.GRADIENT, gradientDir = GradientDir.VERTICAL,
            color1 = 0xFFFFF176, color2 = 0xFFFF8F00,
            glow = true, glowStrength = 0.5f,
            bgMode = BgMode.GRADIENT, bgColor1 = 0xFF1A0E00, bgColor2 = 0xFF4E2A00,
            motion = MotionMode.STATIC,
        ),
    ),
    Preset(
        "Marry Me",
        SignConfig(
            text = "Marry Me?",
            font = SignFont.HAND, bold = true, allCaps = false,
            fillMode = FillMode.SOLID, color1 = 0xFFFFFFFF,
            glow = true, glowStrength = 0.7f,
            bgMode = BgMode.GRADIENT, bgColor1 = 0xFF3A0A12, bgColor2 = 0xFF7A0A1E,
            motion = MotionMode.SCROLL, scrollSpeed = 0.28f,
        ),
    ),
    Preset(
        "Pickup",
        SignConfig(
            text = "WELCOME HOME",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.SOLID, color1 = 0xFF00E5FF,
            glow = false,
            outline = true, outlineColor = 0xFF003C46, outlineWidth = 0.05f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFFFFFFFF,
            motion = MotionMode.STATIC,
        ),
    ),
    Preset(
        "Bounce",
        SignConfig(
            text = "GO TEAM!",
            font = SignFont.ROUNDED, bold = true, allCaps = true,
            fillMode = FillMode.GRADIENT, gradientDir = GradientDir.HORIZONTAL,
            color1 = 0xFF00E676, color2 = 0xFF2979FF,
            glow = true, glowStrength = 0.5f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF000000,
            motion = MotionMode.BOUNCE, scrollSpeed = 0.5f,
        ),
    ),
    Preset(
        "新年快乐",
        SignConfig(
            text = "新年快乐",
            font = SignFont.SANS, bold = true, allCaps = false,
            fillMode = FillMode.GRADIENT, gradientDir = GradientDir.VERTICAL,
            color1 = 0xFFFFE082, color2 = 0xFFFF6D00,
            glow = true, glowStrength = 0.6f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFFB71C1C,
            motion = MotionMode.STATIC,
        ),
    ),
    Preset(
        "红包雨",
        SignConfig(
            text = "恭喜发财",
            font = SignFont.SANS, bold = true, allCaps = false,
            fillMode = FillMode.GRADIENT, gradientDir = GradientDir.VERTICAL,
            color1 = 0xFFFFF59D, color2 = 0xFFFFB300,
            glow = true, glowStrength = 0.55f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFFC62828,
            motion = MotionMode.STATIC,
            effect = SignEffect.EMOJI_RAIN, effectEmoji = "🧧", effectAmount = 0.7f,
        ),
    ),
    Preset(
        "Disco",
        SignConfig(
            text = "PARTY!",
            font = SignFont.ROUNDED, bold = true, allCaps = true,
            fillMode = FillMode.SOLID, color1 = 0xFFFFFFFF,
            glow = true, glowStrength = 0.7f,
            outline = true, outlineColor = 0xFF000000, outlineWidth = 0.04f,
            bgMode = BgMode.DISCO, bgSpeed = 0.6f,
            motion = MotionMode.BOUNCE, scrollSpeed = 0.5f,
            effect = SignEffect.CONFETTI, effectAmount = 0.6f,
        ),
    ),
    Preset(
        "Celebrate",
        SignConfig(
            text = "CONGRATS!",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.RAINBOW,
            glow = true, glowStrength = 0.45f,
            bgMode = BgMode.PULSE, bgColor1 = 0xFF1A0033, bgColor2 = 0xFF4A148C, bgSpeed = 0.4f,
            motion = MotionMode.SCROLL, scrollSpeed = 0.4f,
            effect = SignEffect.EMOJI_FLOAT, effectEmoji = "🎈", effectAmount = 0.5f,
            effectLayer = ParticleLayer.BOTH,
        ),
    ),
    Preset(
        "Fireworks",
        SignConfig(
            text = "HAPPY\nNEW YEAR",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.GRADIENT, gradientDir = GradientDir.VERTICAL,
            color1 = 0xFFFFF59D, color2 = 0xFFFFC107,
            glow = true, glowStrength = 0.6f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF05010F,
            motion = MotionMode.STATIC,
            effect = SignEffect.FIREWORKS, effectAmount = 0.6f, effectSpeed = 0.5f,
            effectLayer = ParticleLayer.BOTH,
        ),
    ),
    Preset(
        "Let It Snow",
        SignConfig(
            text = "Let it snow",
            font = SignFont.HAND, bold = true, allCaps = false,
            fillMode = FillMode.SOLID, color1 = 0xFFE1F5FE,
            glow = true, glowStrength = 0.5f,
            bgMode = BgMode.GRADIENT, bgColor1 = 0xFF0D1B3E, bgColor2 = 0xFF1B3A6B,
            motion = MotionMode.STATIC,
            effect = SignEffect.SNOW, effectAmount = 0.6f, effectSpeed = 0.35f,
            effectLayer = ParticleLayer.BOTH,
        ),
    ),
    Preset(
        "Birthday",
        SignConfig(
            text = "Happy Birthday, Kai Hui!",
            font = SignFont.SANS, bold = true, allCaps = false,
            fillMode = FillMode.SOLID, color1 = 0xFFFFFFFF,
            glow = true, glowStrength = 0.5f,
            highlight = "Kai Hui", highlightColor = 0xFFFF4081, highlightGlow = true, highlightDwell = true,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF0A0A14,
            motion = MotionMode.SCROLL, scrollSpeed = 0.4f, scrollDir = ScrollDir.LEFT,
            effect = SignEffect.CONFETTI, effectAmount = 0.4f, effectLayer = ParticleLayer.FRONT,
        ),
    ),
    Preset(
        "LED Board",
        SignConfig(
            text = "GAME DAY!",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.SOLID, color1 = 0xFFFF3D00,
            glow = true, glowStrength = 0.4f,
            led = true,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF000000,
            motion = MotionMode.SCROLL, scrollSpeed = 0.5f, scrollDir = ScrollDir.LEFT,
        ),
    ),
    Preset(
        "LED Rainbow",
        SignConfig(
            text = "LED",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.RAINBOW,
            glow = true, glowStrength = 0.4f,
            led = true, colorCycle = true,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF000000,
            motion = MotionMode.STATIC,
        ),
    ),
    Preset(
        "Super Star",
        SignConfig(
            text = "镜头看这里！你是全场唯一的光",
            font = SignFont.SANS, bold = true, allCaps = false,
            fillMode = FillMode.SOLID, color1 = 0xFFFFD600,
            glow = true, glowStrength = 0.5f,
            led = true,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF000000,
            motion = MotionMode.SCROLL, scrollSpeed = 0.42f, scrollDir = ScrollDir.LEFT,
            effect = SignEffect.EMOJI_RAIN, effectEmoji = "✨", effectAmount = 0.4f, effectLayer = ParticleLayer.BOTH,
        ),
    ),
    Preset(
        "Vertical",
        SignConfig(
            text = "LOVE",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.GRADIENT, gradientDir = GradientDir.VERTICAL,
            color1 = 0xFFFF1744, color2 = 0xFFFF4081,
            glow = true, glowStrength = 0.55f,
            led = true,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF120006,
            motion = MotionMode.SCROLL, scrollSpeed = 0.4f, scrollDir = ScrollDir.UP,
            orientation = SignOrientation.PORTRAIT,
            effect = SignEffect.EMOJI_RAIN, effectEmoji = "🧧", effectAmount = 0.3f, effectLayer = ParticleLayer.BOTH,
        ),
    ),
    Preset(
        "Together",
        SignConfig(
            text = "Together forever!",
            font = SignFont.HAND, bold = true, allCaps = false,
            fillMode = FillMode.SOLID, color1 = 0xFFFFFFFF,
            glow = true, glowStrength = 0.6f,
            bgMode = BgMode.GRADIENT, bgColor1 = 0xFF4A148C, bgColor2 = 0xFF7B1FA2,
            motion = MotionMode.STATIC,
            effect = SignEffect.EMOJI_FLOAT, effectEmoji = "💜🤍", effectAmount = 0.45f, effectLayer = ParticleLayer.BOTH,
        ),
    ),
    Preset(
        "3D Gold",
        SignConfig(
            text = "CHAMPIONS",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.GRADIENT, gradientDir = GradientDir.VERTICAL,
            color1 = 0xFFFFF8E1, color2 = 0xFFFFB300,
            glow = true, glowStrength = 0.35f,
            emboss3d = true,
            outline = true, outlineColor = 0xFF5D4037, outlineWidth = 0.03f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF0A0A0A,
            motion = MotionMode.SCROLL, scrollSpeed = 0.4f,
        ),
    ),
    Preset(
        "Chrome",
        SignConfig(
            text = "CHAMPIONS",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.CHROME,
            glow = true, glowStrength = 0.35f,
            outline = true, outlineColor = 0xFF1A1A1A, outlineWidth = 0.025f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF0A0A0A,
            motion = MotionMode.SCROLL, scrollSpeed = 0.42f,
        ),
    ),
    Preset(
        "On Fire",
        SignConfig(
            text = "GOAL!!!",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.FIRE,
            glow = true, glowStrength = 0.55f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF0A0000,
            motion = MotionMode.BOUNCE, scrollSpeed = 0.5f,
            effect = SignEffect.EMOJI_FLOAT, effectEmoji = "🔥", effectAmount = 0.4f,
            effectDir = ParticleDir.UP, particleTrails = true, effectLayer = ParticleLayer.BOTH,
        ),
    ),
    Preset(
        "Galaxy",
        SignConfig(
            text = "★ DREAM ★",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.GRADIENT, gradientDir = GradientDir.DIAGONAL,
            color1 = 0xFFE040FB, color2 = 0xFF18FFFF,
            glow = true, glowStrength = 0.5f, idlePulse = true,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF05010F,
            motion = MotionMode.STATIC,
            effect = SignEffect.CONFETTI, effectAmount = 0.5f,
            effectDir = ParticleDir.SWIRL, particleTrails = true, effectLayer = ParticleLayer.BOTH,
        ),
    ),
    Preset(
        "Welcome Home",
        SignConfig(
            text = "WELCOME HOME",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.SOLID, color1 = 0xFF80D8FF,
            glow = true, glowStrength = 0.55f,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF001018,
            motion = MotionMode.SCROLL, scrollSpeed = 0.42f,
            decor = true, decorEmoji = "✈️❤️",
        ),
    ),
    Preset(
        "Rock N Roll",
        SignConfig(
            text = "ROCK!",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.FIRE,
            glow = true, glowStrength = 0.6f, emboss3d = true,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF0A0A0A,
            motion = MotionMode.BOUNCE, scrollSpeed = 0.55f,
            decor = true, decorEmoji = "🤘🔥",
        ),
    ),
    Preset(
        "True Love",
        SignConfig(
            text = "I ♥ U",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.GRADIENT, gradientDir = GradientDir.VERTICAL,
            color1 = 0xFFFF80AB, color2 = 0xFFFF1744,
            glow = true, glowStrength = 0.7f, idlePulse = true,
            bgMode = BgMode.GRADIENT, bgColor1 = 0xFF1A0010, bgColor2 = 0xFF3A001A,
            motion = MotionMode.STATIC,
            effect = SignEffect.EMOJI_FLOAT, effectEmoji = "❤️💕", effectAmount = 0.5f, effectLayer = ParticleLayer.BOTH,
            decor = true, decorEmoji = "💖",
        ),
    ),
    Preset(
        "Name Badge",
        SignConfig(
            text = "KAI HUI",
            font = SignFont.SANS, bold = true, allCaps = true,
            fillMode = FillMode.SOLID, color1 = 0xFF00E5FF,
            glow = true, glowStrength = 0.5f, led = true,
            verticalText = true,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF000000,
            motion = MotionMode.STATIC,
            orientation = SignOrientation.PORTRAIT,
        ),
    ),
    Preset(
        "Fancy",
        SignConfig(
            text = "Sparkle",
            textStyle = TextStyleFx.CIRCLED,
            font = SignFont.SANS, bold = true, allCaps = false,
            fillMode = FillMode.GRADIENT, gradientDir = GradientDir.DIAGONAL,
            color1 = 0xFFE040FB, color2 = 0xFF00E5FF,
            glow = true, glowStrength = 0.6f, wavy = true,
            bgMode = BgMode.SOLID, bgColor1 = 0xFF0B0014,
            motion = MotionMode.STATIC,
            effect = SignEffect.EMOJI_FLOAT, effectEmoji = "✨💖", effectAmount = 0.4f, effectLayer = ParticleLayer.BOTH,
        ),
    ),
)
