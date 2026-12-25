package net.dkly.cheerscroll

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** The app's legal pages. They ship inside the app, so they can be read offline. */
enum class LegalPage(@param:StringRes val title: Int, @param:RawRes val text: Int) {
    PRIVACY(R.string.legal_privacy, R.raw.privacy),
    TERMS(R.string.legal_terms, R.raw.terms),
    DISCLAIMER(R.string.legal_disclaimer, R.raw.disclaimer),
}

/**
 * One [page], full screen. The files in `res/raw` are Markdown so GitHub shows them properly too;
 * only what they use is understood here: "## " headings, "- " bullets and plain paragraphs.
 */
@Composable
fun LegalDialog(page: LegalPage, onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val blocks = remember(page, resources) {
        resources.openRawResource(page.text).bufferedReader().readLines()
            .filter { it.isNotBlank() && !it.startsWith("# ") }   // the title is in the bar already
    }
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.cd_close))
                    }
                    Text(
                        stringResource(page.title),
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                    SelectionContainer {
                        Column(
                            Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) { blocks.forEach { LegalBlock(it) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalBlock(line: String) {
    val body = MaterialTheme.typography.bodyLarge
    when {
        line.startsWith("## ") -> Text(
            line.removePrefix("## "),
            Modifier.padding(top = 12.dp).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        line.startsWith("- ") -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("•", style = body)
            Text(line.removePrefix("- "), style = body)
        }
        else -> Text(line, style = body)
    }
}
