package com.example.data.api

import com.example.data.model.MusicSourceItem
import com.example.data.model.MusicSourceType
import com.example.data.model.SourceTestResult
import com.example.data.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

class CustomSourceService {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", LrcLibApi.USER_AGENT)
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    suspend fun testSource(type: MusicSourceType, rawUrl: String): SourceTestResult =
        withContext(Dispatchers.IO) {
            val url = rawUrl.trim()
            if (!isValidHttpUrl(url)) {
                return@withContext SourceTestResult.Failure(
                    "Enter a valid http:// or https:// URL."
                )
            }

            try {
                when (type) {
                    MusicSourceType.JSON_PLAYLIST -> {
                        val request = Request.Builder()
                            .url(url)
                            .header("Accept", "application/json, text/plain, */*")
                            .get()
                            .build()
                        client.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) {
                                return@withContext SourceTestResult.Failure(
                                    friendlyHttpError(response.code, response.message)
                                )
                            }
                            val body = response.body?.string().orEmpty()
                            val parsed = parseJsonPlaylist(
                                rawJson = body,
                                sourceId = "test",
                                sourceName = "Test",
                            )
                            if (parsed.isEmpty()) {
                                SourceTestResult.Failure(
                                    "JSON loaded, but no valid items with 'title' and 'audioUrl' were found."
                                )
                            } else {
                                SourceTestResult.Success(
                                    summary = "Connected · ${parsed.size} ${if (parsed.size == 1) "track" else "tracks"} found",
                                    trackCount = parsed.size,
                                )
                            }
                        }
                    }

                    MusicSourceType.DIRECT_AUDIO, MusicSourceType.RADIO_STREAM -> {
                        // Use a GET request with Range header so streaming servers & radio endpoints respond fast without downloading everything
                        val request = Request.Builder()
                            .url(url)
                            .header("Range", "bytes=0-1023")
                            .get()
                            .build()
                        client.newCall(request).execute().use { response ->
                            if (!response.isSuccessful && response.code != 206) {
                                return@withContext SourceTestResult.Failure(
                                    friendlyHttpError(response.code, response.message)
                                )
                            }
                            val contentType = response.header("Content-Type")?.lowercase().orEmpty()
                            val icyName = response.header("icy-name")?.takeIf { it.isNotBlank() }
                            val isAudioLike = contentType.contains("audio") ||
                                contentType.contains("mpegurl") ||
                                contentType.contains("octet-stream") ||
                                contentType.contains("ogg") ||
                                contentType.contains("mp4") ||
                                icyName != null ||
                                looksLikeAudioPath(url)

                            if (!isAudioLike && contentType.contains("text/html")) {
                                SourceTestResult.Failure(
                                    "This link returned a web page (HTML) instead of an audio stream."
                                )
                            } else {
                                val label = when {
                                    icyName != null -> "Live stream · $icyName"
                                    contentType.isNotBlank() -> "Connected · ${contentType.substringBefore(';')}"
                                    else -> "Connected · HTTP ${response.code}"
                                }
                                SourceTestResult.Success(summary = label)
                            }
                        }
                    }

                    else -> SourceTestResult.Failure("Built-in sources cannot be tested as URLs.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: UnknownHostException) {
                SourceTestResult.Failure("Could not reach host. Check the URL and your connection.")
            } catch (e: SocketTimeoutException) {
                SourceTestResult.Failure("Connection timed out while contacting the server.")
            } catch (e: SSLException) {
                SourceTestResult.Failure("Secure (HTTPS) handshake failed for this site.")
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Unable to connect to this URL."
                SourceTestResult.Failure(msg)
            }
        }

    suspend fun loadTracksFromSource(source: MusicSourceItem): List<Track> =
        withContext(Dispatchers.IO) {
            if (!source.isEnabled || !isValidHttpUrl(source.url)) return@withContext emptyList()
            when (source.type) {
                MusicSourceType.DIRECT_AUDIO -> listOf(
                    Track(
                        id = "custom_audio_${source.id}",
                        title = source.name,
                        artist = source.artist.ifBlank { extractHost(source.url) },
                        artistHandle = source.artist.ifBlank { source.name },
                        artworkUrl = source.artworkUrl.takeIf { it.isNotBlank() },
                        artworkSmallUrl = source.artworkUrl.takeIf { it.isNotBlank() },
                        genre = "Custom Audio",
                        durationSeconds = 0,
                        releaseDate = null,
                        sourceId = source.id,
                        sourceName = source.name,
                        sourceType = MusicSourceType.DIRECT_AUDIO,
                        streamUrlOverride = source.url,
                        lyricsUrlOverride = source.lyricsUrl.takeIf { it.isNotBlank() },
                        isLiveStream = false,
                    )
                )

                MusicSourceType.RADIO_STREAM -> listOf(
                    Track(
                        id = "custom_radio_${source.id}",
                        title = source.name,
                        artist = source.artist.ifBlank { "Live Radio · ${extractHost(source.url)}" },
                        artistHandle = source.name,
                        artworkUrl = source.artworkUrl.takeIf { it.isNotBlank() },
                        artworkSmallUrl = source.artworkUrl.takeIf { it.isNotBlank() },
                        genre = "Live Radio",
                        durationSeconds = 0,
                        releaseDate = null,
                        sourceId = source.id,
                        sourceName = source.name,
                        sourceType = MusicSourceType.RADIO_STREAM,
                        streamUrlOverride = source.url,
                        lyricsUrlOverride = source.lyricsUrl.takeIf { it.isNotBlank() },
                        isLiveStream = true,
                    )
                )

                MusicSourceType.JSON_PLAYLIST -> {
                    val request = Request.Builder()
                        .url(source.url)
                        .header("Accept", "application/json, text/plain, */*")
                        .get()
                        .build()
                    runCatching {
                        client.newCall(request).execute().use { resp ->
                            if (!resp.isSuccessful) return@use emptyList()
                            val body = resp.body?.string().orEmpty()
                            parseJsonPlaylist(
                                rawJson = body,
                                sourceId = source.id,
                                sourceName = source.name,
                                fallbackArtwork = source.artworkUrl.takeIf { it.isNotBlank() },
                            )
                        }
                    }.getOrDefault(emptyList())
                }

                else -> emptyList()
            }
        }

    suspend fun fetchRawText(url: String): String? = withContext(Dispatchers.IO) {
        if (!isValidHttpUrl(url)) return@withContext null
        runCatching {
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private fun parseJsonPlaylist(
        rawJson: String,
        sourceId: String,
        sourceName: String,
        fallbackArtwork: String? = null,
    ): List<Track> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        val array: JSONArray = when {
            trimmed.startsWith("[") -> runCatching { JSONArray(trimmed) }.getOrNull()
            trimmed.startsWith("{") -> runCatching {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("tracks")
                    ?: obj.optJSONArray("items")
                    ?: obj.optJSONArray("playlist")
                    ?: obj.optJSONArray("data")
            }.getOrNull()
            else -> null
        } ?: return emptyList()

        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val title = item.optString("title").trim()
                val audioUrl = item.optString("audioUrl").trim()
                if (title.isEmpty() || !isValidHttpUrl(audioUrl)) continue
                val artist = item.optString("artist").trim().ifBlank { "Unknown Artist" }
                val artworkUrl = item.optString("artworkUrl").trim()
                    .takeIf { isValidHttpUrl(it) } ?: fallbackArtwork
                val lyricsUrl = item.optString("lyricsUrl").trim()
                    .takeIf { isValidHttpUrl(it) }
                val genre = item.optString("genre").trim().takeIf { it.isNotBlank() }
                val duration = item.optInt("duration", 0).coerceAtLeast(0)
                val stableHash = (sourceId + audioUrl + title).hashCode().toUInt().toString(16)
                add(
                    Track(
                        id = "json_${sourceId}_${i}_$stableHash",
                        title = title,
                        artist = artist,
                        artistHandle = artist,
                        artworkUrl = artworkUrl,
                        artworkSmallUrl = artworkUrl,
                        genre = genre,
                        durationSeconds = duration,
                        releaseDate = item.optString("releaseDate").trim().takeIf { it.isNotBlank() },
                        sourceId = sourceId,
                        sourceName = sourceName,
                        sourceType = MusicSourceType.JSON_PLAYLIST,
                        streamUrlOverride = audioUrl,
                        lyricsUrlOverride = lyricsUrl,
                        isLiveStream = false,
                    )
                )
            }
        }
    }

    private fun friendlyHttpError(code: Int, message: String): String = when (code) {
        401, 403 -> "Access blocked ($code). The site may restrict hotlinking or cross-origin (CORS) requests."
        404 -> "Not found (404). Double-check the URL."
        429 -> "Rate limited (429). Try again in a moment."
        in 500..599 -> "Server error ($code). The remote host is having issues."
        else -> "Request failed ($code ${message.ifBlank { "error" }})."
    }

    private fun isValidHttpUrl(raw: String): Boolean {
        return runCatching {
            val uri = URI(raw)
            val scheme = uri.scheme?.lowercase()
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    private fun looksLikeAudioPath(url: String): Boolean {
        val clean = url.lowercase().substringBefore('?').substringBefore('#')
        return listOf(".mp3", ".m4a", ".aac", ".ogg", ".opus", ".flac", ".wav", ".m3u8", ".pls")
            .any { clean.endsWith(it) }
    }

    private fun extractHost(url: String): String {
        return runCatching { URI(url).host?.removePrefix("www.") ?: "Custom stream" }
            .getOrDefault("Custom stream")
    }
}
