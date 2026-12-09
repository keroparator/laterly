package com.keroparator.laterly.share

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keroparator.laterly.R
import com.keroparator.laterly.appContainer
import com.keroparator.laterly.data.SaveResult
import com.keroparator.laterly.ui.theme.LaterlyTheme
import com.keroparator.laterly.ui.theme.LocalLaterlyColors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Paylaş menüsünden gelir: içeriği hemen kaydeder, altta kısa bir onay kartı gösterir, kapanır.
 * Ana uygulamayı açmaz; kullanıcı bulunduğu uygulamada kalır.
 */
class ShareActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = appContainer

        val text = intent.takeIf { it.action == Intent.ACTION_SEND }
            ?.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        val subject = intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString()

        // Kayıt uygulama kapsamında: kullanıcı kartı erken kapatsa da tamamlanır.
        val result = CompletableDeferred<SaveResult>()
        if (savedInstanceState == null) {
            container.appScope.launch {
                result.complete(runCatching { container.items.save(text, subject) }.getOrDefault(SaveResult.Empty))
            }
        } else {
            result.complete(SaveResult.Saved(-1))
        }

        val theme = container.settings.themeModeBlocking()
        setContent {
            LaterlyTheme(theme) {
                var saveResult by remember { mutableStateOf<SaveResult?>(null) }
                var visible by remember { mutableStateOf(false) }
                val haptics = LocalHapticFeedback.current

                LaunchedEffect(Unit) {
                    visible = true
                    saveResult = result.await()
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    delay(1_300)
                    visible = false
                    delay(250)
                    finish()
                }

                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { finish() },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    AnimatedVisibility(
                        visible = visible,
                        enter = slideInVertically(spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
                        exit = slideOutVertically { it / 2 } + fadeOut(),
                    ) {
                        SavedCard(saveResult)
                    }
                }
            }
        }
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, android.R.anim.fade_out)
    }
}

@Composable
internal fun SavedCard(result: SaveResult?) {
    val colors = LocalLaterlyColors.current
    val (icon, tint, message) = when (result) {
        null -> Triple(null, colors.accent, stringResource(R.string.share_saved))
        is SaveResult.Saved -> Triple(Icons.Rounded.Check, colors.swipeRead, stringResource(R.string.share_saved))
        is SaveResult.MovedToTop -> Triple(Icons.Rounded.VerticalAlignTop, colors.accent, stringResource(R.string.share_moved))
        SaveResult.Empty -> Triple(Icons.Rounded.ErrorOutline, colors.other, stringResource(R.string.share_empty))
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        shadowElevation = 12.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(visible = icon != null, enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn()) {
                    if (icon != null) Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
