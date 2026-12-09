package com.keroparator.laterly.ui.list

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.keroparator.laterly.R
import com.keroparator.laterly.data.Item
import com.keroparator.laterly.data.PreviewState
import com.keroparator.laterly.ui.components.ItemThumbnail
import com.keroparator.laterly.ui.components.icon
import com.keroparator.laterly.ui.components.label
import com.keroparator.laterly.ui.components.relativeTime
import com.keroparator.laterly.ui.theme.LocalLaterlyColors
import kotlinx.coroutines.delay

private val ThumbSize = 60.dp
private val RowPadding = 14.dp

/**
 * Liste satırı. Sağa kaydır: okundu/okunmadı. Sola kaydır: sil.
 * Uzun bas: menü (okundu, paylaş, kopyala, sil).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemRow(
    item: Item,
    shape: Shape,
    showSeparator: Boolean,
    onOpen: () -> Unit,
    onToggleRead: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLaterlyColors.current
    val haptics = LocalHapticFeedback.current
    val toggle by rememberUpdatedState(onToggleRead)
    val delete by rememberUpdatedState(onDelete)

    // Kaydedilmeyen durum: "Geri al" ile aynı kimlikle dönen satır temiz başlar.
    val density = LocalDensity.current
    val dismissState = remember {
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            density = density,
            positionalThreshold = { distance -> distance * 0.35f },
        )
    }
    // Eylemi yalnız kaydırma yerine oturduktan sonra uygula (sürükleme sırasında değil).
    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                toggle()
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.EndToStart -> {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                delete()
                // Satır listeden kalkınca bu iş iptal olur; hızlı "Geri al"da satır yerine döner.
                delay(700)
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    var menuOpen by remember { mutableStateOf(false) }

    Box(modifier.padding(horizontal = 16.dp).clip(shape)) {
        SwipeToDismissBox(
            state = dismissState,
            backgroundContent = {
                val direction = dismissState.dismissDirection
                val active = dismissState.targetValue != SwipeToDismissBoxValue.Settled
                val bg by animateColorAsState(
                    when {
                        direction == SwipeToDismissBoxValue.StartToEnd -> colors.swipeRead
                        direction == SwipeToDismissBoxValue.EndToStart -> colors.swipeDelete
                        else -> Color.Transparent
                    },
                    label = "swipeBg",
                )
                val iconScale by animateFloatAsState(if (active) 1.15f else 0.85f, label = "swipeIcon")
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(bg)
                        .padding(horizontal = 24.dp),
                    contentAlignment = if (direction == SwipeToDismissBoxValue.EndToStart) {
                        Alignment.CenterEnd
                    } else {
                        Alignment.CenterStart
                    },
                ) {
                    val icon = when {
                        direction == SwipeToDismissBoxValue.EndToStart -> Icons.Rounded.Delete
                        item.isRead -> Icons.AutoMirrored.Rounded.Undo
                        else -> Icons.Rounded.CheckCircle
                    }
                    if (direction != SwipeToDismissBoxValue.Settled) {
                        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.scale(iconScale))
                    }
                }
            },
        ) {
            Box {
                RowContent(
                    item = item,
                    showSeparator = showSeparator,
                    modifier = Modifier
                        .background(colors.card)
                        .combinedClickable(
                            onClick = onOpen,
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuOpen = true
                            },
                        ),
                )
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    shape = RoundedCornerShape(14.dp),
                    containerColor = colors.card,
                ) {
                    MenuItem(
                        text = stringResource(if (item.isRead) R.string.mark_unread else R.string.mark_read),
                        icon = { Icon(if (item.isRead) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.CheckCircle, null) },
                    ) { menuOpen = false; onToggleRead() }
                    MenuItem(stringResource(R.string.share), { Icon(Icons.Outlined.Share, null) }) {
                        menuOpen = false; onShare()
                    }
                    MenuItem(
                        stringResource(if (item.url != null) R.string.copy_link else R.string.copy_text),
                        { Icon(Icons.Outlined.ContentCopy, null) },
                    ) { menuOpen = false; onCopy() }
                    HorizontalDivider(color = colors.separator)
                    MenuItem(
                        text = stringResource(R.string.delete),
                        icon = { Icon(Icons.Outlined.Delete, null, tint = colors.swipeDelete) },
                        color = colors.swipeDelete,
                    ) { menuOpen = false; onDelete() }
                }
            }
        }
    }
}

@Composable
private fun MenuItem(
    text: String,
    icon: @Composable () -> Unit,
    color: Color = Color.Unspecified,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(text, color = color, style = MaterialTheme.typography.bodyLarge) },
        trailingIcon = icon,
        onClick = onClick,
    )
}

@Composable
private fun RowContent(item: Item, showSeparator: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalLaterlyColors.current
    val dim = if (item.isRead) 0.55f else 1f
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = RowPadding, end = RowPadding, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ItemThumbnail(item, size = ThumbSize, modifier = Modifier.alpha(if (item.isRead) 0.6f else 1f))
            Spacer(Modifier.width(RowPadding))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.displayTitle(),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = dim),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        item.type.icon(),
                        contentDescription = item.type.label(),
                        tint = colors.forType(item.type).copy(alpha = dim),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = item.subtitle(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (item.isRead) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.done_badge),
                    tint = colors.swipeRead,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (showSeparator) {
            HorizontalDivider(
                modifier = Modifier.padding(start = RowPadding + ThumbSize + RowPadding),
                thickness = 0.5.dp,
                color = colors.separator,
            )
        }
    }
}

@Composable
private fun Item.displayTitle(): String =
    title ?: text?.lineSequence()?.firstOrNull { it.isNotBlank() }?.take(140)
        ?: url ?: stringResource(R.string.untitled)

@Composable
private fun Item.subtitle(): String {
    val time = relativeTime(createdAt)
    val source = when {
        url == null -> type.label()
        previewState == PreviewState.PENDING && title == null -> stringResource(R.string.link_pending)
        else -> siteName ?: type.label()
    }
    return "$source · $time"
}
