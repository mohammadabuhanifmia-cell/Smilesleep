package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.AudioDownloadManager
import com.example.data.MediaStoreScanner
import com.example.data.PreferencesStore
import com.example.data.SmilesleepRepository
import com.example.data.YouTubeMetadataService
import com.example.data.firebase.FirestoreExploreRepository

class SmilesleepApplication : Application() {
    lateinit var repository: SmilesleepRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        val prefs = PreferencesStore(this)
        val scanner = MediaStoreScanner(this)
        val ytService = YouTubeMetadataService()
        val downloader = AudioDownloadManager(this)
        val cloudExplore = FirestoreExploreRepository(this)
        repository = SmilesleepRepository(db, prefs, scanner, ytService, downloader, cloudExplore)
    }
}
