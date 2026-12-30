package com.example.data.repository

import android.content.Context
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.LibraryDao
import com.example.data.model.MusicSourceType
import com.example.data.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    FAILED,
}

data class DownloadProgress(
    val trackId: String,
    val progress: Float = 0f,
    val bytesRead: Long = 0L,
    val totalBytes: Long = -1L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val error: String? = null,
)

class DownloadRepository(
    private val context: Context,
    private val dao: LibraryDao,
    private val httpClient: OkHttpClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val downloadsDir: File by lazy {
        File(context.filesDir, "downloads").apply { mkdirs() }
    }
    private val runningJobs = ConcurrentHashMap<String, Job>()

    private val _activeDownloads = MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, DownloadProgress>> = _activeDownloads.asStateFlow()

    val downloadedEntities: Flow<List<DownloadedTrackEntity>> = dao.observeDownloads()

    val downloadedTracks: Flow<List<Track>> = downloadedEntities.map { entities ->
        entities
            .filter { File(it.localFilePath).exists() }
            .map { it.toDomain() }
    }

    val downloadedIds: Flow<Set<String>> = downloadedEntities.map { entities ->
        entities
            .filter { File(it.localFilePath).exists() }
            .map { it.id }
            .toSet()
    }

    val downloadedPaths: Flow<Map<String, String>> = downloadedEntities.map { entities ->
        entities
            .filter { File(it.localFilePath).exists() }
            .associate { it.id to it.localFilePath }
    }

    val totalBytes: Flow<Long> = downloadedEntities.map { entities ->
        entities
            .filter { File(it.localFilePath).exists() }
            .sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
    }

    fun downloadTrack(track: Track, onResult: (Result<Unit>) -> Unit = {}) {
        if (track.isYouTube) {
            onResult(Result.failure(IllegalArgumentException("YouTube music videos cannot be downloaded offline.")))
            return
        }
        if (track.isLiveStream) {
            onResult(Result.failure(IllegalArgumentException("Live radio streams cannot be downloaded offline.")))
            return
        }
        if (track.sourceType == MusicSourceType.LOCAL) {
            onResult(Result.failure(IllegalArgumentException("This track is already stored on your device.")))
            return
        }
        if (track.isPreview) {
            onResult(Result.failure(IllegalArgumentException("30-second store previews cannot be downloaded offline.")))
            return
        }
        val url = track.streamUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            onResult(Result.failure(IllegalArgumentException("Track does not have a downloadable audio URL.")))
            return
        }
        if (runningJobs.containsKey(track.id)) {
            return
        }

        _activeDownloads.update {
            it + (track.id to DownloadProgress(trackId = track.id, status = DownloadStatus.QUEUED))
        }

        val job = scope.launch {
            val safeId = track.id.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
            val tempFile = File(downloadsDir, "$safeId.part")
            try {
                val existing = dao.getDownloadById(track.id)
                if (existing != null && File(existing.localFilePath).exists()) {
                    _activeDownloads.update { it - track.id }
                    onResult(Result.success(Unit))
                    return@launch
                }

                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "audio/flac, audio/alac, audio/wav, audio/mp4, audio/mpeg, audio/*;q=0.9, */*;q=0.5")
                    .build()

                val call = httpClient.newCall(request)
                val response = call.execute()
                response.use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Download failed (HTTP ${resp.code})")
                    }
                    val body = resp.body ?: throw IllegalStateException("Empty audio response")
                    val contentType = resp.header("Content-Type")?.substringBefore(';')?.trim()?.lowercase()
                    val (ext, codecLabel) = detectExtensionAndCodec(contentType, resp.request.url.toString(), url)
                    val totalBytes = body.contentLength()
                    val finalFile = File(downloadsDir, "$safeId.$ext")

                    downloadsDir.mkdirs()
                    if (tempFile.exists()) tempFile.delete()

                    var bytesRead = 0L
                    var lastEmittedPct = -1
                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                bytesRead += read
                                val pct = if (totalBytes > 0L) {
                                    ((bytesRead * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else {
                                    -1
                                }
                                if (pct != lastEmittedPct) {
                                    lastEmittedPct = pct
                                    _activeDownloads.update {
                                        it + (track.id to DownloadProgress(
                                            trackId = track.id,
                                            progress = if (totalBytes > 0L) (bytesRead.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f,
                                            bytesRead = bytesRead,
                                            totalBytes = totalBytes,
                                            status = DownloadStatus.DOWNLOADING,
                                        ))
                                    }
                                }
                            }
                            output.flush()
                        }
                    }

                    if (bytesRead < 1024L) {
                        throw IllegalStateException("Downloaded file is empty or incomplete.")
                    }

                    if (finalFile.exists()) finalFile.delete()
                    val moved = tempFile.renameTo(finalFile)
                    if (!moved) {
                        tempFile.copyTo(finalFile, overwrite = true)
                        tempFile.delete()
                    }

                    dao.upsertDownload(
                        DownloadedTrackEntity(
                            id = track.id,
                            title = track.title,
                            artist = track.artist,
                            artistHandle = track.artistHandle,
                            artworkUrl = track.artworkUrl,
                            artworkSmallUrl = track.artworkSmallUrl,
                            genre = track.genre,
                            durationSeconds = track.durationSeconds,
                            releaseDate = track.releaseDate,
                            sourceId = track.sourceId,
                            sourceName = track.sourceName,
                            sourceType = track.sourceType.name,
                            lyricsUrlOverride = track.lyricsUrlOverride,
                            localFilePath = finalFile.absolutePath,
                            fileSizeBytes = finalFile.length(),
                            mimeType = contentType,
                            codecLabel = codecLabel,
                        )
                    )
                    _activeDownloads.update { it - track.id }
                    onResult(Result.success(Unit))
                }
            } catch (e: CancellationException) {
                runCatching { if (tempFile.exists()) tempFile.delete() }
                _activeDownloads.update { it - track.id }
                throw e
            } catch (e: Exception) {
                runCatching { if (tempFile.exists()) tempFile.delete() }
                val message = e.localizedMessage ?: "Download failed"
                _activeDownloads.update {
                    it + (track.id to DownloadProgress(
                        trackId = track.id,
                        status = DownloadStatus.FAILED,
                        error = message,
                    ))
                }
                onResult(Result.failure(e))
            } finally {
                runningJobs.remove(track.id)
            }
        }
        runningJobs[track.id] = job
    }

    fun cancelDownload(trackId: String) {
        runningJobs.remove(trackId)?.cancel()
        _activeDownloads.update { it - trackId }
    }

    suspend fun deleteDownload(trackId: String) = withContext(Dispatchers.IO) {
        cancelDownload(trackId)
        val existing = dao.getDownloadById(trackId)
        if (existing != null) {
            runCatching { File(existing.localFilePath).delete() }
        }
        dao.deleteDownload(trackId)
    }

    suspend fun clearAllDownloads() = withContext(Dispatchers.IO) {
        runningJobs.values.forEach { it.cancel() }
        runningJobs.clear()
        _activeDownloads.value = emptyMap()
        dao.clearDownloads()
        runCatching {
            downloadsDir.listFiles()?.forEach { it.delete() }
        }
    }

    fun clearFailedState(trackId: String) {
        _activeDownloads.update { current ->
            val entry = current[trackId]
            if (entry?.status == DownloadStatus.FAILED) current - trackId else current
        }
    }

    private fun detectExtensionAndCodec(
        contentType: String?,
        finalUrl: String,
        originalUrl: String,
    ): Pair<String, String?> {
        val urlLower = "$finalUrl $originalUrl".lowercase()
        return when {
            contentType == "audio/flac" || urlLower.contains(".flac") -> "flac" to "FLAC"
            contentType == "audio/alac" || urlLower.contains(".alac") -> "m4a" to "ALAC"
            contentType in setOf("audio/wav", "audio/x-wav", "audio/raw") || urlLower.contains(".wav") -> "wav" to "PCM / WAV"
            contentType in setOf("audio/mp4", "audio/m4a", "audio/aac", "audio/x-m4a") || urlLower.contains(".m4a") -> "m4a" to "AAC"
            contentType == "audio/opus" || urlLower.contains(".opus") -> "opus" to "Opus"
            contentType in setOf("audio/ogg", "audio/vorbis") || urlLower.contains(".ogg") -> "ogg" to "Vorbis"
            contentType in setOf("audio/mpeg", "audio/mp3", "audio/mpeg-l3") || urlLower.contains(".mp3") -> "mp3" to "MP3"
            else -> "mp3" to null
        }
    }
}

fun formatStorageSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
    } else if (mb >= 10.0) {
        String.format(java.util.Locale.US, "%.0f MB", mb)
    } else {
        String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}
