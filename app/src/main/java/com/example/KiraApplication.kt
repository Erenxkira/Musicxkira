package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.api.CustomSourceService
import com.example.data.api.NetworkModule
import com.example.data.local.KiraDatabase
import com.example.data.local.SettingsStore
import com.example.data.repository.DownloadRepository
import com.example.data.repository.IndiaRadioRepository
import com.example.data.repository.LibraryRepository
import com.example.data.repository.LyricsRepository
import com.example.data.repository.MusicRepository
import com.example.data.repository.SourcesRepository
import com.example.data.repository.UserSyncRepository
import com.example.data.repository.YouTubeRepository
import com.example.playback.PlaybackManager

class AppContainer(application: Application) {
    private val database: KiraDatabase = KiraDatabase.getInstance(application)
    val customSourceService: CustomSourceService = CustomSourceService()
    val musicRepository: MusicRepository = MusicRepository(NetworkModule.audiusApi)
    val indiaRadioRepository: IndiaRadioRepository = IndiaRadioRepository(NetworkModule.radioBrowserApi)
    val youTubeRepository: YouTubeRepository = YouTubeRepository(NetworkModule.youTubeApi)
    val lyricsRepository: LyricsRepository = LyricsRepository(NetworkModule.lrcLibApi, customSourceService)
    val libraryRepository: LibraryRepository = LibraryRepository(database.libraryDao())
    val sourcesRepository: SourcesRepository = SourcesRepository(application, database.libraryDao(), customSourceService)
    val downloadRepository: DownloadRepository = DownloadRepository(application, database.libraryDao(), NetworkModule.downloadClient)
    val userSyncRepository: UserSyncRepository = UserSyncRepository(application)
    val settingsStore: SettingsStore = SettingsStore(application)
    val playbackManager: PlaybackManager = PlaybackManager(application)
}

class KiraApplication : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("kira_image_cache"))
                    .maxSizePercent(0.04)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
