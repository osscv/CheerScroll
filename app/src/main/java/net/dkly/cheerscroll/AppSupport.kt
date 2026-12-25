package net.dkly.cheerscroll

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import java.util.Locale

/**
 * In-app language override, persisted independently of the sign config so it can be applied
 * in [android.app.Activity.attachBaseContext] before any resources are resolved. Works on
 * every API level (no AppCompat needed) by wrapping the base context with a localized
 * [Configuration].
 */
object LocaleStore {
    const val SYSTEM = "system"

    /** Supported in-app languages: tag -> shown in the picker. "system" follows the device. */
    val languages: List<Pair<String, String>> = listOf(
        SYSTEM to "System",
        "en" to "English",
        "zh-CN" to "中文",
        "ms" to "Bahasa Melayu",
    )

    private const val PREFS = "cheerscroll_app"
    private const val KEY = "lang"

    fun language(context: Context): String =
        prefs(context).getString(KEY, SYSTEM) ?: SYSTEM

    fun setLanguage(context: Context, lang: String) {
        prefs(context).edit().putString(KEY, lang).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

/** Seconds each saved sign stays up before the next one, or 0 to change only by swiping. */
object AutoplayStore {
    private const val KEY = "autoplay"

    fun seconds(context: Context): Int = prefs(context).getInt(KEY, 0)

    fun setSeconds(context: Context, seconds: Int) {
        prefs(context).edit().putInt(KEY, seconds).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("cheerscroll_app", Context.MODE_PRIVATE)
}

/** Wrap [base] with the persisted language, or return it unchanged when following the system. */
fun wrapLocale(base: Context): Context {
    val lang = LocaleStore.language(base)
    if (lang == LocaleStore.SYSTEM) return base
    val locale = Locale.forLanguageTag(lang)
    Locale.setDefault(locale)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    return base.createConfigurationContext(config)
}

/** Copy [text] to the clipboard. */
fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

/** Open the system share sheet with [text]. */
fun shareText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

