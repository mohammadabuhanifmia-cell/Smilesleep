package com.example

import android.app.Application
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import okhttp3.OkHttpClient
import com.example.alarm.AdminNotificationSyncWorker
import com.example.alarm.AiTaskScheduler
import com.example.alarm.AlarmScheduler
import com.example.data.AppDatabase
import com.example.data.AudioDownloadManager
import com.example.data.MediaStoreScanner
import com.example.data.PreferencesStore
import com.example.data.SmilesleepRepository
import com.example.data.YouTubeMetadataService
import com.example.data.firebase.FirestoreAdminExtrasRepository
import com.example.data.firebase.FirestoreArenaRepository
import com.example.data.firebase.FirestoreExploreRepository
import com.example.ui.components.ApngAndAwebpCoilDecoder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class SmilesleepApplication : Application(), ImageLoaderFactory {
    lateinit var repository: SmilesleepRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun newImageLoader(): ImageLoader {
        val imageHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) SmilesleepApp/1.0")
                    .build()
                chain.proceed(req)
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(imageHttpClient)
            .components {
                // Support SVG icons/badges globally
                add(SvgDecoder.Factory())
                // Prioritize APNG (disguised .png with acTL), Animated WebP, and GIF native decoders
                add(ApngAndAwebpCoilDecoder.Factory())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("smilesleep_image_cache"))
                    .maxSizeBytes(120L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(false)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        val prefs = PreferencesStore(this)
        val scanner = MediaStoreScanner(this)
        val ytService = YouTubeMetadataService()
        val downloader = AudioDownloadManager(this)
        val cloudExplore = FirestoreExploreRepository(this)
        val cloudArena = FirestoreArenaRepository(this)
        val cloudAdminExtras = FirestoreAdminExtrasRepository(this)
        repository = SmilesleepRepository(
            db, prefs, scanner, ytService, downloader, cloudExplore, cloudArena, cloudAdminExtras,
        )
        com.example.util.SleepActivityMonitor.register(this)
        AdminNotificationSyncWorker.schedulePeriodic(this)

        // Ensure all enabled wake-up alarms and active AI scheduled tasks stay registered with AlarmManager
        appScope.launch {
            runCatching {
                repository.getEnabledAlarms().forEach { alarm ->
                    AlarmScheduler.scheduleAlarm(this@SmilesleepApplication, alarm)
                }
                repository.getActiveAiTasks().forEach { task ->
                    AiTaskScheduler.scheduleTask(this@SmilesleepApplication, task)
                }
            }
        }
    }
}
