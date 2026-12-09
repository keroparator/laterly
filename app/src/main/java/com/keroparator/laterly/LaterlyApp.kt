package com.keroparator.laterly

import android.app.Application
import android.content.Context
import com.keroparator.laterly.data.AppDatabase
import com.keroparator.laterly.data.ItemRepository
import com.keroparator.laterly.data.LinkPreviewFetcher
import com.keroparator.laterly.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.create(context)
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
    val previewFetcher = LinkPreviewFetcher(httpClient)
    val items = ItemRepository(context, database.items())
    val settings = SettingsRepository(context)
    /** Ekran kapansa da bitmesi gereken kısa işler (paylaşımdan kaydetme). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}

class LaterlyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.settings.applyNightMode(container.settings.themeModeBlocking())
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as LaterlyApp).container
