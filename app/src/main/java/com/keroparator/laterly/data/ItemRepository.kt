package com.keroparator.laterly.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

sealed interface SaveResult {
    data class Saved(val id: Long) : SaveResult
    data class MovedToTop(val id: Long) : SaveResult
    data object Empty : SaveResult
}

class ItemRepository(
    private val context: Context,
    private val dao: ItemDao,
) {
    val items: Flow<List<Item>> = dao.observeAll()

    /**
     * Kaydetme asla ağa bağlı değildir: önce ham hali yazılır,
     * başlık/görsel arka planda [PreviewWorker] ile tamamlanır.
     */
    suspend fun save(text: String?, subject: String?): SaveResult {
        val content = SharedContent.parse(text, subject) ?: return SaveResult.Empty
        val now = System.currentTimeMillis()
        val url = content.url
        if (url == null) {
            val id = dao.insert(
                Item(
                    url = null,
                    text = content.text,
                    title = content.title,
                    siteName = null,
                    imageUrl = null,
                    type = ItemType.NOTE,
                    createdAt = now,
                    readAt = null,
                    previewState = PreviewState.DONE,
                )
            )
            return SaveResult.Saved(id)
        }
        dao.findByUrl(url)?.let { return moveToTop(it, now) }
        val id = dao.insert(
            Item(
                url = url,
                text = content.text,
                title = content.title,
                siteName = ContentTypes.hostOf(url),
                imageUrl = null,
                type = ContentTypes.detect(url),
                createdAt = now,
                readAt = null,
                previewState = PreviewState.PENDING,
            )
        )
        if (id == -1L) {
            // Aynı bağlantı bu arada başka bir paylaşımla kaydedildi.
            return dao.findByUrl(url)?.let { moveToTop(it, now) } ?: SaveResult.Empty
        }
        enqueuePreview(id)
        return SaveResult.Saved(id)
    }

    private suspend fun moveToTop(existing: Item, now: Long): SaveResult {
        dao.bumpToTop(existing.id, now)
        if (existing.previewState != PreviewState.DONE) enqueuePreview(existing.id)
        return SaveResult.MovedToTop(existing.id)
    }

    suspend fun setRead(id: Long, read: Boolean) =
        dao.setReadAt(id, if (read) System.currentTimeMillis() else null)

    suspend fun delete(item: Item) = dao.delete(item.id)

    suspend fun restore(item: Item) {
        dao.restore(item)
        if (item.previewState == PreviewState.PENDING) enqueuePreview(item.id)
    }

    private fun enqueuePreview(id: Long) {
        val request = OneTimeWorkRequestBuilder<PreviewWorker>()
            .setInputData(workDataOf(PreviewWorker.KEY_ID to id))
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("preview-$id", ExistingWorkPolicy.REPLACE, request)
    }
}
