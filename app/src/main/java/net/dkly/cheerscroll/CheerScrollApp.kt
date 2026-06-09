package net.dkly.cheerscroll

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce

/**
 * The whole CheerScroll experience: one full-bleed landscape sign with a tap-to-open
 * editing panel layered on top.
 *
 * The single [SignConfig] is the source of truth — loaded from [ConfigStore] on launch,
 * mutated through the panel, debounce-saved on change and flushed on pause. `locked` and
 * `controlsOpen` are transient UI state (never persisted).
 */
@OptIn(FlowPreview::class)
@Composable
fun CheerScrollApp() {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val store = remember(context) { ConfigStore(context) }

    val templateStore = remember(context) { TemplateStore(context) }
    var config by remember { mutableStateOf(store.load()) }
    var controlsOpen by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var templates by remember { mutableStateOf(templateStore.list()) }

    // Tap-the-beat tempo (runtime, not persisted) + setlist deck position.
    var beatPeriod by remember { mutableFloatStateOf(0.5f) }
    val beatTaps = remember { ArrayList<Long>() }
    var deckIndex by remember { mutableIntStateOf(-1) }

    val fontLibrary = remember(context) { FontLibrary(context) }
    var customFonts by remember { mutableStateOf(fontLibrary.list()) }
    val customTypeface = remember(config.font, config.customFontId, customFonts) {
        if (config.font == SignFont.CUSTOM) fontLibrary.typeface(config.customFontId) else null
    }

    // Import any number of fonts into a library, then pick from them like the built-ins.
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val id = fontLibrary.import(uri)
            if (id != null) {
                customFonts = fontLibrary.list()
                config = config.copy(font = SignFont.CUSTOM, customFontId = id)
            } else {
                Toast.makeText(context, context.getString(R.string.font_load_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Background music (looped), lifecycle-aware and heavily guarded.
    val music = remember(context) { MusicController(context) }
    var musicUri by remember { mutableStateOf(MusicStore.uri(context)) }
    var musicOn by remember { mutableStateOf(MusicStore.enabled(context)) }
    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            musicUri = uri.toString(); MusicStore.setUri(context, musicUri)
            musicOn = true; MusicStore.setEnabled(context, true)
        }
    }
    LaunchedEffect(musicOn, musicUri) {
        val u = musicUri
        if (musicOn && u != null) music.start(u) else music.stop()
    }
    DisposableEffect(activity) {
        val owner = activity
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> music.pause()
                Lifecycle.Event.ON_RESUME -> music.resume()
                else -> {}
            }
        }
        owner?.lifecycle?.addObserver(obs)
        onDispose { owner?.lifecycle?.removeObserver(obs); music.stop() }
    }

    // Debounced persistence so dragging a slider doesn't hammer the disk.
    LaunchedEffect(Unit) {
        snapshotFlow { config }.debounce(300).collect { store.save(it) }
    }
    // Flush on pause so the latest sign survives even an immediate process kill.
    val latestConfig = rememberUpdatedState(config)
    DisposableEffect(activity) {
        val owner = activity
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) store.save(latestConfig.value)
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }

    // Keep the immersive bars hidden; re-hide whenever the controls (and IME) close.
    LaunchedEffect(controlsOpen, activity) {
        if (!controlsOpen) activity?.hideSystemBars()
    }

    // The sign is meant to be held up in landscape — but typing/editing one-handed in
    // forced landscape is awkward on a phone. So lock to landscape while displaying, and
    // unlock (allow portrait or landscape, per the user's rotation setting) while editing.
    // configChanges in the manifest means this rotates in place without recreating us.
    LaunchedEffect(controlsOpen, config.orientation, activity) {
        activity?.requestedOrientation = if (controlsOpen) {
            ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        } else when (config.orientation) {
            SignOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            SignOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            SignOrientation.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        }
    }

    // Brightness boost while the user asks for it, or always during Showtime Lock.
    val boost = config.brightnessBoost || locked
    DisposableEffect(boost, activity) {
        val window = activity?.window
        window?.let {
            it.attributes = it.attributes.apply {
                screenBrightness =
                    if (boost) 1f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        }
        onDispose {
            window?.let {
                it.attributes = it.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        SignDisplay(config, customTypeface, beatPeriod, Modifier.fillMaxSize())

        // Gesture layer (only when the panel is closed). Tap: open editor — or, in Beat mode,
        // tap out the tempo. Long-press: unlock. Horizontal swipe: flip through saved templates.
        if (!controlsOpen) {
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(locked, config.beat) {
                        detectTapGestures(
                            onTap = {
                                if (config.beat) {
                                    beatTaps.add(System.currentTimeMillis())
                                    while (beatTaps.size > 4) beatTaps.removeAt(0)
                                    if (beatTaps.size >= 2) {
                                        var sum = 0L
                                        for (i in 1 until beatTaps.size) sum += beatTaps[i] - beatTaps[i - 1]
                                        beatPeriod = (sum.toFloat() / (beatTaps.size - 1) / 1000f).coerceIn(0.34f, 2f)
                                    }
                                } else if (!locked) {
                                    controlsOpen = true
                                }
                            },
                            onLongPress = { if (locked) locked = false },
                        )
                    }
                    .pointerInput(templates) {
                        var dx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { dx = 0f },
                            onHorizontalDrag = { _, d -> dx += d },
                            onDragEnd = {
                                if (templates.isNotEmpty() && kotlin.math.abs(dx) > 120f) {
                                    val step = if (dx < 0f) 1 else -1
                                    deckIndex = ((deckIndex + step) % templates.size + templates.size) % templates.size
                                    config = templates[deckIndex].config.copy(brightnessBoost = config.brightnessBoost)
                                }
                            },
                        )
                    },
            )
        }

        // Dimming scrim behind the panel; tap it to dismiss.
        AnimatedVisibility(visible = controlsOpen, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier.fillMaxSize().background(Color(0x73000000))
                    .pointerInput(Unit) { detectTapGestures { controlsOpen = false } },
            )
        }

        // The editing panel slides up from the bottom.
        AnimatedVisibility(
            visible = controlsOpen,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            ControlsPanel(
                config = config,
                onConfig = { config = it },
                onLock = { locked = true; controlsOpen = false },
                onClose = { controlsOpen = false },
                onImportFont = { fontPicker.launch(arrayOf("*/*")) },
                customFonts = customFonts,
                onSelectCustomFont = { id -> config = config.copy(font = SignFont.CUSTOM, customFontId = id) },
                onDeleteCustomFont = { id ->
                    fontLibrary.delete(id)
                    customFonts = fontLibrary.list()
                    if (config.customFontId == id) config = config.copy(font = SignFont.SANS, customFontId = "")
                },
                currentLanguage = LocaleStore.language(context),
                onSetLanguage = { lang ->
                    store.save(config)
                    LocaleStore.setLanguage(context, lang)
                    activity?.recreate()
                },
                onOpenUrl = { url ->
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
                templates = templates,
                onSaveTemplate = { name ->
                    templateStore.save(name, config)
                    templates = templateStore.list()
                    Toast.makeText(context, context.getString(R.string.toast_saved), Toast.LENGTH_SHORT).show()
                },
                onDeleteTemplate = { t ->
                    templateStore.delete(t.name)
                    templates = templateStore.list()
                },
                onShare = {
                    shareText(context, context.getString(R.string.share_subject), ConfigCodec.encode(config))
                },
                onCopy = {
                    copyToClipboard(context, "CheerScroll", ConfigCodec.encode(config))
                    Toast.makeText(context, context.getString(R.string.toast_copied), Toast.LENGTH_SHORT).show()
                },
                onImport = { code ->
                    val imported = ConfigCodec.decode(code)
                    if (imported != null) {
                        config = imported.copy(brightnessBoost = config.brightnessBoost)
                        Toast.makeText(context, context.getString(R.string.toast_imported), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, context.getString(R.string.toast_import_failed), Toast.LENGTH_SHORT).show()
                    }
                },
                musicSet = musicUri != null,
                musicOn = musicOn,
                onPickMusic = { musicPicker.launch(arrayOf("audio/*")) },
                onToggleMusic = { musicOn = it; MusicStore.setEnabled(context, it) },
                onRemoveMusic = {
                    music.stop(); musicUri = null; musicOn = false
                    MusicStore.setUri(context, null); MusicStore.setEnabled(context, false)
                },
                modifier = Modifier.fillMaxHeight(0.72f),
            )
        }

        // Edit affordance when idle.
        if (!controlsOpen && !locked) {
            Surface(
                onClick = { controlsOpen = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                color = Color(0xB3000000),
                contentColor = Color.White,
            ) {
                Text(stringResource(R.string.edit_pill), Modifier.padding(horizontal = 18.dp, vertical = 10.dp), fontSize = 15.sp)
            }
        }

        // Showtime Lock badge with the unlock hint.
        if (locked) {
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(14.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                color = Color(0x59000000),
                contentColor = Color.White,
            ) {
                Text(
                    stringResource(R.string.lock_hint),
                    Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

/** Walk the [ContextWrapper] chain to the hosting [ComponentActivity]. */
fun Context.findActivity(): ComponentActivity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is ComponentActivity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/** Hide the status and navigation bars, allowing a transient swipe-reveal. */
fun ComponentActivity.hideSystemBars() {
    val controller = WindowInsetsControllerCompat(window, window.decorView)
    controller.hide(WindowInsetsCompat.Type.systemBars())
    controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
}
