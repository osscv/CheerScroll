package net.dkly.cheerscroll

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

/**
 * Encodes a [SignConfig] to / from a compact, shareable token (URL-safe Base64 of a small
 * JSON object, prefixed with a version tag). Used for export/import and for storing templates.
 * Uses only the platform `org.json` — no serialization dependency.
 */
object ConfigCodec {
    private const val PREFIX = "CS1."

    fun encode(cfg: SignConfig): String {
        val o = JSONObject()
        o.put("text", cfg.text)
        o.put("ts", cfg.textStyle.name)
        o.put("alt", cfg.altText)
        o.put("altOn", cfg.alternate)
        o.put("cd", cfg.countdown.name)
        o.put("pCnt", cfg.panelCount)
        o.put("pIdx", cfg.panelIndex)
        o.put("vert", cfg.verticalText)
        o.put("dec", cfg.decor)
        o.put("decE", cfg.decorEmoji)
        o.put("font", cfg.font.name)
        o.put("cf", cfg.customFontId)
        o.put("bold", cfg.bold)
        o.put("caps", cfg.allCaps)
        o.put("ls", cfg.letterSpacing.toDouble())
        o.put("size", cfg.sizeFraction.toDouble())
        o.put("align", cfg.textAlign.name)
        o.put("hl", cfg.highlight)
        o.put("hlC", cfg.highlightColor)
        o.put("hlG", cfg.highlightGlow)
        o.put("hlD", cfg.highlightDwell)
        o.put("led", cfg.led)
        o.put("mir", cfg.mirror)
        o.put("cyc", cfg.colorCycle)
        o.put("pul", cfg.idlePulse)
        o.put("trl", cfg.particleTrails)
        o.put("shn", cfg.sheen)
        o.put("bt", cfg.beat)
        o.put("shk", cfg.shake)
        o.put("orient", cfg.orientation.name)
        o.put("fill", cfg.fillMode.name)
        o.put("gdir", cfg.gradientDir.name)
        o.put("c1", cfg.color1)
        o.put("c2", cfg.color2)
        o.put("glow", cfg.glow)
        o.put("glowS", cfg.glowStrength.toDouble())
        o.put("outline", cfg.outline)
        o.put("oc", cfg.outlineColor)
        o.put("ow", cfg.outlineWidth.toDouble())
        o.put("od", cfg.outlineDots)
        o.put("e3d", cfg.emboss3d)
        o.put("wav", cfg.wavy)
        o.put("bg", cfg.bgMode.name)
        o.put("bg1", cfg.bgColor1)
        o.put("bg2", cfg.bgColor2)
        o.put("bgS", cfg.bgSpeed.toDouble())
        o.put("fx", cfg.effect.name)
        o.put("emoji", cfg.effectEmoji)
        o.put("fxA", cfg.effectAmount.toDouble())
        o.put("fxS", cfg.effectSpeed.toDouble())
        o.put("fxL", cfg.effectLayer.name)
        o.put("fxD", cfg.effectDir.name)
        o.put("motion", cfg.motion.name)
        o.put("speed", cfg.scrollSpeed.toDouble())
        o.put("dir", cfg.scrollDir.name)
        o.put("flash", cfg.flash)
        val b64 = Base64.encodeToString(o.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP or Base64.URL_SAFE)
        return PREFIX + b64
    }

    fun decode(raw: String): SignConfig? = try {
        // Tolerant: pull the CS1. token out of any surrounding share text.
        val idx = raw.indexOf(PREFIX)
        val token = raw.substring(if (idx >= 0) idx else 0).trim().takeWhile { !it.isWhitespace() }
        val payload = token.removePrefix(PREFIX)
        val json = String(Base64.decode(payload, Base64.NO_WRAP or Base64.URL_SAFE), Charsets.UTF_8)
        val o = JSONObject(json)
        val d = SignConfig()
        SignConfig(
            text = o.optString("text", d.text),
            textStyle = enumOpt(o, "ts", d.textStyle),
            altText = o.optString("alt", d.altText),
            alternate = o.optBoolean("altOn", d.alternate),
            countdown = enumOpt(o, "cd", d.countdown),
            panelCount = o.optInt("pCnt", d.panelCount).coerceIn(1, 6),
            panelIndex = o.optInt("pIdx", d.panelIndex).coerceAtLeast(0),
            verticalText = o.optBoolean("vert", d.verticalText),
            decor = o.optBoolean("dec", d.decor),
            decorEmoji = o.optString("decE", d.decorEmoji),
            font = enumOpt(o, "font", d.font),
            customFontId = o.optString("cf", d.customFontId),
            bold = o.optBoolean("bold", d.bold),
            allCaps = o.optBoolean("caps", d.allCaps),
            letterSpacing = o.optDouble("ls", d.letterSpacing.toDouble()).toFloat(),
            sizeFraction = o.optDouble("size", d.sizeFraction.toDouble()).toFloat(),
            textAlign = enumOpt(o, "align", d.textAlign),
            highlight = o.optString("hl", d.highlight),
            highlightColor = o.optLong("hlC", d.highlightColor),
            highlightGlow = o.optBoolean("hlG", d.highlightGlow),
            highlightDwell = o.optBoolean("hlD", d.highlightDwell),
            led = o.optBoolean("led", d.led),
            mirror = o.optBoolean("mir", d.mirror),
            colorCycle = o.optBoolean("cyc", d.colorCycle),
            idlePulse = o.optBoolean("pul", d.idlePulse),
            particleTrails = o.optBoolean("trl", d.particleTrails),
            sheen = o.optBoolean("shn", d.sheen),
            beat = o.optBoolean("bt", d.beat),
            shake = o.optBoolean("shk", d.shake),
            orientation = enumOpt(o, "orient", d.orientation),
            fillMode = enumOpt(o, "fill", d.fillMode),
            gradientDir = enumOpt(o, "gdir", d.gradientDir),
            color1 = o.optLong("c1", d.color1),
            color2 = o.optLong("c2", d.color2),
            glow = o.optBoolean("glow", d.glow),
            glowStrength = o.optDouble("glowS", d.glowStrength.toDouble()).toFloat(),
            outline = o.optBoolean("outline", d.outline),
            outlineColor = o.optLong("oc", d.outlineColor),
            outlineWidth = o.optDouble("ow", d.outlineWidth.toDouble()).toFloat(),
            outlineDots = o.optBoolean("od", d.outlineDots),
            emboss3d = o.optBoolean("e3d", d.emboss3d),
            wavy = o.optBoolean("wav", d.wavy),
            bgMode = enumOpt(o, "bg", d.bgMode),
            bgColor1 = o.optLong("bg1", d.bgColor1),
            bgColor2 = o.optLong("bg2", d.bgColor2),
            bgSpeed = o.optDouble("bgS", d.bgSpeed.toDouble()).toFloat(),
            effect = enumOpt(o, "fx", d.effect),
            effectEmoji = o.optString("emoji", d.effectEmoji),
            effectAmount = o.optDouble("fxA", d.effectAmount.toDouble()).toFloat(),
            effectSpeed = o.optDouble("fxS", d.effectSpeed.toDouble()).toFloat(),
            effectLayer = enumOpt(o, "fxL", d.effectLayer),
            effectDir = enumOpt(o, "fxD", d.effectDir),
            motion = enumOpt(o, "motion", d.motion),
            scrollSpeed = o.optDouble("speed", d.scrollSpeed.toDouble()).toFloat(),
            scrollDir = enumOpt(o, "dir", d.scrollDir),
            flash = o.optBoolean("flash", d.flash),
        )
    } catch (e: Exception) {
        null
    }

    private inline fun <reified T : Enum<T>> enumOpt(o: JSONObject, key: String, def: T): T {
        if (!o.has(key)) return def
        return runCatching { enumValueOf<T>(o.getString(key)) }.getOrDefault(def)
    }
}

/** A user-saved style. */
data class Template(val name: String, val config: SignConfig)

/** Stores named templates as a JSON array of { n: name, c: token } in SharedPreferences. */
class TemplateStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("cheerscroll_templates", Context.MODE_PRIVATE)

    fun list(): List<Template> {
        val arr = runCatching { JSONArray(prefs.getString(KEY, "[]")) }.getOrNull() ?: return emptyList()
        val out = ArrayList<Template>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("n")
            val cfg = ConfigCodec.decode(o.optString("c")) ?: continue
            if (name.isNotBlank()) out.add(Template(name, cfg))
        }
        return out
    }

    /** Save (or replace by name). Newest first; capped to keep the list tidy. */
    fun save(name: String, cfg: SignConfig) {
        val trimmed = name.trim().ifBlank { return }
        val kept = list().filter { it.name != trimmed }
        val arr = JSONArray()
        arr.put(JSONObject().put("n", trimmed).put("c", ConfigCodec.encode(cfg)))
        kept.take(MAX - 1).forEach { arr.put(JSONObject().put("n", it.name).put("c", ConfigCodec.encode(it.config))) }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    fun delete(name: String) {
        val arr = JSONArray()
        list().filter { it.name != name }.forEach {
            arr.put(JSONObject().put("n", it.name).put("c", ConfigCodec.encode(it.config)))
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private companion object {
        const val KEY = "items"
        const val MAX = 30
    }
}
