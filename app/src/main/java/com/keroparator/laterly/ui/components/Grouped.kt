package com.keroparator.laterly.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.keroparator.laterly.ui.theme.LocalLaterlyColors

val CardRadius = 14.dp
val GroupInset = 16.dp

/** Bölüm içindeki satırın konumuna göre köşe şekli (iOS inset grouped). */
fun rowShape(index: Int, count: Int): Shape {
    val r = CardRadius
    return when {
        count == 1 -> RoundedCornerShape(r)
        index == 0 -> RoundedCornerShape(topStart = r, topEnd = r)
        index == count - 1 -> RoundedCornerShape(bottomStart = r, bottomEnd = r)
        else -> RoundedCornerShape(0.dp)
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = GroupInset + 16.dp, end = GroupInset + 16.dp, top = 22.dp, bottom = 7.dp)
    ) {
        Text(
            text = if (trailing != null) "$text  ·  $trailing" else text,
            style = MaterialTheme.typography.labelMedium,
            color = LocalLaterlyColors.current.secondaryLabel,
        )
    }
}

@Composable
fun SectionFooter(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = LocalLaterlyColors.current.secondaryLabel,
        modifier = modifier.padding(start = GroupInset + 16.dp, end = GroupInset + 16.dp, top = 7.dp),
    )
}

/** Köşeleri yuvarlatılmış kart grubu; satırlar arasına ince ayırıcı çizer. */
@Composable
fun GroupedCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .padding(horizontal = GroupInset)
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardRadius))
            .background(LocalLaterlyColors.current.card),
        content = content,
    )
}

@Composable
fun HairlineSeparator(startIndent: Dp = 16.dp) {
    Box(
        Modifier
            .padding(start = startIndent)
            .fillMaxWidth()
            .height(0.5.dp)
            .background(LocalLaterlyColors.current.separator)
    )
}
