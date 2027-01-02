package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.api.AudiusApi
import com.example.data.api.CustomSourceService
import com.example.data.api.LrcLibApi
import com.example.data.api.LrcParser
import com.example.data.api.YouTubeApi
import com.example.data.api.YouTubeApiParser
import com.example.data.api.YouTubeVideoItemDto
import com.example.data.local.CustomSourceEntity
import com.example.data.local.FavoriteTrackEntity
import com.example.data.local.LibraryDao
import com.example.data.local.LocalTrackEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.SavedTrackEntity
import com.example.data.model.AppSettings
import com.example.data.model.ArtistItem
import com.example.data.model.LyricsState
import com.example.data.model.MusicSourceItem
import com.example.data.model.MusicSourceType
import com.example.data.model.PlaylistSummary
import com.example.data.model.SourceTestResult
import com.example.data.model.Track
import com.example.data.model.TrendingTimeframe
import com.example.data.model.YOUTUBE_VIDEO_ID_REGEX
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Prevents a single artist or spam uploader from monopolizing any feed or Quick Picks list.
 */
fun diversifyByArtist(tracks: List<Track>, maxPerArtist: Int = 2): List<Track> {
    if (tracks.isEmpty()) return tracks
    val counts = HashMap<String, Int>()
    val result = ArrayList<Track>(tracks.size)
    val overflow = ArrayList<Track>()
    for (track in tracks) {
        val artistKey = track.artist.lowercase().split(",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()
        val used = counts[artistKey] ?: 0
        if (artistKey.isEmpty() || used < maxPerArtist) {
            counts[artistKey] = used + 1
            result.add(track)
        } else {
            overflow.add(track)
        }
    }
    return if (result.size >= 12) result else (result + overflow).distinctBy { it.id }
}

class MusicRepository(private val audiusApi: AudiusApi) {
    private data class CacheEntry<T>(val data: T, val timestampMs: Long)

    private val trendingCache = ConcurrentHashMap<String, CacheEntry<List<Track>>>()
    private val searchCache = ConcurrentHashMap<String, CacheEntry<List<Track>>>()
    private val artistsCache = ConcurrentHashMap<String, CacheEntry<List<ArtistItem>>>()

    private fun trendingKey(genre: String?, timeframe: TrendingTimeframe): String {
        val g = genre?.takeIf { it.isNotBlank() && it != "All" } ?: "All"
        return "$g|${timeframe.apiValue}"
    }

    fun peekCachedTrending(genre: String?, timeframe: TrendingTimeframe): List<Track>? {
        val entry = trendingCache[trendingKey(genre, timeframe)] ?: return null
        return if (System.currentTimeMillis() - entry.timestampMs < TRENDING_TTL_MS && entry.data.isNotEmpty()) {
            entry.data
        } else null
    }

    /**
     * Fast initial fetch (~100ms for standard trending via Cloudflare-cached endpoint).
     * Never blocks on slow secondary pages or Indian mix searches.
     */
    suspend fun getTrendingFast(
        genre: String?,
        timeframe: TrendingTimeframe,
    ): Result<List<Track>> = withContext(Dispatchers.IO) {
        val key = trendingKey(genre, timeframe)
        peekCachedTrending(genre, timeframe)?.let { cached ->
            return@withContext Result.success(cached)
        }
        runCatching {
            val cleanGenre = genre?.takeIf { it.isNotBlank() && it != "All" }
            if (cleanGenre != null && cleanGenre in com.example.data.model.INDIAN_GENRE_FILTERS) {
                val queries = indianQueriesForGenre(cleanGenre).take(2)
                val batches = coroutineScope {
                    queries.map { q ->
                        async {
                            withTimeoutOrNull(SEARCH_TIMEOUT_MS) {
                                runCatching {
                                    audiusApi.searchTracks(query = q, limit = 30, offset = 0)
                                        .data.orEmpty()
                                        .mapNotNull { it.toDomain() }
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                    }.awaitAll()
                }
                val merged = rankAndDiversifyAudius(batches.flatten(), maxPerArtist = 2)
                if (merged.isNotEmpty()) {
                    trendingCache[key] = CacheEntry(merged, System.currentTimeMillis())
                }
                return@runCatching merged
            }

            // Primary fast page (cached by Audius edge CDN)
            val rawFast = audiusApi.getTrendingTracks(
                genre = cleanGenre,
                time = timeframe.apiValue,
                limit = 40,
                offset = 0,
            ).data.orEmpty().mapNotNull { it.toDomain() }
            val fastTracks = rankAndDiversifyAudius(rawFast, maxPerArtist = 2)

            if (fastTracks.isNotEmpty()) {
                trendingCache[key] = CacheEntry(fastTracks, System.currentTimeMillis())
            }
            fastTracks
        }.onFailure { if (it is CancellationException) throw it }
    }

    /**
     * Background enrichment: loads page 2 (offset=40) and Indian Bollywood/Punjabi highlights
     * with strict timeouts so slow discovery nodes never delay initial UI paint.
     */
    suspend fun getTrendingExtra(
        genre: String?,
        timeframe: TrendingTimeframe,
    ): List<Track> = withContext(Dispatchers.IO) {
        val cleanGenre = genre?.takeIf { it.isNotBlank() && it != "All" }
        val key = trendingKey(genre, timeframe)
        val extra = if (cleanGenre != null && cleanGenre in com.example.data.model.INDIAN_GENRE_FILTERS) {
            val thirdQuery = indianQueriesForGenre(cleanGenre).getOrNull(2) ?: return@withContext emptyList()
            withTimeoutOrNull(SEARCH_TIMEOUT_MS) {
                runCatching {
                    audiusApi.searchTracks(query = thirdQuery, limit = 30, offset = 0)
                        .data.orEmpty()
                        .mapNotNull { it.toDomain() }
                }.getOrDefault(emptyList())
            }.orEmpty()
        } else {
            coroutineScope {
                val p2 = async {
                    withTimeoutOrNull(EXTRA_TIMEOUT_MS) {
                        runCatching {
                            audiusApi.getTrendingTracks(
                                genre = cleanGenre,
                                time = timeframe.apiValue,
                                limit = 50,
                                offset = 40,
                            ).data.orEmpty().mapNotNull { it.toDomain() }
                        }.getOrDefault(emptyList())
                    }.orEmpty()
                }
                val bolly = if (cleanGenre == null) {
                    async {
                        withTimeoutOrNull(SEARCH_TIMEOUT_MS) {
                            runCatching {
                                audiusApi.searchTracks(query = "Bollywood Hindi", limit = 25)
                                    .data.orEmpty().mapNotNull { it.toDomain() }
                            }.getOrDefault(emptyList())
                        }.orEmpty()
                    }
                } else null
                val punjabi = if (cleanGenre == null) {
                    async {
                        withTimeoutOrNull(SEARCH_TIMEOUT_MS) {
                            runCatching {
                                audiusApi.searchTracks(query = "Punjabi", limit = 25)
                                    .data.orEmpty().mapNotNull { it.toDomain() }
                            }.getOrDefault(emptyList())
                        }.orEmpty()
                    }
                } else null

                buildList {
                    if (bolly != null) addAll(bolly.await())
                    if (punjabi != null) addAll(punjabi.await())
                    addAll(p2.await())
                }
            }
        }
        val cleanExtra = rankAndDiversifyAudius(extra, maxPerArtist = 2)
        if (cleanExtra.isNotEmpty()) {
            val existing = trendingCache[key]?.data.orEmpty()
            val merged = rankAndDiversifyAudius(existing + cleanExtra, maxPerArtist = 2)
            trendingCache[key] = CacheEntry(merged, System.currentTimeMillis())
        }
        cleanExtra
    }

    suspend fun getTrendingTracks(
        genre: String?,
        timeframe: TrendingTimeframe,
    ): Result<List<Track>> = getTrendingFast(genre, timeframe).mapCatching { base ->
        val extra = getTrendingExtra(genre, timeframe)
        rankAndDiversifyAudius(base + extra, maxPerArtist = 2)
    }

    suspend fun searchTracks(query: String, limit: Int = 40, offset: Int = 0): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext Result.success(emptyList())
            val key = "${trimmed.lowercase()}|$limit|$offset"
            searchCache[key]?.let { entry ->
                if (System.currentTimeMillis() - entry.timestampMs < SEARCH_TTL_MS && entry.data.isNotEmpty()) {
                    return@withContext Result.success(entry.data)
                }
            }
            runCatching {
                val response = audiusApi.searchTracks(query = trimmed, limit = limit, offset = offset)
                val qLower = trimmed.lowercase()
                val queryTokens = qLower.split(Regex("\\s+")).filter { it.length >= 2 }
                val allowLongForm = listOf("mix", "set", "podcast", "radio", "lofi", "nonstop", "non-stop", "jukebox", "mashup")
                    .any { qLower.contains(it) }

                val rawTracks = response.data.orEmpty()
                    .mapNotNull { it.toDomain() }
                    .distinctBy { it.id }
                    .filter { track ->
                        allowLongForm || track.durationSeconds <= 0 || track.durationSeconds <= 18 * 60
                    }

                fun relevanceScore(track: Track): Int {
                    val titleLower = track.title.lowercase()
                    val artistLower = track.artist.lowercase()
                    var score = 0
                    if (titleLower == qLower) score += 100
                    else if (titleLower.startsWith(qLower)) score += 60
                    else if (titleLower.contains(qLower)) score += 45

                    if (artistLower == qLower) score += 50
                    else if (artistLower.contains(qLower)) score += 30

                    if (queryTokens.isNotEmpty()) {
                        val combined = "$titleLower $artistLower"
                        val matchedTokens = queryTokens.count { combined.contains(it) }
                        if (matchedTokens == queryTokens.size) score += 35
                        else score += matchedTokens * 8
                    }

                    if (track.isVerified) score += 12
                    if (track.artworkSmallUrl != null || track.artworkUrl != null) score += 5
                    return score
                }

                val ranked = rawTracks.sortedWith(
                    compareByDescending<Track> { relevanceScore(it) }
                        .thenByDescending { it.isVerified }
                        .thenByDescending { it.playCount + it.favoriteCount * 5L }
                )
                val items = diversifyByArtist(ranked, maxPerArtist = 2)
                if (items.isNotEmpty()) {
                    searchCache[key] = CacheEntry(items, System.currentTimeMillis())
                }
                items
            }.onFailure { if (it is CancellationException) throw it }
        }

    private fun rankAndDiversifyAudius(tracks: List<Track>, maxPerArtist: Int): List<Track> {
        val ranked = tracks
            .distinctBy { it.id }
            .sortedWith(
                compareByDescending<Track> { it.isVerified }
                    .thenByDescending { it.artworkSmallUrl != null || it.artworkUrl != null }
                    .thenByDescending { it.playCount + it.favoriteCount * 5L }
            )
        return diversifyByArtist(ranked, maxPerArtist = maxPerArtist)
    }

    suspend fun getPopularArtists(regionFilter: String = "All"): Result<List<ArtistItem>> =
        withContext(Dispatchers.IO) {
            artistsCache[regionFilter]?.let { entry ->
                if (System.currentTimeMillis() - entry.timestampMs < ARTISTS_TTL_MS && entry.data.isNotEmpty()) {
                    return@withContext Result.success(entry.data)
                }
            }
            runCatching {
                val seen = LinkedHashMap<String, ArtistItem>()
                val indianQueries = when (regionFilter) {
                    "Bollywood" -> listOf("Arijit Singh", "A. R. Rahman", "Shreya Ghoshal", "Pritam", "Atif Aslam", "Sonu Nigam")
                    "Punjabi" -> listOf("Diljit Dosanjh", "AP Dhillon", "Karan Aujla", "Sidhu Moose Wala", "Shubh", "Badshah")
                    "South" -> listOf("Anirudh", "A. R. Rahman", "Yuvan Shankar Raja", "Devi Sri Prasad", "Ilaiyaraaja", "Sid Sriram")
                    "Indie" -> listOf("Prateek Kuhad", "Ritviz", "Anuv Jain", "When Chai Met Toast", "Divine", "Lifafa")
                    "Indian" -> com.example.data.model.INDIA_FEATURED_ARTIST_QUERIES.take(10)
                    "Global" -> emptyList()
                    else -> com.example.data.model.INDIA_FEATURED_ARTIST_QUERIES.take(6)
                }

                coroutineScope {
                    val globalDef = if (regionFilter == "All" || regionFilter == "Global") {
                        async {
                            withTimeoutOrNull(EXTRA_TIMEOUT_MS) {
                                runCatching {
                                    audiusApi.getTrendingTracks(
                                        genre = null,
                                        time = "allTime",
                                        limit = 50,
                                    ).data.orEmpty()
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                    } else null

                    val indianDefs = indianQueries.map { q ->
                        async {
                            withTimeoutOrNull(SEARCH_TIMEOUT_MS) {
                                runCatching {
                                    audiusApi.searchUsers(query = q, limit = 3)
                                        .data.orEmpty()
                                        .mapNotNull { it.toArtistItem() }
                                }.getOrDefault(emptyList())
                            }.orEmpty()
                        }
                    }

                    // Show fast global trending artists immediately alongside whatever Indian artist searches returned in time
                    val indianResults = indianDefs.awaitAll()
                    indianResults.forEach { list ->
                        list.firstOrNull()?.let { artist ->
                            if (!seen.containsKey(artist.id)) seen[artist.id] = artist
                        }
                    }
                    globalDef?.await()?.forEach { dto ->
                        val trackArt = dto.artwork?.size480?.takeIf { it.isNotBlank() }
                            ?: dto.artwork?.size1000?.takeIf { it.isNotBlank() }
                            ?: dto.artwork?.size150?.takeIf { it.isNotBlank() }
                        val artist = dto.user?.toArtistItem(fallbackPhotoUrl = trackArt) ?: return@forEach
                        if (!seen.containsKey(artist.id)) {
                            seen[artist.id] = artist
                        }
                    }
                    indianResults.forEach { list ->
                        list.drop(1).forEach { artist ->
                            if (!seen.containsKey(artist.id)) seen[artist.id] = artist
                        }
                    }
                }
                val resultList = seen.values.toList()
                if (resultList.isNotEmpty()) {
                    artistsCache[regionFilter] = CacheEntry(resultList, System.currentTimeMillis())
                }
                resultList
            }.onFailure { if (it is CancellationException) throw it }
        }

    suspend fun searchArtists(query: String): Result<List<ArtistItem>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext Result.success(emptyList())
        runCatching {
            val response = audiusApi.searchUsers(query = trimmed, limit = 25)
            response.data.orEmpty()
                .mapNotNull { it.toArtistItem() }
                .distinctBy { it.id }
        }.onFailure { if (it is CancellationException) throw it }
    }

    private fun indianQueriesForGenre(genre: String): List<String> = when (genre) {
        "Bollywood" -> listOf("Bollywood", "Hindi", "Arijit Singh")
        "Punjabi" -> listOf("Punjabi", "Diljit Dosanjh", "AP Dhillon")
        "Hindi Lofi" -> listOf("Hindi lofi", "Bollywood lofi", "Indian chill")
        "Tamil" -> listOf("Tamil", "Anirudh", "A. R. Rahman")
        "Telugu" -> listOf("Telugu", "Tollywood", "South Indian")
        "Indian Indie" -> listOf("Indian indie", "Prateek Kuhad", "Ritviz")
        "Sufi" -> listOf("Sufi", "Qawwali", "Atif Aslam")
        "Desi Hip-Hop" -> listOf("Desi hip hop", "Indian rap", "Divine")
        else -> listOf(genre)
    }

    companion object {
        private const val TRENDING_TTL_MS = 3 * 60 * 1000L
        private const val SEARCH_TTL_MS = 2 * 60 * 1000L
        private const val ARTISTS_TTL_MS = 5 * 60 * 1000L
        private const val SEARCH_TIMEOUT_MS = 4_500L
        private const val EXTRA_TIMEOUT_MS = 5_000L
    }
}

class LyricsRepository(
    private val lrcLibApi: LrcLibApi,
    private val customSourceService: CustomSourceService,
) {
    private val cache = ConcurrentHashMap<String, LyricsState>()

    suspend fun fetchLyricsForTrack(track: Track): LyricsState = withContext(Dispatchers.IO) {
        cache[track.id]?.let { cached ->
            if (cached !is LyricsState.Error) return@withContext cached
        }

        // 0. If the track provides a custom lyricsUrl (from JSON playlist or direct audio source), fetch it first
        val customLyricsUrl = track.lyricsUrlOverride?.takeIf { it.isNotBlank() }
        if (customLyricsUrl != null) {
            val rawCustom = customSourceService.fetchRawText(customLyricsUrl)
            if (!rawCustom.isNullOrBlank()) {
                val synced = LrcParser.parseSynced(rawCustom)
                val state = if (synced.isNotEmpty()) {
                    LyricsState.Synced(synced)
                } else {
                    val plain = LrcParser.parsePlain(rawCustom)
                    if (plain.isNotEmpty()) LyricsState.Plain(plain) else LyricsState.NotFound
                }
                if (state !is LyricsState.NotFound) {
                    cache[track.id] = state
                    return@withContext state
                }
            }
        }

        // Radio live streams without custom lyricsUrl don't match LRCLIB songs
        if (track.isLiveStream) {
            cache[track.id] = LyricsState.NotFound
            return@withContext LyricsState.NotFound
        }

        val cleanedTitle = LrcParser.cleanTrackTitle(track.title)
        val durationArg = track.durationSeconds.takeIf { it > 0 }

        try {
            // 1. Try exact /api/get first with cleaned title
            val exactResp = lrcLibApi.getLyrics(
                trackName = cleanedTitle,
                artistName = track.artist,
                durationSeconds = durationArg,
            )
            if (exactResp.isSuccessful) {
                val mapped = mapDtoToState(exactResp.body())
                if (mapped !is LyricsState.NotFound) {
                    cache[track.id] = mapped
                    return@withContext mapped
                }
            }

            // 2. Fallback: /api/search with track_name + artist_name
            val searchResp = lrcLibApi.searchLyrics(
                trackName = cleanedTitle,
                artistName = track.artist,
            )
            if (searchResp.isSuccessful) {
                val best = pickBestMatch(searchResp.body().orEmpty(), track.durationSeconds)
                if (best != null) {
                    val mapped = mapDtoToState(best)
                    if (mapped !is LyricsState.NotFound) {
                        cache[track.id] = mapped
                        return@withContext mapped
                    }
                }
            }

            // 3. Final fallback: broader search
            val queryResp = lrcLibApi.searchLyricsByQuery(query = "$cleanedTitle ${track.artist}")
            if (queryResp.isSuccessful) {
                val best = pickBestMatch(queryResp.body().orEmpty(), track.durationSeconds)
                if (best != null) {
                    val mapped = mapDtoToState(best)
                    if (mapped !is LyricsState.NotFound) {
                        cache[track.id] = mapped
                        return@withContext mapped
                    }
                }
            }

            cache[track.id] = LyricsState.NotFound
            LyricsState.NotFound
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LyricsState.Error(e.localizedMessage ?: "Network error while loading lyrics")
        }
    }

    private fun pickBestMatch(
        candidates: List<com.example.data.api.LrcLibResponseDto>,
        targetDurationSec: Int,
    ): com.example.data.api.LrcLibResponseDto? {
        if (candidates.isEmpty()) return null
        return candidates
            .filter {
                !it.syncedLyrics.isNullOrBlank() ||
                    !it.plainLyrics.isNullOrBlank() ||
                    it.instrumental == true
            }
            .sortedWith(
                compareByDescending<com.example.data.api.LrcLibResponseDto> {
                    !it.syncedLyrics.isNullOrBlank()
                }.thenBy { dto ->
                    if (targetDurationSec > 0 && dto.duration != null) {
                        abs(dto.duration - targetDurationSec)
                    } else {
                        1000.0
                    }
                }
            )
            .firstOrNull()
    }

    private fun mapDtoToState(dto: com.example.data.api.LrcLibResponseDto?): LyricsState {
        if (dto == null) return LyricsState.NotFound
        val synced = LrcParser.parseSynced(dto.syncedLyrics)
        if (synced.isNotEmpty()) return LyricsState.Synced(synced)
        if (dto.instrumental == true) return LyricsState.Instrumental
        val plain = LrcParser.parsePlain(dto.plainLyrics)
        if (plain.isNotEmpty()) return LyricsState.Plain(plain)
        return LyricsState.NotFound
    }
}

class SourcesRepository(
    private val context: Context,
    private val dao: LibraryDao,
    private val customSourceService: CustomSourceService,
) {
    val customSources: Flow<List<MusicSourceItem>> = dao.observeCustomSources().map { list ->
        list.map { it.toDomain() }
    }

    val localTracks: Flow<List<Track>> = dao.observeLocalTracks().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun testSource(
        type: MusicSourceType,
        url: String,
        apiKey: String = "",
    ): SourceTestResult {
        return customSourceService.testSource(type, url, apiKey)
    }

    suspend fun loadTracksFromCustomSource(source: MusicSourceItem): List<Track> {
        return customSourceService.loadTracksFromSource(source)
    }

    suspend fun searchCustomApi(source: MusicSourceItem, query: String): List<Track> {
        return customSourceService.searchCustomApi(source, query)
    }

    suspend fun saveCustomSource(
        id: String?,
        name: String,
        type: MusicSourceType,
        url: String,
        artist: String,
        artworkUrl: String,
        lyricsUrl: String,
        isEnabled: Boolean = true,
    ): String {
        val sourceId = id?.takeIf { it.isNotBlank() } ?: "src_${UUID.randomUUID().toString().take(8)}"
        dao.upsertCustomSource(
            CustomSourceEntity(
                id = sourceId,
                name = name.trim(),
                type = type.name,
                url = url.trim(),
                artist = artist.trim(),
                artworkUrl = artworkUrl.trim(),
                lyricsUrl = lyricsUrl.trim(),
                isEnabled = isEnabled,
            )
        )
        return sourceId
    }

    suspend fun setCustomSourceEnabled(sourceId: String, enabled: Boolean) {
        dao.setCustomSourceEnabled(sourceId, enabled)
    }

    suspend fun deleteCustomSource(sourceId: String) {
        dao.deleteCustomSource(sourceId)
    }

    suspend fun importLocalAudioFiles(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext 0
        val artDir = File(context.filesDir, "local_artwork").apply { mkdirs() }
        val imported = mutableListOf<LocalTrackEntity>()

        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val displayName = queryDisplayName(uri)
                ?.substringBeforeLast('.')
                ?.takeIf { it.isNotBlank() }
                ?: "Local Track"

            var title = displayName
            var artist = "Local Device"
            var genre: String? = null
            var durationSec = 0
            var artPath: String? = null

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }?.let { artist = it }
                genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                    ?.takeIf { it.isNotBlank() }
                val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                durationSec = (durMs / 1000L).toInt().coerceAtLeast(0)

                val embedded = retriever.embeddedPicture
                if (embedded != null && embedded.isNotEmpty()) {
                    val fileHash = uri.toString().hashCode().toUInt().toString(16)
                    val outFile = File(artDir, "art_$fileHash.jpg")
                    outFile.writeBytes(embedded)
                    artPath = Uri.fromFile(outFile).toString()
                }
            } catch (_: Exception) {
                // Keep display name fallback when retriever cannot read metadata
            } finally {
                runCatching { retriever.release() }
            }

            val idHash = uri.toString().hashCode().toUInt().toString(16)
            imported.add(
                LocalTrackEntity(
                    id = "local_$idHash",
                    contentUri = uri.toString(),
                    title = title,
                    artist = artist,
                    genre = genre,
                    durationSeconds = durationSec,
                    artworkPath = artPath,
                )
            )
        }

        if (imported.isNotEmpty()) {
            dao.insertLocalTracks(imported)
        }
        imported.size
    }

    suspend fun clearLocalTracks() = withContext(Dispatchers.IO) {
        dao.clearLocalTracks()
        runCatching {
            File(context.filesDir, "local_artwork").deleteRecursively()
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }
}

class LibraryRepository(private val dao: LibraryDao) {
    val favorites: Flow<List<Track>> = dao.observeFavorites().map { list ->
        list.map { it.toDomain() }
    }

    val favoriteIds: Flow<Set<String>> = dao.observeFavoriteIds().map { it.toSet() }

    val playlists: Flow<List<PlaylistSummary>> = dao.observePlaylistSummaries().map { list ->
        list.map {
            PlaylistSummary(
                id = it.id,
                name = it.name,
                description = it.description,
                trackCount = it.trackCount,
                coverArtworkUrl = it.coverArtworkUrl,
                createdAt = it.createdAt,
            )
        }
    }

    fun observeTracksForPlaylist(playlistId: Long): Flow<List<Track>> =
        dao.observeTracksForPlaylist(playlistId).map { list -> list.map { it.toDomain() } }

    fun observePlaylistIdsContainingTrack(trackId: String): Flow<Set<Long>> =
        dao.observePlaylistIdsContainingTrack(trackId).map { it.toSet() }

    suspend fun toggleFavorite(track: Track, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.deleteFavorite(track.id)
        } else {
            dao.insertFavorite(FavoriteTrackEntity.fromDomain(track))
        }
    }

    suspend fun createPlaylist(name: String, description: String): Long {
        return dao.insertPlaylist(
            PlaylistEntity(name = name.trim(), description = description.trim())
        )
    }

    suspend fun renamePlaylist(playlistId: Long, name: String, description: String) {
        dao.updatePlaylist(playlistId, name.trim(), description.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, track: Track) {
        dao.upsertSavedTrack(SavedTrackEntity.fromDomain(track))
        val pos = dao.getNextPositionForPlaylist(playlistId)
        dao.insertPlaylistTrack(
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = track.id,
                position = pos,
            )
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        dao.deletePlaylistTrack(playlistId, trackId)
    }
}

class YouTubeRepository(private val youtubeApi: YouTubeApi) {
    suspend fun getTrendingMusicVideos(
        apiKey: String,
        regionCode: String? = null,
    ): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Add your YouTube Data API v3 key in Settings → Audio sources to use YouTube."
                    )
                )
            }
            try {
                val resp = youtubeApi.getPopularMusicVideos(
                    regionCode = regionCode,
                    apiKey = cleanKey,
                )
                if (!resp.isSuccessful) {
                    val errorMsg = YouTubeApiParser.parseHttpError(
                        resp.code(),
                        runCatching { resp.errorBody()?.string() }.getOrNull(),
                    )
                    return@withContext Result.failure(IllegalStateException(errorMsg))
                }
                val tracks = resp.body()?.items.orEmpty()
                    .filter { it.status?.embeddable != false }
                    .mapNotNull { it.toDomainTrack() }
                Result.success(tracks)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        e.localizedMessage ?: "Network error while loading YouTube music videos."
                    )
                )
            }
        }

    suspend fun searchMusicVideos(apiKey: String, query: String): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Add your YouTube Data API v3 key in Settings → Audio sources to search YouTube."
                    )
                )
            }
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext Result.success(emptyList())
            try {
                val searchResp = youtubeApi.searchMusicVideos(
                    query = trimmed,
                    apiKey = cleanKey,
                )
                if (!searchResp.isSuccessful) {
                    val errorMsg = YouTubeApiParser.parseHttpError(
                        searchResp.code(),
                        runCatching { searchResp.errorBody()?.string() }.getOrNull(),
                    )
                    return@withContext Result.failure(IllegalStateException(errorMsg))
                }

                val searchItems = searchResp.body()?.items.orEmpty()
                val videoIds = searchItems
                    .mapNotNull { it.id?.videoId }
                    .filter { YOUTUBE_VIDEO_ID_REGEX.matches(it) }
                    .distinct()

                if (videoIds.isEmpty()) {
                    return@withContext Result.success(emptyList())
                }

                // Fetch video details to get exact durations and confirm embeddability (1 quota unit)
                val detailsResp = runCatching {
                    youtubeApi.getVideosByIds(
                        ids = videoIds.joinToString(","),
                        apiKey = cleanKey,
                    )
                }.getOrNull()

                if (detailsResp != null && detailsResp.isSuccessful) {
                    val detailsMap = detailsResp.body()?.items.orEmpty()
                        .filter { it.status?.embeddable == true }
                        .associateBy { it.id.orEmpty() }
                    val ordered = videoIds.mapNotNull { id ->
                        detailsMap[id]?.toDomainTrack()
                    }
                    return@withContext Result.success(ordered)
                }

                // Fallback to search snippet items (already filtered with videoEmbeddable=true)
                val fallback = searchItems.mapNotNull { item ->
                    val vid = item.id?.videoId?.takeIf { YOUTUBE_VIDEO_ID_REGEX.matches(it) }
                        ?: return@mapNotNull null
                    val snippet = item.snippet ?: return@mapNotNull null
                    val title = YouTubeApiParser.decodeHtmlEntities(snippet.title.orEmpty()).ifBlank { "Untitled" }
                    val artist = YouTubeApiParser.decodeHtmlEntities(snippet.channelTitle.orEmpty()).ifBlank { "YouTube" }
                    val thumbs = snippet.thumbnails
                    val largeArt = thumbs?.maxres?.url ?: thumbs?.standard?.url ?: thumbs?.high?.url ?: thumbs?.medium?.url ?: thumbs?.default?.url
                    val smallArt = thumbs?.medium?.url ?: thumbs?.high?.url ?: thumbs?.default?.url
                    Track(
                        id = "yt_$vid",
                        title = title,
                        artist = artist,
                        artistHandle = artist,
                        artworkUrl = largeArt,
                        artworkSmallUrl = smallArt,
                        genre = "Music Video",
                        durationSeconds = 0,
                        releaseDate = snippet.publishedAt,
                        sourceId = AppSettings.BUILTIN_YOUTUBE_ID,
                        sourceName = "YouTube",
                        sourceType = MusicSourceType.YOUTUBE,
                        streamUrlOverride = "https://www.youtube.com/watch?v=$vid",
                    )
                }
                Result.success(fallback)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        e.localizedMessage ?: "Network error while searching YouTube music videos."
                    )
                )
            }
        }

    suspend fun testApiKey(apiKey: String): SourceTestResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext SourceTestResult.Failure(
                "Paste your YouTube Data API v3 key before testing."
            )
        }
        try {
            val resp = youtubeApi.getPopularMusicVideos(maxResults = 1, apiKey = cleanKey)
            if (!resp.isSuccessful) {
                val msg = YouTubeApiParser.parseHttpError(
                    resp.code(),
                    runCatching { resp.errorBody()?.string() }.getOrNull(),
                )
                return@withContext SourceTestResult.Failure(msg)
            }
            val count = resp.body()?.items.orEmpty().size
            SourceTestResult.Success(
                summary = if (count > 0) {
                    "Key works — YouTube Music videos ready"
                } else {
                    "Key accepted by YouTube Data API v3"
                },
                trackCount = count,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SourceTestResult.Failure(
                e.localizedMessage ?: "Network error while validating YouTube API key."
            )
        }
    }

    private fun YouTubeVideoItemDto.toDomainTrack(): Track? {
        val vid = id?.takeIf { YOUTUBE_VIDEO_ID_REGEX.matches(it) } ?: return null
        val snippet = snippet ?: return null
        val title = YouTubeApiParser.decodeHtmlEntities(snippet.title.orEmpty()).ifBlank { "Untitled" }
        val artist = YouTubeApiParser.decodeHtmlEntities(snippet.channelTitle.orEmpty()).ifBlank { "YouTube" }
        val thumbs = snippet.thumbnails
        val largeArt = thumbs?.maxres?.url ?: thumbs?.standard?.url ?: thumbs?.high?.url ?: thumbs?.medium?.url ?: thumbs?.default?.url
        val smallArt = thumbs?.medium?.url ?: thumbs?.high?.url ?: thumbs?.default?.url
        val durationSec = YouTubeApiParser.parseIsoDurationSeconds(contentDetails?.duration)
        return Track(
            id = "yt_$vid",
            title = title,
            artist = artist,
            artistHandle = artist,
            artworkUrl = largeArt,
            artworkSmallUrl = smallArt,
            genre = "Music Video",
            durationSeconds = durationSec,
            releaseDate = snippet.publishedAt,
            sourceId = AppSettings.BUILTIN_YOUTUBE_ID,
            sourceName = "YouTube",
            sourceType = MusicSourceType.YOUTUBE,
            streamUrlOverride = "https://www.youtube.com/watch?v=$vid",
        )
    }
}
