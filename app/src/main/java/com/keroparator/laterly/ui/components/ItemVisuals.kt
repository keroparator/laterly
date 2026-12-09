package com.keroparator.laterly.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.keroparator.laterly.R
import com.keroparator.laterly.data.Item
import com.keroparator.laterly.data.ItemType
import com.keroparator.laterly.ui.theme.LocalLaterlyColors

fun ItemType.icon(): ImageVector = when (this) {
    ItemType.TEXT -> Icons.AutoMirrored.Rounded.Article
    ItemType.VIDEO -> Icons.Rounded.PlayArrow
    ItemType.AUDIO -> Icons.Rounded.Headphones
    ItemType.OTHER -> Icons.Rounded.Link
    ItemType.NOTE -> Icons.AutoMirrored.Rounded.StickyNote2
}

@Composable
fun ItemType.label(): String = stringResource(
    when (this) {
        ItemType.TEXT -> R.string.type_text
        ItemType.VIDEO -> R.string.type_video
        ItemType.AUDIO -> R.string.type_audio
        ItemType.OTHER -> R.string.type_other
        ItemType.NOTE -> R.string.type_note
    }
)

/** Önizleme görseli; yoksa ya da yüklenemezse türün renkli simgesi. */
@Composable
fun ItemThumbnail(item: Item, size: Dp = 60.dp, modifier: Modifier = Modifier) {
    val tint = LocalLaterlyColors.current.forType(item.type)
    val shape = RoundedCornerShape(12.dp)
    var failed by remember(item.imageUrl) { mutableStateOf(false) }
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        if (item.imageUrl == null || failed) {
            Icon(item.type.icon(), contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.45f))
        } else {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.size(size),
            )
            if (item.type == ItemType.VIDEO) {
                Box(
                    Modifier
                        .size(size * 0.42f)
                        .clip(RoundedCornerShape(50))
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(size * 0.3f),
                    )
                }
            }
        }
    }
}
