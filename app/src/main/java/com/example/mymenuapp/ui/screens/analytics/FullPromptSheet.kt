package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sparkles
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.SheetSectionContainer

internal data class PromptSection(val level: Int, val title: String, val body: String)

private val PromptHeading = Regex("^(#{2,3}) (.+)$")

/** Splitter prompten ved `##`/`###`, så sektionerne kan styles i stedet for at stå som én flad tekst. */
internal fun promptSections(prompt: String): List<PromptSection> {
    val sections = mutableListOf<PromptSection>()
    var level = 0
    var title = ""
    val body = StringBuilder()

    fun flush() {
        val text = body.toString().trimEnd()
        if (title.isNotEmpty() || text.isNotEmpty()) {
            sections += PromptSection(level = level, title = title, body = text)
        }
        body.clear()
    }

    prompt.lineSequence().forEach { line ->
        val heading = PromptHeading.matchEntire(line)
        if (heading != null) {
            flush()
            level = heading.groupValues[1].length
            title = heading.groupValues[2].trim()
        } else {
            body.appendLine(line)
        }
    }
    flush()
    return sections
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FullPromptSheet(
    prompt: String,
    onDismiss: () -> Unit,
    onCopy: () -> Unit
) {
    val sections = remember(prompt) { promptSections(prompt) }
    val scrollState = rememberScrollState()

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.Sparkles,
                closeContentDescription = "Close full prompt"
            ) {
                Text(
                    text = "Full AI prompt",
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = "Copy prompt",
                onPrimaryClick = onCopy
            )
        }
    ) {
        IronLogSheetSection(title = null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .scrollAwareFadeEdgesVertical(
                        color = SheetSectionContainer,
                        canScrollUp = { scrollState.canScrollBackward },
                        canScrollDown = { scrollState.canScrollForward }
                    )
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SelectionContainer {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        sections.forEach { section -> PromptSectionBlock(section) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromptSectionBlock(section: PromptSection) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (section.title.isNotEmpty()) {
            Text(
                text = section.title,
                style = if (section.level == 2) {
                    MaterialTheme.typography.titleSmall
                } else {
                    MaterialTheme.typography.labelLarge
                },
                fontWeight = FontWeight(650),
                color = if (section.level == 2) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
        if (section.body.isNotEmpty()) {
            Text(
                text = section.body,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
