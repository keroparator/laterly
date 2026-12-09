package com.keroparator.laterly.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.NightMode
import com.keroparator.laterly.data.AppLanguage
import com.keroparator.laterly.data.Item
import com.keroparator.laterly.data.ItemType
import com.keroparator.laterly.data.PreviewState
import com.keroparator.laterly.data.SaveResult
import com.keroparator.laterly.data.ThemeMode
import com.keroparator.laterly.share.SavedCard
import com.keroparator.laterly.ui.list.ItemActions
import com.keroparator.laterly.ui.list.ListScaffold
import com.keroparator.laterly.ui.list.ListState
import com.keroparator.laterly.ui.settings.SettingsScreen
import com.keroparator.laterly.ui.theme.LaterlyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Telefon olmadan ekranları görmek için görüntü testleri (Paparazzi). */
@RunWith(Parameterized::class)
class ScreensTest(private val dark: Boolean, private val locale: String) {

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "dark={0},{1}")
        fun params() = listOf(arrayOf(false, "tr"), arrayOf(true, "tr"), arrayOf(false, "en"))
    }

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(
            nightMode = if (dark) NightMode.NIGHT else NightMode.NOTNIGHT,
            locale = locale,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private val mode get() = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
    private val now = System.currentTimeMillis()

    private fun item(id: Long, title: String?, site: String?, type: ItemType, ageMin: Long, read: Boolean = false, text: String? = null) =
        Item(
            id = id, url = if (type == ItemType.NOTE) null else "https://example.com/$id", text = text,
            title = title, siteName = site, imageUrl = null, type = type,
            createdAt = now - ageMin * 60_000, readAt = if (read) now - id * 1000 else null,
            previewState = PreviewState.DONE,
        )

    private val sample = ListState(
        loaded = true,
        queue = listOf(
            item(1, "Rust ile güvenli eşzamanlılık: sahiplik modelini anlamak", "Medium", ItemType.TEXT, 3),
            item(2, "Bursa'da bir hafta sonu — 4K yürüyüş turu", "YouTube", ItemType.VIDEO, 75),
            item(3, "Lex Fridman Podcast #412 — Yapay zekâ ve bilinç", "Spotify", ItemType.AUDIO, 60 * 26),
            item(4, null, null, ItemType.NOTE, 60 * 50, text = "Kitap önerisi: Dune serisi, özellikle ikinci kitap."),
            item(5, "Pixel 9 için en iyi 10 uygulama", "play.google.com", ItemType.OTHER, 60 * 24 * 9),
        ),
        done = listOf(
            item(6, "Jetpack Compose'da performans ipuçları", "developer.android.com", ItemType.TEXT, 60 * 30, read = true),
        ),
    )

    private val noActions = ItemActions({}, {}, {}, {}, {})

    @Composable
    private fun Themed(content: @Composable () -> Unit) = LaterlyTheme(mode, content)

    @Test fun list() = paparazzi.snapshot {
        Themed { ListScaffold(sample, noActions, SnackbarHostState(), onAdd = {}, onOpenSettings = {}) }
    }

    @Test fun empty() = paparazzi.snapshot {
        Themed { ListScaffold(ListState(loaded = true), noActions, SnackbarHostState(), onAdd = {}, onOpenSettings = {}) }
    }

    @Test fun settings() = paparazzi.snapshot {
        Themed { SettingsScreen(mode, AppLanguage.SYSTEM, {}, {}, {}) }
    }

    @Test fun shareCard() = paparazzi.snapshot {
        Themed {
            Box(Modifier.fillMaxSize().background(Color(0xFF6E7B8B)), contentAlignment = Alignment.BottomCenter) {
                SavedCard(SaveResult.Saved(1))
            }
        }
    }
}
