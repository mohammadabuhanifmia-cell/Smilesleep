package com.example

import android.app.Application
import com.example.alarm.AiTaskScheduler
import com.example.alarm.AlarmScheduler
import com.example.data.AppDatabase
import com.example.data.AudioDownloadManager
import com.example.data.MediaStoreScanner
import com.example.data.PreferencesStore
import com.example.data.SmilesleepRepository
import com.example.data.YouTubeMetadataService
import com.example.data.firebase.FirestoreArenaRepository
import com.example.data.firebase.FirestoreExploreRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmilesleepApplication : Application() {
    lateinit var repository: SmilesleepRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        val prefs = PreferencesStore(this)
        val scanner = MediaStoreScanner(this)
        val ytService = YouTubeMetadataService()
        val downloader = AudioDownloadManager(this)
        val cloudExplore = FirestoreExploreRepository(this)
        val cloudArena = FirestoreArenaRepository(this)
        repository = SmilesleepRepository(db, prefs, scanner, ytService, downloader, cloudExplore, cloudArena)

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
