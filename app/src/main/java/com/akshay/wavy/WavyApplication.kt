package com.akshay.wavy

import android.app.Application
import androidx.room.Room
import com.akshay.wavy.data.LocalMusicDatabase
import com.akshay.wavy.data.LocalMusicRepository
import com.akshay.wavy.data.MediaStoreMusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class WavyApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val database: LocalMusicDatabase by lazy {
        Room.databaseBuilder(this, LocalMusicDatabase::class.java, "wavy_library.db").build()
    }
    val musicLibraryRepository: MediaStoreMusicRepository by lazy { MediaStoreMusicRepository(this) }
    val localMusicRepository: LocalMusicRepository by lazy { LocalMusicRepository(database.musicDao()) }
}
