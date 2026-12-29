package com.example.data.api

import com.example.data.model.Track
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class AudiusListResponse<T>(
    val data: List<T>? = null,
)

@JsonClass(generateAdapter = true)
data class AudiusSingleResponse<T>(
    val data: T? = null,
)

@JsonClass(generateAdapter = true)
data class AudiusArtworkDto(
    @Json(name = "150x150") val size150: String? = null,
    @Json(name = "480x480") val size480: String? = null,
    @Json(name = "1000x1000") val size1000: String? = null,
)

@JsonClass(generateAdapter = true)
data class AudiusUserDto(
    val id: String? = null,
    val name: String? = null,
    val handle: String? = null,
)

@JsonClass(generateAdapter = true)
data class AudiusTrackDto(
    val id: String? = null,
    val title: String? = null,
    val genre: String? = null,
    val duration: Int? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "play_count") val playCount: Long? = null,
    @Json(name = "favorite_count") val favoriteCount: Long? = null,
    @Json(name = "is_streamable") val isStreamable: Boolean? = null,
    val artwork: AudiusArtworkDto? = null,
    val user: AudiusUserDto? = null,
) {
    fun toDomain(): Track? {
        val trackId = id?.takeIf { it.isNotBlank() } ?: return null
        val trackTitle = title?.takeIf { it.isNotBlank() } ?: return null
        if (isStreamable == false) return null
        val artistName = user?.name?.takeIf { it.isNotBlank() }
            ?: user?.handle?.takeIf { it.isNotBlank() }
            ?: "Unknown Artist"
        val artistHandle = user?.handle?.takeIf { it.isNotBlank() } ?: artistName
        val largeArt = artwork?.size1000
            ?.takeIf { it.isNotBlank() }
            ?: artwork?.size480?.takeIf { it.isNotBlank() }
            ?: artwork?.size150?.takeIf { it.isNotBlank() }
        val smallArt = artwork?.size480
            ?.takeIf { it.isNotBlank() }
            ?: artwork?.size150?.takeIf { it.isNotBlank() }
            ?: largeArt
        return Track(
            id = trackId,
            title = trackTitle,
            artist = artistName,
            artistHandle = artistHandle,
            artworkUrl = largeArt,
            artworkSmallUrl = smallArt,
            genre = genre?.takeIf { it.isNotBlank() },
            durationSeconds = (duration ?: 0).coerceAtLeast(0),
            releaseDate = releaseDate?.takeIf { it.isNotBlank() }
                ?: createdAt?.takeIf { it.isNotBlank() },
            playCount = playCount ?: 0L,
            favoriteCount = favoriteCount ?: 0L,
        )
    }
}

interface AudiusApi {
    @GET("tracks/trending")
    suspend fun getTrendingTracks(
        @Query("genre") genre: String? = null,
        @Query("time") time: String = "week",
        @Query("limit") limit: Int = 40,
        @Query("app_name") appName: String = APP_NAME,
    ): AudiusListResponse<AudiusTrackDto>

    @GET("tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("limit") limit: Int = 35,
        @Query("app_name") appName: String = APP_NAME,
    ): AudiusListResponse<AudiusTrackDto>

    @GET("tracks/{id}")
    suspend fun getTrackById(
        @Path("id") id: String,
        @Query("app_name") appName: String = APP_NAME,
    ): AudiusSingleResponse<AudiusTrackDto>

    companion object {
        const val BASE_URL = "https://api.audius.co/v1/"
        const val APP_NAME = "KiraMusic"
    }
}
