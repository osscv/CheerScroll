package net.dkly.cheerscroll

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/** One user-imported font: [id] is also the file name and the label shown in the picker. */
data class CustomFont(val id: String, val name: String)

/**
 * A small on-device library of imported display fonts. Each font is copied into
 * `filesDir/fonts/<id>.ttf` (the extension is cosmetic — [Typeface.createFromFile] reads the
 * real format), so users can build a collection (Super Woobly, JellyPie, a brush script…)
 * and switch between them. Fully offline; every operation is defensively wrapped so a bad
 * file can never crash the app.
 */
class FontLibrary(context: Context) {

    private val appContext = context.applicationContext
    private val dir = File(appContext.filesDir, "fonts").apply { runCatching { mkdirs() } }
    private val cache = HashMap<String, Typeface>()

    fun list(): List<CustomFont> =
        (dir.listFiles { f -> f.isFile && f.extension.equals("ttf", true) } ?: emptyArray())
            .map { CustomFont(it.nameWithoutExtension, it.nameWithoutExtension) }
            .sortedBy { it.name.lowercase() }

    fun typeface(id: String): Typeface? {
        if (id.isBlank()) return null
        cache[id]?.let { return it }
        val file = File(dir, "$id.ttf")
        if (!file.exists()) return null
        return runCatching { Typeface.createFromFile(file) }.getOrNull()?.also { cache[id] = it }
    }

    /** Copy [uri] into the library and validate it as a font. Returns its id, or null if invalid. */
    fun import(uri: Uri): String? {
        val base = sanitize(displayName(uri)?.substringBeforeLast('.') ?: "Font")
        val id = uniqueId(base)
        val out = File(dir, "$id.ttf")
        return try {
            val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                out.outputStream().use { input.copyTo(it) }; true
            } ?: false
            if (!copied) return null
            val tf = Typeface.createFromFile(out)           // throws on a non-font file
            // createFromFile returns DEFAULT for some unreadable files; treat that as failure.
            if (tf == Typeface.DEFAULT) {
                out.delete()
                null
            } else {
                cache[id] = tf
                id
            }
        } catch (e: Exception) {
            out.delete()
            null
        }
    }

    fun delete(id: String) {
        runCatching { File(dir, "$id.ttf").delete() }
        cache.remove(id)
    }

    private fun displayName(uri: Uri): String? = runCatching {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst() && c.columnCount > 0) c.getString(0) else null }
    }.getOrNull()

    private fun sanitize(s: String): String =
        s.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().take(20).ifBlank { "Font" }

    private fun uniqueId(base: String): String {
        if (!File(dir, "$base.ttf").exists()) return base
        var i = 2
        while (File(dir, "$base $i.ttf").exists()) i++
        return "$base $i"
    }
}
