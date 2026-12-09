package com.keroparator.laterly.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.keroparator.laterly.LaterlyApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class PreviewWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getLong(KEY_ID, -1)
        val container = (applicationContext as LaterlyApp).container
        val dao = container.database.items()
        val item = dao.get(id) ?: return Result.success()
        val url = item.url ?: return Result.success()

        val preview = try {
            withContext(Dispatchers.IO) { container.previewFetcher.fetch(url) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            if (runAttemptCount < MAX_ATTEMPTS) return Result.retry()
            markFailed(id)
            return Result.success()
        } catch (e: Exception) {
            markFailed(id)
            return Result.success()
        }

        // Bu arada silinmiş olabilir; yalnız önizleme alanlarını yaz.
        val current = dao.get(id) ?: return Result.success()
        dao.applyPreview(
            id = id,
            title = preview.title ?: current.title,
            siteName = preview.siteName ?: ContentTypes.hostOf(preview.finalUrl) ?: current.siteName,
            imageUrl = preview.imageUrl ?: current.imageUrl,
            type = ContentTypes.detect(preview.finalUrl, preview.ogType),
        )
        return Result.success()
    }

    private suspend fun markFailed(id: Long) {
        (applicationContext as LaterlyApp).container.database.items().markPreviewFailed(id)
    }

    companion object {
        const val KEY_ID = "id"
        private const val MAX_ATTEMPTS = 4
    }
}
