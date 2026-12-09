package com.keroparator.laterly.ui.list

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keroparator.laterly.R
import com.keroparator.laterly.data.Item
import com.keroparator.laterly.data.SaveResult
import com.keroparator.laterly.ui.components.SectionHeader
import com.keroparator.laterly.ui.components.rowShape
import com.keroparator.laterly.ui.theme.LocalLaterlyColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    viewModel: ListViewModel,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var showAdd by rememberSaveable { mutableStateOf(false) }
    var openNoteId by rememberSaveable { mutableStateOf<Long?>(null) }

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

    fun deleteWithUndo(item: Item) {
        viewModel.delete(item)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(deletedMsg, undoLabel, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) viewModel.restore(item)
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
        toggleRead = {
            // Üstteki satır bölüm değiştirince liste onun peşinden kaymasın; görünen yer sabit kalsın.
            listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
            viewModel.setRead(it, !it.isRead)
        },
        delete = ::deleteWithUndo,
        share = { context.shareItem(it) },
        copy = { item ->
            context.copyToClipboard(item.url ?: item.text.orEmpty())
            // Android 13+ kendi kopyalama bildirimini gösterir.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) showMessage(copiedMsg)
        },
    )

    ListScaffold(
        state = state,
        actions = actions,
        snackbar = snackbar,
        listState = listState,
        onAdd = { showAdd = true },
        onOpenSettings = onOpenSettings,
    )

    if (showAdd) {
        AddDialog(
            onDismiss = { showAdd = false },
            onSave = { text ->
                showAdd = false
                viewModel.add(text) { result -> if (result is SaveResult.MovedToTop) showMessage(movedMsg) }
            },
        )
    }

    val note = openNoteId?.let { id -> (state.queue + state.done).firstOrNull { it.id == id } }
    if (note != null) {
        NoteSheet(
            item = note,
            onDismiss = { openNoteId = null },
            onToggleRead = { actions.toggleRead(note) },
            onCopy = { actions.copy(note) },
            onShare = { actions.share(note) },
        )
    } else if (openNoteId != null && state.loaded) {
        openNoteId = null
    }
}


/** Durumsuz liste ekranı; görüntü testleri bunu doğrudan çizer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListScaffold(
    state: ListState,
    actions: ItemActions,
    snackbar: SnackbarHostState,
    listState: LazyListState = rememberLazyListState(),
    onAdd: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = LocalLaterlyColors.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colors.groupedBackground,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onAdd) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.action_settings))
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = colors.groupedBackground,
                    scrolledContainerColor = colors.groupedBackground,
                    actionIconContentColor = colors.accent,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        when {
            !state.loaded -> Box(Modifier.fillMaxSize().padding(padding))
            state.queue.isEmpty() && state.done.isEmpty() ->
                EmptyState(onAdd = onAdd, modifier = Modifier.padding(padding))
            else -> {
                val queueTitle = stringResource(R.string.section_queue)
                val doneTitle = stringResource(R.string.section_done)
                LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 32.dp,
                ),
            ) {
                section("queue", queueTitle, state.queue, actions)
                section("done", doneTitle, state.done, actions)
            }
            }
        }
    }

}

internal class ItemActions(
    val open: (Item) -> Unit,
    val toggleRead: (Item) -> Unit,
    val delete: (Item) -> Unit,
    val share: (Item) -> Unit,
    val copy: (Item) -> Unit,
)

private fun LazyListScope.section(key: String, title: String, items: List<Item>, actions: ItemActions) {
    if (items.isEmpty()) return
    item(key = "header-$key", contentType = "header") {
        SectionHeader(title, trailing = items.size.toString(), modifier = Modifier.animateItem())
    }
    itemsIndexed(items, key = { _, item -> item.id }, contentType = { _, _ -> "item" }) { index, item ->
        ItemRow(
            item = item,
            shape = rowShape(index, items.size),
            showSeparator = index < items.size - 1,
            onOpen = { actions.open(item) },
            onToggleRead = { actions.toggleRead(item) },
            onDelete = { actions.delete(item) },
            onShare = { actions.share(item) },
            onCopy = { actions.copy(item) },
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalLaterlyColors.current
    Column(
        modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.BookmarkBorder, null, tint = colors.accent, modifier = Modifier.size(42.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(R.string.empty_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryLabel,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAdd, shape = RoundedCornerShape(12.dp)) {
            Text(stringResource(R.string.empty_add))
        }
        Spacer(Modifier.height(64.dp))
    }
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
        putExtra(
            Intent.EXTRA_EXCLUDE_COMPONENTS,
            arrayOf(android.content.ComponentName(this@shareItem, com.keroparator.laterly.share.ShareActivity::class.java)),
        )
    }
    startActivity(chooser)
}

private fun Context.copyToClipboard(text: String) {
    val cm = getSystemService(ClipboardManager::class.java) ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Laterly", text))
}
