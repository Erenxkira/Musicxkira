package com.example.data.repository

import com.example.data.api.ITunesApi
import com.example.data.model.ArtistItem
import com.example.data.model.INDIA_FEATURED_ARTIST_QUERIES
import com.example.data.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

class ITunesRepository(private val api: ITunesApi) {
    private data class CacheEntry<T>(val data: T, val timestampMs: Long)

    private val chartCache = ConcurrentHashMap<String, CacheEntry<List<Track>>>()
    private val searchCache = ConcurrentHashMap<String, CacheEntry<List<Track>>>()
    private val artistsCache = ConcurrentHashMap<String, CacheEntry<List<ArtistItem>>>()

    fun peekTopTracks(genre: String?): List<Track>? {
        val key = genre?.takeIf { it.isNotBlank() && it != "All" } ?: "All"
        val entry = chartCache[key] ?: return null
        return if (System.currentTimeMillis() - entry.timestampMs < CHART_TTL_MS && entry.data.isNotEmpty()) {
            entry.data
        } else null
    }

    suspend fun getTopTracks(genre: String?): Result<List<Track>> = withContext(Dispatchers.IO) {
        val key = genre?.takeIf { it.isNotBlank() && it != "All" } ?: "All"
        peekTopTracks(genre)?.let { return@withContext Result.success(it) }

        runCatching {
            val tracks = if (key == "All") {
                val rssTracks = withTimeoutOrNull(REQUEST_TIMEOUT_MS) {
                    runCatching {
                        api.getTopSongsRss(country = "in", limit = 25)
                            .feed?.entry.orEmpty()
                            .mapNotNull { it.toDomain() }
                    }.getOrDefault(emptyList())
                }.orEmpty()
                if (rssTracks.isNotEmpty()) {
                    rssTracks
                } else {
                    api.searchSongs(term = "Bollywood hits", country = "IN", limit = 30)
                        .results.mapNotNull { it.toDomain() }
                }
            } else {
                val query = when (key) {
                    "Bollywood" -> "Bollywood Hindi hits"
                    "Punjabi" -> "Punjabi hits"
                    "Hindi Lofi" -> "Hindi lofi"
                    "Tamil" -> "Tamil hits Anirudh"
                    "Telugu" -> "Telugu hits"
                    "Indian Indie" -> "Indian Indie Hindi"
                    "Sufi" -> "Sufi Hindi"
                    "Desi Hip-Hop" -> "Indian hip hop rap"
                    "Lo-Fi" -> "lofi chill"
                    else -> key
                }
                val country = if (key in com.example.data.model.INDIAN_GENRE_FILTERS) "IN" else "US"
                api.searchSongs(term = query, country = country, limit = 35)
                    .results.mapNotNull { it.toDomain() }
            }

            val diverse = diversifyByArtist(tracks, maxPerArtist = 3)
            if (diverse.isNotEmpty()) {
                chartCache[key] = CacheEntry(diverse, System.currentTimeMillis())
            }
            diverse
        }.onFailure { if (it is CancellationException) throw it }
    }

    suspend fun searchTracks(query: String, limit: Int = 35): Result<List<Track>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext Result.success(emptyList())
        val key = "${trimmed.lowercase()}|$limit"
        searchCache[key]?.let { entry ->
            if (System.currentTimeMillis() - entry.timestampMs < SEARCH_TTL_MS && entry.data.isNotEmpty()) {
                return@withContext Result.success(entry.data)
            }
        }
        runCatching {
            val items = api.searchSongs(term = trimmed, country = "IN", limit = limit)
                .results.mapNotNull { it.toDomain() }
                .distinctBy { it.id }
            if (items.isNotEmpty()) {
                searchCache[key] = CacheEntry(items, System.currentTimeMillis())
            }
            items
        }.onFailure { if (it is CancellationException) throw it }
    }

    suspend fun getFeaturedArtists(regionFilter: String = "All"): Result<List<ArtistItem>> =
        withContext(Dispatchers.IO) {
            artistsCache[regionFilter]?.let { entry ->
                if (System.currentTimeMillis() - entry.timestampMs < ARTISTS_TTL_MS && entry.data.isNotEmpty()) {
                    return@withContext Result.success(entry.data)
                }
            }
            runCatching {
                val queries = when (regionFilter) {
                    "Bollywood" -> listOf("Arijit Singh", "A. R. Rahman", "Shreya Ghoshal", "Pritam", "Atif Aslam", "Sonu Nigam", "Sunidhi Chauhan", "Jubin Nautiyal", "Armaan Malik", "Vishal-Shekhar")
                    "Punjabi" -> listOf("Diljit Dosanjh", "AP Dhillon", "Karan Aujla", "Sidhu Moose Wala", "Shubh", "Badshah", "Guru Randhawa", "Harrdy Sandhu")
                    "South" -> listOf("Anirudh Ravichander", "A. R. Rahman", "Yuvan Shankar Raja", "Devi Sri Prasad", "Ilaiyaraaja", "Sid Sriram", "Thaman S", "DSP")
                    "Indie" -> listOf("Prateek Kuhad", "Ritviz", "Anuv Jain", "When Chai Met Toast", "Divine", "Lifafa", "Seedhe Maut", "KRSNA")
                    "Global" -> listOf("The Weeknd", "Taylor Swift", "Drake", "Billie Eilish", "Ed Sheeran", "Dua Lipa", "Travis Scott", "Coldplay")
                    "Indian" -> INDIA_FEATURED_ARTIST_QUERIES.take(16)
                    else -> INDIA_FEATURED_ARTIST_QUERIES.take(10) + listOf("The Weeknd", "Drake", "Taylor Swift", "Ed Sheeran")
                }

                val results = coroutineScope {
                    queries.map { q ->
                        async {
                            withTimeoutOrNull(REQUEST_TIMEOUT_MS) {
                                runCatching {
                                    val dto = api.searchSongs(term = q, country = "IN", limit = 4)
                                        .results.firstOrNull { dto ->
                                            val name = dto.artistName?.lowercase().orEmpty()
                                            name.contains(q.lowercase().split(" ").first()) && dto.highResArt(480) != null
                                        }
                                    dto?.let { matched ->
                                        ArtistItem(
                                            id = "itunes_artist_${matched.artistId ?: q.hashCode()}",
                                            name = q,
                                            handle = q,
                                            photoUrl = matched.highResArt(480),
                                            followerCount = 0L,
                                            isVerified = true,
                                        )
                                    }
                                }.getOrNull()
                            }
                        }
                    }.awaitAll().filterNotNull()
                }

                val distinct = results.distinctBy { it.name.lowercase() }
                if (distinct.isNotEmpty()) {
                    artistsCache[regionFilter] = CacheEntry(distinct, System.currentTimeMillis())
                }
                distinct
            }.onFailure { if (it is CancellationException) throw it }
        }

    companion object {
        private const val CHART_TTL_MS = 5 * 60 * 1000L
        private const val SEARCH_TTL_MS = 3 * 60 * 1000L
        private const val ARTISTS_TTL_MS = 10 * 60 * 1000L
        private const val REQUEST_TIMEOUT_MS = 5_000L
    }
}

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
