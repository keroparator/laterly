package com.keroparator.laterly.ui.list

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.keroparator.laterly.R
import com.keroparator.laterly.data.Item
import com.keroparator.laterly.data.PreviewState
import com.keroparator.laterly.ui.components.ItemThumbnail
import com.keroparator.laterly.ui.components.icon
import com.keroparator.laterly.ui.components.label
import com.keroparator.laterly.ui.components.relativeTime
import com.keroparator.laterly.ui.theme.LocalLaterlyColors
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val ThumbSize = 60.dp
private val RowPadding = 14.dp
private val RevealWidth = 92.dp
private val CapsuleGap = 8.dp

/**
 * Liste satırı, iOS 26 tarzı kaydırma eylemleriyle:
 * sağa kaydır → okundu kapsülü, sola kaydır → sil kapsülü. Sonuna kadar kaydırınca eylem hemen olur.
 * Uzun bas → [onLongPress] (bulanık arka planlı menü).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemRow(
    item: Item,
    shape: Shape,
    showSeparator: Boolean,
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onOpen: () -> Unit,
    onToggleRead: () -> Unit,
    onDelete: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLaterlyColors.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val openChange by rememberUpdatedState(onOpenChange)
    val toggle by rememberUpdatedState(onToggleRead)
    val delete by rememberUpdatedState(onDelete)

    BoxWithConstraints(modifier.padding(horizontal = 16.dp).clip(shape).background(colors.card)) {
        val widthPx = constraints.maxWidth.toFloat()
        val revealPx = with(density) { RevealWidth.toPx() }
        val fullPx = widthPx * 0.55f

        // Tek Animatable: yeni sürükleme, süren yerleşme animasyonunu durdurur (çakışma yok).
        val anim = remember { Animatable(0f) }
        val dragX = anim.value
        var dragAcc by remember { mutableFloatStateOf(0f) }
        var pastFull by remember { mutableStateOf(false) }
        val settleSpec = spring<Float>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)

        suspend fun settleTo(target: Float, velocity: Float = 0f) {
            anim.animateTo(target, settleSpec, velocity)
        }

        // Başka bir satır açılınca ya da liste kayınca bu satır kapanır.
        LaunchedEffect(isOpen) { if (!isOpen && anim.value != 0f) settleTo(0f) }

        fun fullDelete() {
            openChange(false)
            scope.launch {
                settleTo(-widthPx)
                delete()
                // Satır listeden kalkınca bu iş iptal olur; hızlı "Geri al"da satır yerine döner.
                delay(500)
                anim.snapTo(0f)
            }
        }

        fun fullToggle() {
            toggle()
            openChange(false)
            scope.launch { settleTo(0f) }
        }

        val dragState = rememberDraggableState { delta ->
            dragAcc = (dragAcc + delta).coerceIn(-widthPx, widthPx)
            val target = dragAcc
            scope.launch { anim.snapTo(target) }
            val nowPast = abs(target) >= fullPx
            if (nowPast != pastFull) {
                pastFull = nowPast
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
        }

        // Arka plan: kenara yapışık, kaydırdıkça büyüyen kapsül.
        val revealed = with(density) { (abs(dragX).toDp() - CapsuleGap * 2).coerceAtLeast(0.dp) }
        if (dragX != 0f) {
            // matchParentSize: satır ölçüldükten sonra ölçülür, kapsül satır boyunca uzanır.
            Box(
                Modifier.matchParentSize().padding(CapsuleGap),
                contentAlignment = if (dragX < 0f) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                if (dragX < 0f) {
                    SwipeCapsule(
                        width = revealed,
                        color = colors.swipeDelete,
                        icon = Icons.Rounded.Delete,
                        label = stringResource(R.string.delete),
                        onClick = ::fullDelete,
                    )
                } else {
                    SwipeCapsule(
                        width = revealed,
                        color = if (item.isRead) colors.accent else colors.swipeRead,
                        icon = if (item.isRead) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.Check,
                        label = stringResource(if (item.isRead) R.string.mark_unread_short else R.string.mark_read_short),
                        onClick = ::fullToggle,
                    )
                }
            }
        }

        RowContent(
            item = item,
            showSeparator = showSeparator,
            modifier = Modifier
                .offset { IntOffset(dragX.roundToInt(), 0) }
                .background(colors.card)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = {
                        anim.stop()
                        dragAcc = anim.value
                        openChange(true)
                    },
                    onDragStopped = { velocity ->
                        pastFull = false
                        val x = dragAcc
                        when {
                            x <= -fullPx || (x < -revealPx && velocity < -3000f) -> fullDelete()
                            x >= fullPx || (x > revealPx && velocity > 3000f) -> fullToggle()
                            x < -revealPx / 2 -> settleTo(-revealPx, velocity)
                            x > revealPx / 2 -> settleTo(revealPx, velocity)
                            else -> {
                                openChange(false)
                                settleTo(0f, velocity)
                            }
                        }
                    },
                )
                .combinedClickable(
                    onClick = {
                        if (anim.value != 0f) {
                            openChange(false)
                            scope.launch { settleTo(0f) }
                        } else {
                            onOpen()
                        }
                    },
                    onLongClick = {
                        if (anim.value == 0f) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPress()
                        }
                    },
                ),
        )
    }
}

@Composable
private fun SwipeCapsule(
    width: Dp,
    color: Color,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (width <= 0.dp) return
    Box(
        modifier
            .width(width)
            .fillMaxHeight()
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
            if (width > 64.dp) {
                Text(
                    label,
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun RowContent(item: Item, showSeparator: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalLaterlyColors.current
    val dim = if (item.isRead) 0.6f else 1f
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = RowPadding, end = RowPadding, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ItemThumbnail(item, size = ThumbSize, modifier = Modifier.alpha(if (item.isRead) 0.7f else 1f))
            Spacer(Modifier.width(RowPadding))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.displayTitle(),
                    style = MaterialTheme.typography.titleMedium,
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
internal fun Item.displayTitle(): String =
    title ?: text?.lineSequence()?.firstOrNull { it.isNotBlank() }?.take(140)
        ?: url ?: stringResource(R.string.untitled)

@Composable
internal fun Item.subtitle(): String {
    val time = relativeTime(createdAt)
    val source = when {
        url == null -> type.label()
        previewState == PreviewState.PENDING && title == null -> stringResource(R.string.link_pending)
        else -> siteName ?: type.label()
    }
    return "$source · $time"
}
