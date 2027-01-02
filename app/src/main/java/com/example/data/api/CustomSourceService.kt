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
import java.net.URLEncoder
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

    suspend fun testSource(
        type: MusicSourceType,
        rawUrl: String,
        apiKey: String = "",
    ): SourceTestResult =
        withContext(Dispatchers.IO) {
            val url = rawUrl.trim()
            val cleanKey = apiKey.trim()
            val candidateUrl = if (type == MusicSourceType.CUSTOM_API) {
                buildCustomApiUrl(url, query = "music", apiKey = cleanKey)
            } else {
                url
            }
            if (!isValidHttpUrl(candidateUrl)) {
                return@withContext SourceTestResult.Failure(
                    "Enter a valid https:// URL template."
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

                    MusicSourceType.CUSTOM_API -> {
                        val request = buildCustomApiRequest(url, candidateUrl, cleanKey)
                        client.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) {
                                return@withContext SourceTestResult.Failure(
                                    friendlyHttpError(response.code, response.message)
                                )
                            }
                            val body = response.body?.string().orEmpty()
                            val parsed = parseCustomApiResponse(
                                rawJson = body,
                                sourceId = "test",
                                sourceName = "Custom API",
                                fallbackQuery = "music",
                            )
                            if (parsed.isEmpty()) {
                                SourceTestResult.Failure(
                                    "Connected, but no playable audio items were found in the JSON response."
                                )
                            } else {
                                SourceTestResult.Success(
                                    summary = "Connected · ${parsed.size} ${if (parsed.size == 1) "result" else "results"} found",
                                    trackCount = parsed.size,
                                )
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
                val rawMsg = e.localizedMessage ?: "Unable to connect to this URL."
                val safeMsg = if (cleanKey.isNotEmpty()) rawMsg.replace(cleanKey, "••••") else rawMsg
                SourceTestResult.Failure(safeMsg)
            }
        }

    suspend fun searchCustomApi(source: MusicSourceItem, query: String): List<Track> =
        withContext(Dispatchers.IO) {
            val trimmedQuery = query.trim()
            if (!source.isEnabled || trimmedQuery.isEmpty() || source.type != MusicSourceType.CUSTOM_API) {
                return@withContext emptyList()
            }
            val cleanKey = source.apiKey.trim()
            val builtUrl = buildCustomApiUrl(source.url.trim(), trimmedQuery, cleanKey)
            if (!isValidHttpUrl(builtUrl)) return@withContext emptyList()
            val request = buildCustomApiRequest(source.url.trim(), builtUrl, cleanKey)
            runCatching {
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val body = resp.body?.string().orEmpty()
                    parseCustomApiResponse(
                        rawJson = body,
                        sourceId = source.id,
                        sourceName = source.name,
                        fallbackQuery = trimmedQuery,
                        fallbackArtwork = source.artworkUrl.takeIf { it.isNotBlank() },
                    )
                }
            }.getOrDefault(emptyList())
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

    private fun buildCustomApiUrl(templateUrl: String, query: String, apiKey: String): String {
        val encodedQuery = runCatching { URLEncoder.encode(query, "UTF-8") }.getOrDefault(query)
        val encodedKey = runCatching { URLEncoder.encode(apiKey, "UTF-8") }.getOrDefault(apiKey)
        return templateUrl
            .replace("{query}", encodedQuery)
            .replace("{key}", encodedKey)
            .replace("{api_key}", encodedKey)
    }

    private fun buildCustomApiRequest(templateUrl: String, resolvedUrl: String, apiKey: String): Request {
        val builder = Request.Builder()
            .url(resolvedUrl)
            .header("Accept", "application/json, text/plain, */*")
            .get()
        val keyInUrl = templateUrl.contains("{key}") || templateUrl.contains("{api_key}")
        if (apiKey.isNotBlank() && !keyInUrl) {
            builder.header("Authorization", "Bearer $apiKey")
            builder.header("X-API-Key", apiKey)
        }
        return builder.build()
    }

    private fun parseCustomApiResponse(
        rawJson: String,
        sourceId: String,
        sourceName: String,
        fallbackQuery: String,
        fallbackArtwork: String? = null,
    ): List<Track> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()

        val objects: List<JSONObject> = when {
            trimmed.startsWith("[") -> {
                val arr = runCatching { JSONArray(trimmed) }.getOrNull() ?: return emptyList()
                (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
            }
            trimmed.startsWith("{") -> {
                val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
                val arr = obj.optJSONArray("tracks")
                    ?: obj.optJSONArray("results")
                    ?: obj.optJSONArray("items")
                    ?: obj.optJSONArray("songs")
                    ?: obj.optJSONArray("data")
                if (arr != null) {
                    (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
                } else {
                    val nested = obj.optJSONObject("data") ?: obj.optJSONObject("result")
                    if (nested != null && extractAudioUrl(nested) != null) listOf(nested) else listOf(obj)
                }
            }
            else -> emptyList()
        }

        return buildList {
            objects.forEachIndexed { index, item ->
                val audioUrl = extractAudioUrl(item) ?: return@forEachIndexed
                val rawTitle = item.optString("title")
                    .ifBlank { item.optString("name") }
                    .ifBlank { item.optString("trackName") }
                    .ifBlank { item.optString("filename").substringBeforeLast('.') }
                    .trim()
                val title = rawTitle.ifBlank { fallbackQuery }
                val artist = item.optString("artist")
                    .ifBlank { item.optString("artistName") }
                    .ifBlank { item.optString("author") }
                    .ifBlank { item.optString("channel") }
                    .trim()
                    .ifBlank { sourceName }
                val artworkUrl = listOf("artworkUrl", "artwork", "cover", "thumbnail", "image", "artwork_url")
                    .firstNotNullOfOrNull { key -> item.optString(key).trim().takeIf { isValidHttpUrl(it) } }
                    ?: fallbackArtwork
                val lyricsUrl = item.optString("lyricsUrl").trim().takeIf { isValidHttpUrl(it) }
                val duration = item.optInt("duration", item.optInt("durationSeconds", 0)).coerceAtLeast(0)
                val stableHash = (sourceId + audioUrl + title).hashCode().toUInt().toString(16)
                add(
                    Track(
                        id = "api_${sourceId}_${index}_$stableHash",
                        title = title,
                        artist = artist,
                        artistHandle = artist,
                        artworkUrl = artworkUrl,
                        artworkSmallUrl = artworkUrl,
                        genre = item.optString("genre").trim().takeIf { it.isNotBlank() },
                        durationSeconds = duration,
                        releaseDate = item.optString("releaseDate").trim().takeIf { it.isNotBlank() },
                        sourceId = sourceId,
                        sourceName = sourceName,
                        sourceType = MusicSourceType.CUSTOM_API,
                        streamUrlOverride = audioUrl,
                        lyricsUrlOverride = lyricsUrl,
                        isLiveStream = false,
                    )
                )
            }
        }
    }

    private fun extractAudioUrl(item: JSONObject): String? {
        val candidates = listOf(
            "audioUrl", "audio_url", "streamUrl", "stream_url",
            "download_url", "downloadUrl", "mediaUrl", "url",
        )
        return candidates.firstNotNullOfOrNull { key ->
            item.optString(key).trim().takeIf { isValidHttpUrl(it) }
        }
    }

    private fun friendlyHttpError(code: Int, message: String): String = when (code) {
        401, 403 -> "Access blocked ($code). Check your API key or permissions."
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
