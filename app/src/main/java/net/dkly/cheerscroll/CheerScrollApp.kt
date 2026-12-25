package net.dkly.cheerscroll

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The whole CheerScroll experience. The sign is always on screen: full-bleed while showing, and
 * shrunk into a live preview next to the [EditorPanel] while editing — so an edit is never blind.
 *
 * The single [SignConfig] is the source of truth — loaded from [ConfigStore] on launch, mutated
 * through the editor, debounce-saved on change and flushed on pause. `locked` and `editing` are
 * transient UI state (never persisted with the sign).
 */
@OptIn(FlowPreview::class)
@Composable
fun CheerScrollApp() {
    val context = LocalContext.current
    val resources = LocalResources.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    fun toast(res: Int) = Toast.makeText(context, res, Toast.LENGTH_SHORT).show()

    val store = remember(context) { ConfigStore(context) }
    var config by remember { mutableStateOf(store.load()) }
    val history = remember { EditHistory(config) }
    // Someone brand new starts in the editor; everyone else opens straight to their sign.
    var editing by rememberSaveable { mutableStateOf(store.isFirstRun) }
    var tab by rememberSaveable { mutableStateOf(EditorTab.START) }
    var locked by remember { mutableStateOf(false) }

    // Tap-the-beat tempo (runtime, not persisted).
    var beatPeriod by remember { mutableFloatStateOf(0.5f) }
    val beatTaps = remember { ArrayList<Long>() }

    // Saved signs double as a setlist: swipe through them, or let them advance on their own.
    val savedStore = remember(context) { TemplateStore(context) }
    var saved by remember { mutableStateOf(savedStore.list()) }
    var deckIndex by remember { mutableIntStateOf(-1) }
    var deckHint by remember { mutableStateOf<String?>(null) }
    var autoplaySeconds by remember { mutableIntStateOf(AutoplayStore.seconds(context)) }
    fun flipDeck(step: Int) {
        if (saved.isEmpty()) return
        deckIndex = nextDeckIndex(deckIndex, saved.size, step)
        val next = saved[deckIndex]
        config = next.config.copy(brightnessBoost = config.brightnessBoost)
        deckHint = "${next.name}  ·  ${deckIndex + 1}/${saved.size}"
    }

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
            } else toast(R.string.font_load_failed)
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

    // Debounced persistence so dragging a slider doesn't hammer the disk. Only edits become undo
    // steps: signs that go by while swiping or auto-playing are not something to step back through.
    LaunchedEffect(Unit) {
        snapshotFlow { config to editing }.debounce(300).collect { (sign, inEditor) ->
            store.save(sign)
            if (inEditor) history.record(sign)
        }
    }
    // Flush on pause so the latest sign survives even an immediate process kill.
    val latestConfig = rememberUpdatedState(config)
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> { store.save(latestConfig.value); music.pause() }
                Lifecycle.Event.ON_RESUME -> music.resume()
                else -> {}
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer); music.stop() }
    }

    // Keep the immersive bars hidden; re-hide whenever the editor (and IME) closes.
    LaunchedEffect(editing, activity) { if (!editing) activity?.hideSystemBars() }

    // Hold the sign the way it was designed, but edit whichever way is comfortable. The manifest
    // absorbs the rotation, so nothing is recreated.
    LaunchedEffect(editing, config.orientation, activity) {
        activity?.requestedOrientation = if (editing) {
            ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        } else when (config.orientation) {
            SignOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            SignOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            SignOrientation.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        }
    }

    // Full brightness while the user asks for it, or always during Showtime Lock.
    val boost = config.brightnessBoost || locked
    DisposableEffect(boost, activity) {
        fun set(level: Float) {
            activity?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = level } }
        }
        set(if (boost) 1f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)
        onDispose { set(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) }
    }

    // Showtime extras: countdown then reveal, shake for confetti, automatic setlist.
    var bursts by remember { mutableIntStateOf(0) }
    val countdown = rememberCountdown(config.countdown, running = !editing, restartKey = deckIndex) { bursts++ }
    ShakeListener(enabled = config.shake && !editing) { bursts++ }
    LaunchedEffect(autoplaySeconds, editing, deckIndex, countdown == null) {
        if (autoplaySeconds > 0 && !editing && countdown == null && saved.size > 1) {
            delay(autoplaySeconds * 1000L)
            flipDeck(1)
        }
    }

    // Back leaves the editor, not the app — and does nothing at all to a locked sign.
    var hintTick by remember { mutableIntStateOf(0) }
    BackHandler(enabled = editing) { editing = false }
    BackHandler(enabled = locked && !editing) { hintTick++ }

    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val density = LocalDensity.current
        val window = IntSize(constraints.maxWidth, constraints.maxHeight)
        val wide = maxWidth > maxHeight
        val stage = stageLayout(maxWidth, maxHeight, wide, previewSize(window, config.orientation))
        val progress = animateFloatAsState(if (editing) 1f else 0f, tween(380, easing = FastOutSlowInEasing), label = "stage")

        SignDisplay(
            countdown?.let { config.countingDown(it) } ?: config, customTypeface, beatPeriod,
            Modifier.onStage(
                signSize = if (editing) stage.signSize else window,
                slot = with(density) { stage.slot.let { Rect(it.left.toPx(), it.top.toPx(), it.right.toPx(), it.bottom.toPx()) } },
                border = MaterialTheme.colorScheme.outline,
                progress = { progress.value },
            ),
        )

        if (editing) {
            // The preview is a button: tap it to go full screen.
            val slot = stage.slot
            Box(
                Modifier.absoluteOffset(slot.left, slot.top).size(slot.right - slot.left, slot.bottom - slot.top)
                    .clip(RoundedCornerShape(PREVIEW_CORNER))
                    .clickable(onClickLabel = stringResource(R.string.cd_show_full)) { editing = false }
                    .semantics { contentDescription = config.text },
                contentAlignment = Alignment.BottomEnd,
            ) {
                Icon(
                    painterResource(R.drawable.ic_show), null,
                    Modifier.padding(8.dp).background(Color(0x99000000), CircleShape).padding(6.dp).size(20.dp),
                    tint = Color.White,
                )
            }
        } else {
            ShowtimeOverlay(
                sign = config,
                locked = locked,
                hintTick = hintTick,
                deckHint = deckHint,
                onHintGone = { deckHint = null },
                onEdit = { editing = true },
                onUnlock = { locked = false; haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                onLockedTap = { hintTick++ },
                onBeat = {
                    beatTaps.add(System.currentTimeMillis())
                    while (beatTaps.size > 4) beatTaps.removeAt(0)
                    tappedPeriod(beatTaps)?.let { beatPeriod = it }
                },
                onSwipe = ::flipDeck,
            )
        }
        ConfettiBurst(bursts, Modifier.fillMaxSize())

        val actions = EditorActions(
            setTab = { tab = it },
            undo = { config = history.undo(config) },
            show = { editing = false },
            showLocked = { locked = true; editing = false },
            importFont = { fontPicker.launch(arrayOf("*/*")) },
            deleteFont = { id ->
                fontLibrary.delete(id)
                customFonts = fontLibrary.list()
                if (config.customFontId == id) config = config.copy(font = SignFont.SANS, customFontId = "")
            },
            saveSign = { name ->
                savedStore.save(name, config)
                saved = savedStore.list()
                toast(R.string.toast_saved)
            },
            deleteSign = { savedStore.delete(it.name); saved = savedStore.list(); deckIndex = -1 },
            setAutoplay = { autoplaySeconds = it; AutoplayStore.setSeconds(context, it) },
            sharePicture = {
                scope.launch {
                    runCatching {
                        val intent = withContext(Dispatchers.IO) { pictureShareIntent(context, config, customTypeface) }
                        context.startActivity(intent)
                    }.onFailure { toast(R.string.toast_share_failed) }
                }
            },
            shareCode = { shareText(context, resources.getString(R.string.share_subject), ConfigCodec.encode(config)) },
            copyCode = { copyToClipboard(context, "CheerScroll", ConfigCodec.encode(config)); toast(R.string.toast_copied) },
            importCode = { code ->
                val imported = ConfigCodec.decode(code)
                if (imported != null) config = imported.copy(brightnessBoost = config.brightnessBoost)
                toast(if (imported != null) R.string.toast_imported else R.string.toast_import_failed)
            },
            pickMusic = { musicPicker.launch(arrayOf("audio/*")) },
            setMusicOn = { musicOn = it; MusicStore.setEnabled(context, it) },
            removeMusic = {
                music.stop(); musicUri = null; musicOn = false
                MusicStore.setUri(context, null); MusicStore.setEnabled(context, false)
            },
            setLanguage = { lang ->
                store.save(config)
                LocaleStore.setLanguage(context, lang)
                activity?.recreate()
            },
            openUrl = { url ->
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            },
        )
        AnimatedVisibility(
            visible = editing,
            modifier = Modifier.align(if (wide) Alignment.CenterEnd else Alignment.BottomCenter),
            enter = (if (wide) slideInHorizontally { it } else slideInVertically { it }) + fadeIn(),
            exit = (if (wide) slideOutHorizontally { it } else slideOutVertically { it }) + fadeOut(),
        ) {
            val edge = 24.dp
            EditorPanel(
                config = config,
                onConfig = { config = it },
                state = EditorState(
                    tab, history.canUndo(config), saved, customFonts, LocaleStore.language(context),
                    musicUri != null, musicOn, autoplaySeconds,
                ),
                actions = actions,
                typeface = fontLibrary::typeface,
                wide = wide,
                shape = if (wide) RoundedCornerShape(topStart = edge, bottomStart = edge) else RoundedCornerShape(topStart = edge, topEnd = edge),
                modifier = if (wide) Modifier.fillMaxHeight().width(stage.panel) else Modifier.fillMaxWidth().height(stage.panel),
                contentModifier = Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        if (wide) WindowInsetsSides.End + WindowInsetsSides.Vertical else WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
                ),
            )
        }
    }
}

// ---- Stage: where the sign sits ----

private val PREVIEW_CORNER = 18.dp

private class DpBox(val left: Dp, val top: Dp, val right: Dp, val bottom: Dp)

/** While editing: the sign's true size, the [slot] its preview occupies, and the [panel]'s width or height. */
private class Stage(val signSize: IntSize, val slot: DpBox, val panel: Dp)

/** The shape the sign will have when shown, so the preview is true to life even if the phone is held differently. */
@Composable
private fun previewSize(window: IntSize, orientation: SignOrientation): IntSize {
    // Tablets on recent Android ignore orientation requests: there the sign simply fills the window.
    val ignoresOrientation = Build.VERSION.SDK_INT >= 36 && LocalConfiguration.current.smallestScreenWidthDp >= 600
    val long = maxOf(window.width, window.height)
    val short = minOf(window.width, window.height)
    return when {
        ignoresOrientation || orientation == SignOrientation.AUTO -> window
        orientation == SignOrientation.LANDSCAPE -> IntSize(long, short)
        else -> IntSize(short, long)
    }
}

/** Split the window: preview on top in a tall window, on the left in a wide one. */
@Composable
private fun stageLayout(width: Dp, height: Dp, wide: Boolean, sign: IntSize): Stage {
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    val dir = LocalLayoutDirection.current
    val margin = 12.dp
    val left = insets.calculateLeftPadding(dir) + margin
    val top = insets.calculateTopPadding() + margin
    val aspect = sign.width.coerceAtLeast(1).toFloat() / sign.height.coerceAtLeast(1)

    val panelWidth = if (wide) (width * 0.56f).coerceAtMost(760.dp) else width
    val roomW = if (wide) width - panelWidth - left - margin else width - left - insets.calculateRightPadding(dir) - margin
    val roomH = if (wide) height - top - insets.calculateBottomPadding() - margin else height * 0.26f
    val w = minOf(roomW, roomH * aspect).coerceAtLeast(1.dp)
    val h = w / aspect
    val x = left + (roomW - w) / 2
    val y = if (wide) top + (roomH - h) / 2 else top
    return Stage(sign, DpBox(x, y, x + w, y + h), if (wide) panelWidth else height - (y + h + margin))
}

/**
 * Lay the sign out at [signSize] and scale it — full window at [progress] 0, inside [slot] at 1.
 * Scaling the finished drawing keeps the preview exact and the transition free of re-rendering.
 */
private fun Modifier.onStage(signSize: IntSize, slot: Rect, border: Color, progress: () -> Float): Modifier {
    val w = signSize.width.coerceAtLeast(1).toFloat()
    val h = signSize.height.coerceAtLeast(1).toFloat()
    fun fit(room: Rect) = minOf(room.width / w, room.height / h)
    return layout { measurable, constraints ->
        val placeable = measurable.measure(Constraints.fixed(signSize.width, signSize.height))
        val full = Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.placeWithLayer(0, 0) {
                val t = progress()
                val scale = lerp(fit(full), fit(slot), t)
                val center = lerp(full.center, slot.center, t)
                scaleX = scale; scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
                translationX = center.x - w * scale / 2f
                translationY = center.y - h * scale / 2f
                shape = RoundedCornerShape(PREVIEW_CORNER.toPx() / scale * t)
                clip = t > 0f
            }
        }
    }.drawWithContent {
        drawContent()
        val t = progress()
        if (t > 0f) {
            val scale = fit(slot)
            drawRoundRect(
                border.copy(alpha = 0.7f * t), cornerRadius = CornerRadius(PREVIEW_CORNER.toPx() / scale),
                style = Stroke(2.dp.toPx() / scale),
            )
        }
    }
}

// ---- Showing the sign ----

/**
 * Touch handling and hints over the full-screen sign. Tap to edit (or, in beat mode, to tap out
 * the tempo), hold to edit or unlock, swipe between saved signs. Hints fade so the sign stays pure,
 * and a locked sign ignores everything but the hold.
 */
@Composable
private fun ShowtimeOverlay(
    sign: SignConfig,
    locked: Boolean,
    hintTick: Int,
    deckHint: String?,
    onHintGone: () -> Unit,
    onEdit: () -> Unit,
    onUnlock: () -> Unit,
    onLockedTap: () -> Unit,
    onBeat: () -> Unit,
    onSwipe: (Int) -> Unit,
) {
    val hold by rememberUpdatedState(if (locked) onUnlock else onEdit)
    val tap by rememberUpdatedState(if (sign.beat) onBeat else if (locked) onLockedTap else onEdit)
    val swipe by rememberUpdatedState(onSwipe)
    val hint = deckHint ?: stringResource(
        if (locked) R.string.lock_hint else if (sign.beat) R.string.hint_edit_hold else R.string.hint_edit_tap,
    )

    var hintVisible by remember { mutableStateOf(true) }
    val a11y = LocalAccessibilityManager.current
    LaunchedEffect(locked, hintTick, deckHint) {
        hintVisible = true
        delay(a11y?.calculateRecommendedTimeoutMillis(3500, containsText = true, containsControls = true) ?: 3500)
        hintVisible = false
        onHintGone()
    }

    Box(
        Modifier.fillMaxSize()
            .semantics { contentDescription = sign.text; onClick(label = hint) { hold(); true } }
            .pointerInput(Unit) { detectTapGestures(onTap = { tap() }, onLongPress = { hold() }) }
            .pointerInput(locked) {
                if (locked) return@pointerInput
                var dx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dx = 0f },
                    onHorizontalDrag = { _, d -> dx += d },
                    onDragEnd = { if (kotlin.math.abs(dx) > 48.dp.toPx()) swipe(if (dx < 0f) 1 else -1) },
                )
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(hintVisible, enter = fadeIn(), exit = fadeOut(tween(600))) {
            Surface(
                Modifier.windowInsetsPadding(WindowInsets.displayCutout).padding(20.dp),
                shape = CircleShape, color = Color(0xCC000000), contentColor = Color.White,
            ) {
                Row(
                    Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (deckHint == null) {
                        Icon(painterResource(if (locked) R.drawable.ic_lock else R.drawable.ic_edit), null, Modifier.size(18.dp))
                    }
                    Text(hint, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** What a running countdown reads right now, or null when there is none. Calls [onZero] at the end. */
@Composable
private fun rememberCountdown(kind: Countdown, running: Boolean, restartKey: Any, onZero: () -> Unit): String? {
    val zero by rememberUpdatedState(onZero)
    val end = remember(kind, running, restartKey) { if (running) kind.endsAt(System.currentTimeMillis()) else null }
    var label by remember(end) { mutableStateOf(end?.let { countdownLabel(it - System.currentTimeMillis()) }) }
    LaunchedEffect(end) {
        if (end == null) return@LaunchedEffect
        while (label != null) {
            val left = end - System.currentTimeMillis()
            delay((left % 1000L).coerceAtLeast(1L))   // wake exactly as the second turns over
            label = countdownLabel(end - System.currentTimeMillis())
        }
        zero()
    }
    return label
}

/** Seconds per beat from recent tap times, or null until there are two. */
internal fun tappedPeriod(taps: List<Long>): Float? =
    if (taps.size < 2) null else ((taps.last() - taps.first()) / 1000f / (taps.size - 1)).coerceIn(0.34f, 2f)

/** Step through [size] saved signs, wrapping round. [current] is -1 before the first step. */
internal fun nextDeckIndex(current: Int, size: Int, step: Int): Int = when {
    current !in 0 until size -> if (step > 0) 0 else size - 1
    else -> (current + step).mod(size)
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
