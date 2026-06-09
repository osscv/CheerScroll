package net.dkly.cheerscroll

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri

/** Persists the chosen background-music track URI + on/off flag (separate from the sign config). */
object MusicStore {
    private const val PREFS = "cheerscroll_music"
    fun uri(c: Context): String? = prefs(c).getString("uri", null)
    fun enabled(c: Context): Boolean = prefs(c).getBoolean("on", false)
    fun setUri(c: Context, u: String?) { prefs(c).edit().putString("uri", u).apply() }
    fun setEnabled(c: Context, on: Boolean) { prefs(c).edit().putBoolean("on", on).apply() }
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

/**
 * Loops a user-chosen audio track as background music. The MediaPlayer state machine is the
 * classic Android crash source, so every call is wrapped and an OnErrorListener swallows
 * failures (returns true) — a bad/missing track simply plays nothing instead of crashing.
 */
class MusicController(context: Context) {

    private val appContext = context.applicationContext
    private var player: MediaPlayer? = null
    private var wantPlaying = false

    fun start(uriString: String) {
        stop()
        wantPlaying = true
        try {
            player = MediaPlayer().apply {
                setDataSource(appContext, Uri.parse(uriString))
                isLooping = true
                setOnPreparedListener { mp -> if (wantPlaying) runCatching { mp.start() } }
                setOnErrorListener { mp, _, _ -> runCatching { mp.reset() }; player = null; true }
                prepareAsync()
            }
        } catch (e: Exception) {
            stop()
        }
    }

    fun pause() {
        runCatching { player?.let { if (it.isPlaying) it.pause() } }
    }

    fun resume() {
        if (!wantPlaying) return
        runCatching { player?.let { if (!it.isPlaying) it.start() } }
    }

    fun stop() {
        wantPlaying = false
        runCatching { player?.release() }
        player = null
    }
}
