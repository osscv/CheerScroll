package net.dkly.cheerscroll

import android.graphics.Typeface
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

enum class EditorTab(@param:StringRes val title: Int, @param:DrawableRes val icon: Int) {
    START(R.string.tab_start, R.drawable.ic_start),
    TEXT(R.string.tab_text, R.drawable.ic_text),
    STYLE(R.string.tab_style, R.drawable.ic_style),
    BACKGROUND(R.string.tab_background, R.drawable.ic_background),
    EFFECTS(R.string.tab_effects, R.drawable.ic_effects),
    MOTION(R.string.tab_motion, R.drawable.ic_motion),
    MORE(R.string.tab_more, R.drawable.ic_more),
}

/** Everything the editor shows that is not part of the sign itself. */
data class EditorState(
    val tab: EditorTab,
    val canUndo: Boolean,
    val saved: List<Template>,
    val customFonts: List<CustomFont>,
    val language: String,
    val musicSet: Boolean,
    val musicOn: Boolean,
    val autoplaySeconds: Int,
)

/** Everything the editor can do besides changing the sign. */
class EditorActions(
    val setTab: (EditorTab) -> Unit,
    val undo: () -> Unit,
    val show: () -> Unit,
    val showLocked: () -> Unit,
    val importFont: () -> Unit,
    val deleteFont: (String) -> Unit,
    val saveSign: (String) -> Unit,
    val deleteSign: (Template) -> Unit,
    val setAutoplay: (Int) -> Unit,
    val sharePicture: () -> Unit,
    val shareCode: () -> Unit,
    val copyCode: () -> Unit,
    val importCode: (String) -> Unit,
    val pickMusic: () -> Unit,
    val setMusicOn: (Boolean) -> Unit,
    val removeMusic: () -> Unit,
    val setLanguage: (String) -> Unit,
    val openUrl: (String) -> Unit,
)

/**
 * The editor: tabs, the controls for the open tab, and one always-visible bar with undo, lock and
 * Show. Tabs sit on top in a tall window and down the side in a [wide] one, where height is scarce.
 * All sign edits go through [onConfig], so the hoisted [SignConfig] stays the source of truth.
 */
@Composable
fun EditorPanel(
    config: SignConfig,
    onConfig: (SignConfig) -> Unit,
    state: EditorState,
    actions: EditorActions,
    typeface: (String) -> Typeface?,
    wide: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
) {
    var naming by rememberSaveable { mutableStateOf(false) }
    val askName = { naming = true }
    if (naming) NameDialog(
        suggestion = config.text.lineSequence().firstOrNull().orEmpty().trim().take(24),
        onSave = actions.saveSign,
        onDismiss = { naming = false },
    )
    Surface(modifier, shape = shape, color = MaterialTheme.colorScheme.surface) {
        if (wide) {
            Row(contentModifier) {
                Column(
                    Modifier.fillMaxHeight().width(84.dp).verticalScroll(rememberScrollState()).selectableGroup()
                        .padding(vertical = 4.dp),
                ) {
                    EditorTab.entries.forEach { TabItem(it, it == state.tab, Modifier.fillMaxWidth()) { actions.setTab(it) } }
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.weight(1f)) {
                    TabBody(config, onConfig, state, actions, typeface, askName, Modifier.weight(1f))
                    ActionBar(state.canUndo, actions, askName)
                }
            }
        } else {
            Column(contentModifier) {
                TabRow(state.tab, actions.setTab)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TabBody(config, onConfig, state, actions, typeface, askName, Modifier.weight(1f))
                ActionBar(state.canUndo, actions, askName)
            }
        }
    }
}

/** Tabs spread over the width when they fit. When they don't, they scroll and the open one stays in view. */
@Composable
private fun TabRow(selected: EditorTab, onSelect: (EditorTab) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).widthIn(min = maxWidth.coerceAtMost(720.dp))
                .selectableGroup().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            EditorTab.entries.forEach { tab ->
                val view = remember { BringIntoViewRequester() }
                if (tab == selected) LaunchedEffect(Unit) { view.bringIntoView() }
                TabItem(tab, tab == selected, Modifier.bringIntoViewRequester(view)) { onSelect(tab) }
            }
        }
    }
}

@Composable
private fun TabItem(tab: EditorTab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.sizeIn(minWidth = 48.dp, minHeight = 52.dp).selectable(selected, role = Role.Tab, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier.background(if (selected) colors.primary else colors.surface, CircleShape)
                .padding(horizontal = 12.dp, vertical = 3.dp),
        ) {
            Icon(painterResource(tab.icon), null, Modifier.size(22.dp), tint = if (selected) colors.onPrimary else colors.onSurfaceVariant)
        }
        Text(
            stringResource(tab.title),
            Modifier.padding(horizontal = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActionBar(canUndo: Boolean, actions: EditorActions, onSave: () -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = actions.undo, enabled = canUndo) {
            Icon(painterResource(R.drawable.ic_undo), stringResource(R.string.act_undo))
        }
        IconButton(onClick = onSave) {
            Icon(painterResource(R.drawable.ic_save), stringResource(R.string.act_save_sign))
        }
        IconButton(onClick = actions.showLocked) {
            Icon(painterResource(R.drawable.ic_lock), stringResource(R.string.cd_lock))
        }
        Button(
            onClick = actions.show,
            modifier = Modifier.weight(1f).height(48.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            Icon(painterResource(R.drawable.ic_show), null, Modifier.padding(end = 8.dp).size(22.dp))
            Text(stringResource(R.string.act_show), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun TabBody(
    config: SignConfig,
    onConfig: (SignConfig) -> Unit,
    state: EditorState,
    actions: EditorActions,
    typeface: (String) -> Typeface?,
    onSave: () -> Unit,
    modifier: Modifier,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        // Each tab keeps to a readable width on tablets and starts at its own top.
        key(state.tab) {
            Box(Modifier.widthIn(max = 720.dp)) {
                when (state.tab) {
                    EditorTab.START -> StartTab(config, onConfig, state.saved, typeface, state.autoplaySeconds, actions, onSave)
                    EditorTab.TEXT -> ScrollingTab { TextTab(config, onConfig, state.customFonts, typeface, actions) }
                    EditorTab.STYLE -> ScrollingTab { StyleTab(config, onConfig) }
                    EditorTab.BACKGROUND -> ScrollingTab { BackgroundTab(config, onConfig) }
                    EditorTab.EFFECTS -> ScrollingTab { EffectsTab(config, onConfig) }
                    EditorTab.MOTION -> ScrollingTab { MotionTab(config, onConfig) }
                    EditorTab.MORE -> ScrollingTab { MoreTab(config, onConfig, state, actions) }
                }
            }
        }
    }
}

@Composable
private fun ScrollingTab(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}
