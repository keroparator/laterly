package com.keroparator.laterly.ui.list

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keroparator.laterly.R
import com.keroparator.laterly.data.Item
import com.keroparator.laterly.data.ItemType
import com.keroparator.laterly.data.SaveResult
import com.keroparator.laterly.share.ShareActivity
import com.keroparator.laterly.ui.components.GlassSurface
import com.keroparator.laterly.ui.components.glassStyle
import com.keroparator.laterly.ui.components.rowShape
import com.keroparator.laterly.ui.theme.LocalLaterlyColors
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class HomeTab { QUEUE, DONE, SEARCH }

private val BarHeight = 64.dp

@Composable
fun ListScreen(
    viewModel: ListViewModel,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var tab by rememberSaveable { mutableStateOf(HomeTab.QUEUE) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var openNoteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var menuItemId by rememberSaveable { mutableStateOf<Long?>(null) }

    val deletedMsg = stringResource(R.string.deleted)
    val undoLabel = stringResource(R.string.undo)
    val openFailedMsg = stringResource(R.string.open_failed)
    val copiedMsg = stringResource(R.string.copied)
    val movedMsg = stringResource(R.string.share_moved)

    fun showMessage(text: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(text, duration = SnackbarDuration.Short)
        }
    }

    val actions = ItemActions(
        open = { item ->
            if (item.url == null) {
                openNoteId = item.id
            } else if (!context.openUrl(item.url)) {
                showMessage(openFailedMsg)
            }
        },
        toggleRead = { viewModel.setRead(it, !it.isRead) },
        delete = { item ->
            viewModel.delete(item)
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar(deletedMsg, undoLabel, duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) viewModel.restore(item)
            }
        },
        share = { context.shareItem(it) },
        copy = { item ->
            context.copyToClipboard(item.url ?: item.text.orEmpty())
            // Android 13+ kendi kopyalama bildirimini gösterir.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) showMessage(copiedMsg)
        },
        longPress = { menuItemId = it.id },
    )

    HomeScaffold(
        state = state,
        tab = tab,
        onTabChange = { tab = it },
        actions = actions,
        snackbar = snackbar,
        onAdd = { showAdd = true },
        onOpenSettings = onOpenSettings,
    )

    if (showAdd) {
        AddDialog(
            onDismiss = { showAdd = false },
            onSave = { text ->
                showAdd = false
                tab = HomeTab.QUEUE
                viewModel.add(text) { result -> if (result is SaveResult.MovedToTop) showMessage(movedMsg) }
            },
        )
    }

    val all = state.queue + state.done
    menuItemId?.let { id ->
        val item = all.firstOrNull { it.id == id }
        if (item == null) {
            if (state.loaded) menuItemId = null
        } else {
            ItemContextMenu(
                item = item,
                onDismiss = { menuItemId = null },
                onOpen = { actions.open(item) },
                onToggleRead = { actions.toggleRead(item) },
                onShare = { actions.share(item) },
                onCopy = { actions.copy(item) },
                onDelete = { actions.delete(item) },
            )
        }
    }

    openNoteId?.let { id ->
        val note = all.firstOrNull { it.id == id }
        if (note == null) {
            if (state.loaded) openNoteId = null
        } else {
            NoteSheet(
                item = note,
                onDismiss = { openNoteId = null },
                onToggleRead = { actions.toggleRead(note) },
                onCopy = { actions.copy(note) },
                onShare = { actions.share(note) },
            )
        }
    }
}

internal class ItemActions(
    val open: (Item) -> Unit,
    val toggleRead: (Item) -> Unit,
    val delete: (Item) -> Unit,
    val share: (Item) -> Unit,
    val copy: (Item) -> Unit,
    val longPress: (Item) -> Unit = {},
)

/** Durumsuz ana ekran; görüntü testleri bunu doğrudan çizer. */
@Composable
internal fun HomeScaffold(
    state: ListState,
    tab: HomeTab,
    onTabChange: (HomeTab) -> Unit,
    actions: ItemActions,
    snackbar: SnackbarHostState,
    onAdd: () -> Unit,
    onOpenSettings: () -> Unit,
    now: Long = rememberNow(),
    initialQuery: String = "",
) {
    val colors = LocalLaterlyColors.current
    val inPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val hazeState = rememberHazeState(blurEnabled = !inPreview && HazeDefaults.blurEnabled())
    val listStates = HomeTab.entries.associateWith { rememberLazyListState() }
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var openRowId by remember { mutableStateOf<Long?>(null) }

    val listState = listStates.getValue(tab)
    val scrolled by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 140 }
    }
    // Liste kayınca açık kaydırma eylemi kapanır (iOS davranışı).
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { if (it) openRowId = null }
    }

    // Surface/Scaffold olmadığı için metin rengini temadan biz veriyoruz (koyu temada siyah kalmasın).
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tab",
            ) { current ->
                val rowActions = actions
                TabList(
                    tab = current,
                    state = state,
                    listState = listStates.getValue(current),
                    query = query,
                    onQueryChange = { query = it },
                    now = now,
                    openRowId = openRowId,
                    onOpenRowChange = { id, open -> openRowId = if (open) id else if (openRowId == id) null else openRowId },
                    actions = rowActions,
                    onAdd = onAdd,
                    onOpenSettings = onOpenSettings,
                )
            }
        }

        CompactTopBar(
            visible = scrolled,
            title = stringResource(tab.titleRes()),
            hazeState = hazeState,
            onOpenSettings = onOpenSettings,
        )

        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = BarHeight + 16.dp)
        )

        FloatingBar(
            tab = tab,
            onTabChange = {
                if (it == tab) {
                    // Aynı sekmeye dokununca başa dön (iOS davranışı).
                    scope.launch { listState.animateScrollToItem(0) }
                } else {
                    openRowId = null
                    onTabChange(it)
                }
            },
            onAdd = onAdd,
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
    }
}

private fun HomeTab.titleRes() = when (this) {
    HomeTab.QUEUE -> R.string.tab_queue
    HomeTab.DONE -> R.string.tab_done
    HomeTab.SEARCH -> R.string.tab_search
}

@Composable
private fun TabList(
    tab: HomeTab,
    state: ListState,
    listState: LazyListState,
    query: String,
    onQueryChange: (String) -> Unit,
    now: Long,
    openRowId: Long?,
    onOpenRowChange: (Long, Boolean) -> Unit,
    actions: ItemActions,
    onAdd: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val items = when (tab) {
        HomeTab.QUEUE -> state.queue
        HomeTab.DONE -> state.done
        HomeTab.SEARCH -> remember(query, state) { search(state.queue + state.done, query) }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        // Yüzen bar + gezinme çubuğu kadar boşluk: son satır barın altında kalmasın.
        contentPadding = PaddingValues(
            bottom = BarHeight + 28.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
        ),
    ) {
        item(key = "header", contentType = "header") {
            when (tab) {
                HomeTab.QUEUE -> GreetingHeader(state, now, onOpenSettings)
                HomeTab.DONE -> TitleHeader(
                    title = stringResource(R.string.tab_done),
                    subtitle = if (state.done.isEmpty()) null
                    else pluralStringResource(R.plurals.done_count, state.done.size, state.done.size),
                    onOpenSettings = onOpenSettings,
                )
                HomeTab.SEARCH -> Column {
                    TitleHeader(stringResource(R.string.tab_search), null, onOpenSettings)
                    SearchField(query, onQueryChange)
                }
            }
        }

        if (items.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                when {
                    !state.loaded -> Unit
                    tab == HomeTab.QUEUE && state.done.isEmpty() -> EmptyBlock(
                        Icons.Rounded.BookmarkBorder, R.string.empty_title, R.string.empty_body,
                        action = stringResource(R.string.empty_add) to onAdd,
                    )
                    tab == HomeTab.QUEUE -> EmptyBlock(Icons.Rounded.TaskAlt, R.string.all_done_title, R.string.all_done_body)
                    tab == HomeTab.DONE -> EmptyBlock(Icons.Rounded.DoneAll, R.string.done_empty_title, R.string.done_empty_body)
                    query.isBlank() -> EmptyBlock(Icons.Rounded.Search, null, R.string.search_prompt)
                    else -> EmptyBlock(Icons.Rounded.Search, R.string.search_empty, null)
                }
            }
        } else {
            item(key = "gap", contentType = "gap") { Spacer(Modifier.height(16.dp)) }
            itemsIndexed(items, key = { _, item -> item.id }, contentType = { _, _ -> "item" }) { index, item ->
                ItemRow(
                    item = item,
                    shape = rowShape(index, items.size),
                    showSeparator = index < items.size - 1,
                    isOpen = openRowId == item.id,
                    onOpenChange = { onOpenRowChange(item.id, it) },
                    onOpen = {
                        // Başka bir satır açıksa önce onu kapat (iOS davranışı).
                        val open = openRowId
                        if (open != null && open != item.id) onOpenRowChange(open, false) else actions.open(item)
                    },
                    onToggleRead = { actions.toggleRead(item) },
                    onDelete = { actions.delete(item) },
                    onLongPress = { actions.longPress(item) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

private fun search(items: List<Item>, query: String): List<Item> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    return items.filter { item ->
        listOfNotNull(item.title, item.siteName, item.url, item.text).any { it.contains(q, ignoreCase = true) }
    }
}

// --- Başlıklar ---

/** Üstte tarih, altında saate göre selam, en altta sıranın durumu. */
@Composable
private fun GreetingHeader(state: ListState, now: Long, onOpenSettings: () -> Unit) {
    val colors = LocalLaterlyColors.current
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val date = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
    val dateText = DateTimeFormatter.ofPattern("EEEE, d MMMM", locale).format(date).uppercase(locale)
    val greeting = stringResource(
        when (date.hour) {
            in 5..11 -> R.string.greeting_morning
            in 12..16 -> R.string.greeting_afternoon
            in 17..21 -> R.string.greeting_evening
            else -> R.string.greeting_night
        }
    )

    Column(
        Modifier
            .statusBarsPadding()
            .padding(start = 20.dp, end = 8.dp, top = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                dateText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.secondaryLabel,
                modifier = Modifier.weight(1f),
            )
            SettingsButton(onOpenSettings)
        }
        Text(greeting, style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(4.dp))
        Text(
            queueStatus(state),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.secondaryLabel,
            modifier = Modifier.padding(end = 12.dp),
        )
    }
}

@Composable
private fun queueStatus(state: ListState): String {
    val queue = state.queue
    if (queue.isEmpty()) {
        return stringResource(if (state.done.isEmpty()) R.string.status_nothing else R.string.status_all_done)
    }
    val base = pluralStringResource(R.plurals.queue_count, queue.size, queue.size)
    val counts = queue.groupingBy { it.type }.eachCount()
    if (counts.size < 2) return base
    val parts = counts.entries
        .sortedByDescending { it.value }
        .take(2)
        .map { (type, n) -> pluralStringResource(type.countPlural(), n, n) }
    return "$base · ${parts.joinToString(", ")}"
}

private fun ItemType.countPlural() = when (this) {
    ItemType.TEXT -> R.plurals.count_text
    ItemType.VIDEO -> R.plurals.count_video
    ItemType.AUDIO -> R.plurals.count_audio
    ItemType.NOTE -> R.plurals.count_note
    ItemType.OTHER -> R.plurals.count_other
}

@Composable
private fun TitleHeader(title: String, subtitle: String?, onOpenSettings: () -> Unit) {
    val colors = LocalLaterlyColors.current
    Column(
        Modifier
            .statusBarsPadding()
            .padding(start = 20.dp, end = 8.dp, top = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f).padding(top = 18.dp))
            SettingsButton(onOpenSettings)
        }
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = colors.secondaryLabel)
        }
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.action_settings),
            tint = LocalLaterlyColors.current.accent,
        )
    }
}

/** iOS arama kutusu: gri dolgu, büyüteç, temizle düğmesi. */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val colors = LocalLaterlyColors.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.secondaryLabel.copy(alpha = 0.12f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { focus.requestFocus() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = colors.secondaryLabel, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(6.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyLarge, color = colors.secondaryLabel)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Rounded.Cancel,
                contentDescription = stringResource(R.string.clear),
                tint = colors.tertiaryLabel,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
            )
        }
    }
}

@Composable
private fun EmptyBlock(
    icon: ImageVector,
    title: Int?,
    body: Int?,
    action: Pair<String, () -> Unit>? = null,
) {
    val colors = LocalLaterlyColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = colors.accent, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(18.dp))
        if (title != null) {
            Text(stringResource(title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
        }
        if (body != null) {
            Text(
                stringResource(body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryLabel,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(22.dp))
            Button(onClick = action.second, shape = CircleShape) {
                Text(action.first, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

// --- Barlar ---

/** Kaydırınca beliren buzlu cam üst bar: ortada küçük başlık. */
@Composable
private fun CompactTopBar(visible: Boolean, title: String, hazeState: HazeState, onOpenSettings: () -> Unit) {
    val colors = LocalLaterlyColors.current
    val progress by animateFloatAsState(if (visible) 1f else 0f, label = "topBar")
    if (progress == 0f) {
        // Görünmezken durum çubuğunun altını arka plan rengiyle yumuşakça örter.
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(
                    Brush.verticalGradient(
                        listOf(colors.groupedBackground, colors.groupedBackground.copy(alpha = 0.85f), Color.Transparent)
                    )
                )
        )
        return
    }
    Box(
        Modifier
            .fillMaxWidth()
            .hazeEffect(hazeState, glassStyle()) { alpha = progress }
    ) {
        Box(
            Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .height(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.graphicsAlpha(progress),
            )
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp).graphicsAlpha(progress)) {
                SettingsButton(onOpenSettings)
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(0.5.dp)
                .background(colors.separator.copy(alpha = colors.separator.alpha * progress))
        )
    }
}

private fun Modifier.graphicsAlpha(alpha: Float) = graphicsLayer { this.alpha = alpha }

/** iOS 26 tarzı yüzen bar: sekmeler hapı + ayrı ekle düğmesi. Kenarlara değmez. */
@Composable
private fun FloatingBar(
    tab: HomeTab,
    onTabChange: (HomeTab) -> Unit,
    onAdd: () -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLaterlyColors.current
    Row(
        modifier
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassSurface(hazeState, CircleShape, Modifier.weight(1f).height(BarHeight)) {
            Row(Modifier.fillMaxSize().padding(5.dp)) {
                TabButton(Icons.Rounded.ViewAgenda, R.string.tab_queue, tab == HomeTab.QUEUE, Modifier.weight(1f)) {
                    onTabChange(HomeTab.QUEUE)
                }
                TabButton(Icons.Rounded.CheckCircle, R.string.tab_done, tab == HomeTab.DONE, Modifier.weight(1f)) {
                    onTabChange(HomeTab.DONE)
                }
                TabButton(Icons.Rounded.Search, R.string.tab_search, tab == HomeTab.SEARCH, Modifier.weight(1f)) {
                    onTabChange(HomeTab.SEARCH)
                }
            }
        }
        GlassSurface(hazeState, CircleShape, Modifier.size(BarHeight), onClick = onAdd) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = stringResource(R.string.action_add),
                tint = colors.accent,
                modifier = Modifier.align(Alignment.Center).size(30.dp),
            )
        }
    }
}

@Composable
private fun TabButton(icon: ImageVector, label: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalLaterlyColors.current
    val tint by animateColorAsState(
        if (selected) colors.accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
        label = "tabTint",
    )
    val pill by animateColorAsState(
        if (selected) colors.accent.copy(alpha = 0.13f) else Color.Transparent,
        label = "tabPill",
    )
    Column(
        modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(pill)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
        )
    }
}

/** Dakikada bir güncellenen saat (selam ve göreli zamanlar için). */
@Composable
fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis()
        }
    }
    return now
}

// --- Sistem eylemleri ---

private fun Context.openUrl(url: String): Boolean = try {
    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE))
    true
} catch (e: ActivityNotFoundException) {
    false
}

private fun Context.shareItem(item: Item) {
    val body = listOfNotNull(item.title.takeIf { item.url != null }, item.url ?: item.text)
        .joinToString("\n")
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, body)
        item.title?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
    }
    val chooser = Intent.createChooser(send, null).apply {
        // Laterly'nin kendisini paylaşım listesinde gösterme.
        putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(this@shareItem, ShareActivity::class.java)))
    }
    startActivity(chooser)
}

private fun Context.copyToClipboard(text: String) {
    val cm = getSystemService(ClipboardManager::class.java) ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Laterly", text))
}
