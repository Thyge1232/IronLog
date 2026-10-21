package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sparkles
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.SheetSectionContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FullPromptSheet(
    prompt: String,
    onDismiss: () -> Unit,
    onCopy: () -> Unit
) {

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
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = "Copy prompt",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    ) {
        Spacer(Modifier.height(12.dp))
        IronLogSheetSection(title = null) {
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                SelectionContainer {
                    val promptScrollState = rememberScrollState()
                    Text(
                        text = prompt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(promptScrollState)
                            .scrollAwareFadeEdgesVertical(
                                color = SheetSectionContainer,
                                canScrollUp = promptScrollState.canScrollBackward,
                                canScrollDown = promptScrollState.canScrollForward
                            ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
