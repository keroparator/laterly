package com.keroparator.laterly.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.keroparator.laterly.BuildConfig
import com.keroparator.laterly.R
import com.keroparator.laterly.data.AppLanguage
import com.keroparator.laterly.data.ThemeMode
import com.keroparator.laterly.ui.components.GroupedCard
import com.keroparator.laterly.ui.components.HairlineSeparator
import com.keroparator.laterly.ui.components.SectionFooter
import com.keroparator.laterly.ui.components.SectionHeader
import com.keroparator.laterly.ui.theme.LocalLaterlyColors

private const val SOURCE_URL = "https://github.com/keroparator/laterly"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    language: AppLanguage,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onBack: () -> Unit,
) {
    val colors = LocalLaterlyColors.current
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colors.groupedBackground,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.settings_title), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = colors.groupedBackground,
                    scrolledContainerColor = colors.groupedBackground,
                    navigationIconContentColor = colors.accent,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(bottom = 32.dp)
        ) {
            // Görünüm: Material segmentli düğme, iOS kart içinde.
            SectionHeader(stringResource(R.string.section_appearance))
            GroupedCard {
                val modes = listOf(
                    ThemeMode.SYSTEM to R.string.theme_system,
                    ThemeMode.LIGHT to R.string.theme_light,
                    ThemeMode.DARK to R.string.theme_dark,
                )
                SingleChoiceSegmentedButtonRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    modes.forEachIndexed { index, (mode, label) ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                        ) { Text(stringResource(label)) }
                    }
                }
            }

            // Dil: iOS tarzı onay işaretli liste.
            SectionHeader(stringResource(R.string.section_language))
            GroupedCard {
                val languages = listOf(
                    AppLanguage.SYSTEM to stringResource(R.string.lang_system),
                    AppLanguage.TURKISH to stringResource(R.string.lang_tr),
                    AppLanguage.ENGLISH to stringResource(R.string.lang_en),
                )
                languages.forEachIndexed { index, (lang, label) ->
                    SettingsRow(label, onClick = { if (lang != language) onLanguageChange(lang) }) {
                        if (lang == language) Icon(Icons.Rounded.Check, null, tint = colors.accent)
                    }
                    if (index < languages.lastIndex) HairlineSeparator()
                }
            }

            SectionHeader(stringResource(R.string.section_about))
            GroupedCard {
                SettingsRow(stringResource(R.string.about_version)) {
                    Text(BuildConfig.VERSION_NAME, color = colors.secondaryLabel, style = MaterialTheme.typography.bodyLarge)
                }
                HairlineSeparator()
                SettingsRow(
                    stringResource(R.string.source_code),
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL))) },
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = colors.tertiaryLabel, modifier = Modifier.size(20.dp))
                }
            }
            SectionFooter(stringResource(R.string.about_privacy))
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .height(52.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        trailing()
    }
}
