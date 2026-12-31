package com.example.data.repository

import com.example.data.api.RadioBrowserApi
import com.example.data.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class IndiaRadioRepository(private val api: RadioBrowserApi) {
    private data class CacheEntry(val data: List<Track>, val timestampMs: Long)

    private val stationsCache = ConcurrentHashMap<String, CacheEntry>()

    fun peekStations(genre: String?): List<Track>? {
        val key = genre?.takeIf { it.isNotBlank() && it != "All" } ?: "All"
        val entry = stationsCache[key] ?: return null
        return if (System.currentTimeMillis() - entry.timestampMs < CACHE_TTL_MS && entry.data.isNotEmpty()) {
            entry.data
        } else null
    }

    suspend fun getTopIndianStations(genre: String? = null): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            val key = genre?.takeIf { it.isNotBlank() && it != "All" } ?: "All"
            peekStations(genre)?.let { return@withContext Result.success(it) }

            runCatching {
                val language = when (key) {
                    "Bollywood", "Hindi Lofi", "Sufi", "Indian Indie", "Desi Hip-Hop" -> "hindi"
                    "Punjabi" -> "punjabi"
                    "Tamil" -> "tamil"
                    "Telugu" -> "telugu"
                    else -> null
                }
                val tag = when (key) {
                    "Bollywood" -> "bollywood"
                    "Hindi Lofi", "Lo-Fi" -> "lofi"
                    "Sufi" -> "sufi"
                    "Desi Hip-Hop", "Hip-Hop/Rap" -> "hip hop"
                    "Electronic" -> "electronic"
                    "Pop" -> "pop"
                    "Rock" -> "rock"
                    "Jazz" -> "jazz"
                    "Ambient" -> "ambient"
                    else -> null
                }
                val raw = api.searchStations(
                    countryCode = "IN",
                    language = language,
                    tag = tag,
                    limit = 30,
                )
                val stations = raw.mapNotNull { it.toDomain() }
                    .distinctBy { it.streamUrl }
                    .filter { !it.title.contains("news", ignoreCase = true) }

                // Fallback to general Indian music stations if specific tag returned too few
                val finalStations = if (stations.size >= 3 || (language == null && tag == null)) {
                    stations
                } else {
                    (stations + api.searchStations(
                        countryCode = "IN",
                        language = language,
                        tag = null,
                        limit = 25,
                    ).mapNotNull { it.toDomain() })
                        .distinctBy { it.streamUrl }
                        .filter { !it.title.contains("news", ignoreCase = true) }
                }

                if (finalStations.isNotEmpty()) {
                    stationsCache[key] = CacheEntry(finalStations, System.currentTimeMillis())
                }
                finalStations
            }.onFailure { if (it is CancellationException) throw it }
        }

    suspend fun searchStations(query: String, limit: Int = 20): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext Result.success(emptyList())
            val key = "q_${trimmed.lowercase()}"
            stationsCache[key]?.let { entry ->
                if (System.currentTimeMillis() - entry.timestampMs < SEARCH_TTL_MS && entry.data.isNotEmpty()) {
                    return@withContext Result.success(entry.data)
                }
            }
            runCatching {
                val indianStations = api.searchStations(
                    countryCode = "IN",
                    name = trimmed,
                    limit = limit,
                ).mapNotNull { it.toDomain() }
                val combined = if (indianStations.size >= 5) {
                    indianStations
                } else {
                    val globalStations = runCatching {
                        api.searchStations(
                            countryCode = null,
                            name = trimmed,
                            limit = limit,
                        ).mapNotNull { it.toDomain() }
                    }.getOrDefault(emptyList())
                    indianStations + globalStations
                }.distinctBy { it.streamUrl }
                if (combined.isNotEmpty()) {
                    stationsCache[key] = CacheEntry(combined, System.currentTimeMillis())
                }
                combined
            }.onFailure { if (it is CancellationException) throw it }
        }

    companion object {
        private const val CACHE_TTL_MS = 10 * 60 * 1000L
        private const val SEARCH_TTL_MS = 3 * 60 * 1000L
    }
}
