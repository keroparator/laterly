package com.keroparator.laterly.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.keroparator.laterly.ui.theme.LocalLaterlyColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/** Buzlu cam stili: arkadaki içeriği bulanıklaştırıp yarı saydam renkle örter. */
@Composable
fun glassStyle(): HazeStyle {
    val colors = LocalLaterlyColors.current
    return HazeStyle(
        backgroundColor = colors.groupedBackground,
        tint = HazeTint(colors.glass),
        blurRadius = 28.dp,
        noiseFactor = 0f,
    )
}

/** Yüzen cam yüzey (alt bar, ekle düğmesi). */
@Composable
fun GlassSurface(
    hazeState: HazeState,
    shape: Shape,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalLaterlyColors.current
    Box(
        modifier
            .shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.14f))
            .clip(shape)
            .hazeEffect(hazeState, glassStyle())
            // Dalga efekti kırpıldıktan sonra: daire içinde kalır.
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .border(0.5.dp, colors.glassBorder, shape),
        content = content,
    )
}
