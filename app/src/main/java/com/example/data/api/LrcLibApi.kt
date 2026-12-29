package com.example.data.api

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class LrcLibResponseDto(
    val id: Long? = null,
    val name: String? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val albumName: String? = null,
    val duration: Double? = null,
    val instrumental: Boolean? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
)

interface LrcLibApi {
    @GET("api/get")
    suspend fun getLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("duration") durationSeconds: Int? = null,
    ): Response<LrcLibResponseDto>

    @GET("api/search")
    suspend fun searchLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String? = null,
    ): Response<List<LrcLibResponseDto>>

    @GET("api/search")
    suspend fun searchLyricsByQuery(
        @Query("q") query: String,
    ): Response<List<LrcLibResponseDto>>

    companion object {
        const val BASE_URL = "https://lrclib.net/"
        const val USER_AGENT = "KiraTune/1.0 (Android; https://github.com/Erenxkira/Musicxkira)"
    }
}
