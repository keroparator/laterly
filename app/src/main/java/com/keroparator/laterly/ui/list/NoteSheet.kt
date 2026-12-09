package com.keroparator.laterly.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keroparator.laterly.R
import com.keroparator.laterly.data.Item
import com.keroparator.laterly.ui.components.relativeTime
import com.keroparator.laterly.ui.theme.LocalLaterlyColors

/** Bağlantısız kaydedilen metni (not) gösterir. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteSheet(
    item: Item,
    onDismiss: () -> Unit,
    onToggleRead: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = LocalLaterlyColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    ) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            item.title?.let {
                Text(it, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
            }
            Text(
                relativeTime(item.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryLabel,
            )
            Spacer(Modifier.height(16.dp))
            SelectionContainer(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(item.text.orEmpty(), style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SheetButton(
                    text = stringResource(if (item.isRead) R.string.mark_unread else R.string.mark_read),
                    onClick = { onToggleRead(); onDismiss() },
                    modifier = Modifier.weight(1f),
                ) { Icon(if (item.isRead) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.CheckCircle, null) }
                SheetButton(null, onCopy) { Icon(Icons.Outlined.ContentCopy, stringResource(R.string.copy_text)) }
                SheetButton(null, onShare) { Icon(Icons.Outlined.Share, stringResource(R.string.share)) }
            }
        }
    }
}

@Composable
private fun SheetButton(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    FilledTonalButton(onClick = onClick, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        icon()
        if (text != null) {
            Spacer(Modifier.padding(start = 6.dp))
            Text(text, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}
