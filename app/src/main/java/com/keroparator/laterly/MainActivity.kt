package com.keroparator.laterly

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.keroparator.laterly.ui.list.ListScreen
import com.keroparator.laterly.ui.list.ListViewModel
import com.keroparator.laterly.ui.settings.SettingsScreen
import com.keroparator.laterly.ui.theme.LaterlyTheme
import kotlinx.coroutines.launch

/** AppCompatActivity: Android 12 ve altında uygulama içi dil seçimi için gerekli. */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = appContainer
        val initialTheme = container.settings.themeModeBlocking()

        setContent {
            val themeMode by container.settings.themeMode.collectAsStateWithLifecycle(initialTheme)
            val scope = rememberCoroutineScope()
            // Dil değişince etkinlik yeniden oluşur; ekran bilgisi korunur.
            var showSettings by rememberSaveable { mutableStateOf(false) }
            // Seçilen dil telefonun diliyle aynıysa etkinlik yeniden oluşmaz; işaret yine de güncellensin.
            var language by remember { mutableStateOf(container.settings.language()) }

            LaterlyTheme(themeMode) {
                BackHandler(enabled = showSettings) { showSettings = false }
                AnimatedContent(
                    targetState = showSettings,
                    transitionSpec = {
                        val spec = spring<IntOffset>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                        if (targetState) {
                            (slideInHorizontally(spec) { it } + fadeIn()) togetherWith
                                (slideOutHorizontally(spec) { -it / 4 } + fadeOut())
                        } else {
                            (slideInHorizontally(spec) { -it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally(spec) { it } + fadeOut())
                        }
                    },
                    label = "screen",
                ) { settings ->
                    if (settings) {
                        SettingsScreen(
                            themeMode = themeMode,
                            language = language,
                            onThemeChange = { scope.launch { container.settings.setThemeMode(it) } },
                            onLanguageChange = {
                                language = it
                                container.settings.setLanguage(it)
                            },
                            onBack = { showSettings = false },
                        )
                    } else {
                        val vm: ListViewModel = viewModel(
                            factory = viewModelFactory { initializer { ListViewModel(container.items) } }
                        )
                        ListScreen(viewModel = vm, onOpenSettings = { showSettings = true })
                    }
                }
            }
        }
    }
}
