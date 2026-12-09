package com.keroparator.laterly.ui.list

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.keroparator.laterly.R
import com.keroparator.laterly.data.Item
import com.keroparator.laterly.ui.components.ItemThumbnail
import com.keroparator.laterly.ui.theme.LocalLaterlyColors

/**
 * iOS tarzı bağlam menüsü: arka plan bulanıklaşır, öğe büyüyerek öne çıkar, altında eylemler.
 * Bulanıklık Android 12+ ve destekleyen cihazlarda; diğerlerinde koyulaştırma.
 */
@Composable
fun ItemContextMenu(
    item: Item,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onToggleRead: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BlurBehindWindow()
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            ContextMenuContent(item, onDismiss, onOpen, onToggleRead, onShare, onCopy, onDelete)
        }
    }
}

@Composable
private fun BlurBehindWindow() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (window != null) {
            val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                window.windowManager.isCrossWindowBlurEnabled
            if (canBlur) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply { blurBehindRadius = 70 }
                window.setDimAmount(0.18f)
            } else {
                window.setDimAmount(0.45f)
            }
        }
        onDispose { }
    }
}

@Composable
internal fun ContextMenuContent(
    item: Item,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onToggleRead: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalLaterlyColors.current
    val appear = remember { MutableTransitionState(false).apply { targetState = true } }

    fun run(action: () -> Unit) = { onDismiss(); action() }

    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .systemBarsPadding()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visibleState = appear,
            enter = scaleIn(spring(dampingRatio = 0.72f, stiffness = 500f), initialScale = 0.88f) + fadeIn(),
        ) {
            Column(Modifier.widthIn(max = 420.dp)) {
                // Öne çıkan önizleme kartı
                Row(
                    Modifier
                        .fillMaxWidth()
                        .shadow(24.dp, RoundedCornerShape(20.dp), spotColor = Color.Black.copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.card)
                        .clickable(onClick = run(onOpen))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ItemThumbnail(item, size = 72.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            item.displayTitle(),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            item.subtitle(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryLabel,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                // Eylemler
                Column(
                    Modifier
                        .width(260.dp)
                        .shadow(24.dp, RoundedCornerShape(16.dp), spotColor = Color.Black.copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.card)
                ) {
                    if (item.url != null) {
                        MenuRow(stringResource(R.string.open), Icons.AutoMirrored.Rounded.OpenInNew, run(onOpen))
                        MenuSeparator()
                    }
                    MenuRow(
                        stringResource(if (item.isRead) R.string.mark_unread else R.string.mark_read),
                        if (item.isRead) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.CheckCircle,
                        run(onToggleRead),
                    )
                    MenuSeparator()
                    MenuRow(stringResource(R.string.share), Icons.Outlined.Share, run(onShare))
                    MenuSeparator()
                    MenuRow(
                        stringResource(if (item.url != null) R.string.copy_link else R.string.copy_text),
                        Icons.Outlined.ContentCopy,
                        run(onCopy),
                    )
                    Box(Modifier.fillMaxWidth().height(8.dp).background(colors.groupedBackground.copy(alpha = 0.6f)))
                    MenuRow(stringResource(R.string.delete), Icons.Outlined.Delete, run(onDelete), color = colors.swipeDelete)
                }
            }
        }
    }
}

@Composable
private fun MenuRow(text: String, icon: ImageVector, onClick: () -> Unit, color: Color = Color.Unspecified) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .height(46.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Icon(
            icon,
            contentDescription = null,
            tint = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun MenuSeparator() {
    HorizontalDivider(thickness = 0.5.dp, color = LocalLaterlyColors.current.separator)
}
