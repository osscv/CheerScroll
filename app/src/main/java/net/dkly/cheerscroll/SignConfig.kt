package net.dkly.cheerscroll

import androidx.compose.runtime.Immutable

/** How the glyphs themselves are painted. These are mutually exclusive. */
enum class FillMode { SOLID, GRADIENT, RAINBOW, LETTERS, NEON, STRIPES, GOLD, CHROME, ICE, HOLO, FIRE }

/** True when the fill uses the first / second user-picked text colour. */
val FillMode.usesColor1: Boolean
    get() = this == FillMode.SOLID || this == FillMode.GRADIENT || this == FillMode.STRIPES || this == FillMode.NEON
val FillMode.usesColor2: Boolean get() = this == FillMode.GRADIENT || this == FillMode.STRIPES

/** Direction of a two-stop gradient fill. */
enum class GradientDir { VERTICAL, HORIZONTAL, DIAGONAL }

/**
 * Font family, mapped to a platform [android.graphics.Typeface] in the renderer.
 * [CUSTOM] uses a user-imported font file. Non-Latin scripts (Chinese, etc.) fall back
 * to the system CJK font automatically, so any family still renders 中文 / العربية / etc.
 */
enum class SignFont { SANS, CONDENSED, SERIF, MONO, ROUNDED, HAND, CUSTOM }

/** Background style behind the text. Everything except SOLID and GRADIENT animates over time. */
enum class BgMode { SOLID, GRADIENT, STARS, AURORA, SUNBURST, STRIPES, DOTS, GRID, PULSE, RAINBOW, DISCO }

/** True when the background uses the first / second user-picked background colour. */
val BgMode.usesColor1: Boolean get() = this != BgMode.RAINBOW && this != BgMode.DISCO
val BgMode.usesColor2: Boolean get() = usesColor1 && this != BgMode.SOLID && this != BgMode.STARS

/** A fun particle overlay drawn over the sign. */
enum class SignEffect {
    NONE, EMOJI_RAIN, EMOJI_FLOAT, CONFETTI, SPARKLES, HEARTS, PETALS, BUBBLES, SNOW, FIREWORKS;

    val usesEmoji: Boolean get() = this == EMOJI_RAIN || this == EMOJI_FLOAT
}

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

/** Count down when the sign is shown, then reveal the message. */
enum class Countdown(val seconds: Int) { OFF(0), S10(10), S30(30), M1(60), M5(300), MIDNIGHT(0) }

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
    val countdown: Countdown = Countdown.OFF,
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
    val bgSpeed: Float = 0.5f,          // animation rate for the animated backgrounds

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
        get() = bgMode != BgMode.SOLID && bgMode != BgMode.GRADIENT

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
