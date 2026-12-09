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
import com.keroparator.laterly.ui.list.ContextMenuContent
import com.keroparator.laterly.ui.list.HomeScaffold
import com.keroparator.laterly.ui.list.HomeTab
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

    // Sabit saat: 9 Aralık 2026 Çarşamba 19:30 → "İyi akşamlar"
    private val fixedNow = java.time.ZonedDateTime.of(2026, 12, 9, 19, 30, 0, 0, java.time.ZoneId.systemDefault())
        .toInstant().toEpochMilli()

    private val mode get() = if (dark) ThemeMode.DARK else ThemeMode.LIGHT

    private fun item(id: Long, title: String?, site: String?, type: ItemType, ageMin: Long, read: Boolean = false, text: String? = null) =
        Item(
            id = id, url = if (type == ItemType.NOTE) null else "https://example.com/$id", text = text,
            title = title, siteName = site, imageUrl = null, type = type,
            createdAt = fixedNow - ageMin * 60_000, readAt = if (read) fixedNow - id * 1000 else null,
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
    private fun Themed(content: @Composable () -> Unit) = LaterlyTheme(mode) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            content = content,
        )
    }


    @Composable
    private fun Home(state: ListState, tab: HomeTab, query: String = "") = HomeScaffold(
        state = state, tab = tab, onTabChange = {}, actions = noActions, snackbar = SnackbarHostState(),
        onAdd = {}, onOpenSettings = {}, now = fixedNow, initialQuery = query,
    )

    @Test fun list() = paparazzi.snapshot { Themed { Home(sample, HomeTab.QUEUE) } }

    @Test fun done() = paparazzi.snapshot { Themed { Home(sample, HomeTab.DONE) } }

    @Test fun search() = paparazzi.snapshot { Themed { Home(sample, HomeTab.SEARCH, query = "rust") } }

    @Test fun empty() = paparazzi.snapshot { Themed { Home(ListState(loaded = true), HomeTab.QUEUE) } }

    @Test fun contextMenu() = paparazzi.snapshot {
        Themed {
            Box(Modifier.fillMaxSize().background(Color(0xFF6E7B8B))) {
                ContextMenuContent(sample.queue[1], {}, {}, {}, {}, {}, {})
            }
        }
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
