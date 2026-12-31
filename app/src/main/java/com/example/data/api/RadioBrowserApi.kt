package com.example.data.api

import com.example.data.model.AppSettings
import com.example.data.model.MusicSourceType
import com.example.data.model.Track
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class RadioBrowserStationDto(
    @Json(name = "stationuuid") val stationUuid: String? = null,
    val name: String? = null,
    @Json(name = "url_resolved") val urlResolved: String? = null,
    val url: String? = null,
    val favicon: String? = null,
    val tags: String? = null,
    val language: String? = null,
    val country: String? = null,
    val codec: String? = null,
    val bitrate: Int? = null,
    @Json(name = "clickcount") val clickCount: Long? = null,
    @Json(name = "lastcheckok") val lastCheckOk: Int? = null,
    @Json(name = "ssl_error") val sslError: Int? = null,
) {
    fun toDomain(): Track? {
        if (lastCheckOk == 0 || sslError == 1) return null
        val id = stationUuid?.takeIf { it.isNotBlank() } ?: return null
        val title = name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val stream = (urlResolved?.takeIf { it.isNotBlank() } ?: url?.takeIf { it.isNotBlank() })
            ?.trim()
            ?.takeIf { it.startsWith("https://") } // Enforce HTTPS for usesCleartextTraffic=false
            ?: return null

        val langLabel = language?.trim()?.takeIf { it.isNotEmpty() }
            ?.replaceFirstChar { it.uppercase() }
        val firstTag = tags?.split(",")
            ?.map { it.trim() }
            ?.firstOrNull { it.isNotBlank() && it.length <= 18 }
            ?.replaceFirstChar { it.uppercase() }
        val isIndia = country.equals("India", ignoreCase = true) ||
            country.isNullOrBlank()
        val subtitle = buildList {
            if (!langLabel.isNullOrBlank()) add(langLabel)
            if (!firstTag.isNullOrBlank() && !firstTag.equals(langLabel, ignoreCase = true)) add(firstTag)
            if (!isIndia && !country.isNullOrBlank()) add(country.trim())
            if (isEmpty()) add(if (isIndia) "India Live Radio" else "Live Radio")
        }.joinToString(" · ")

        val art = favicon?.trim()?.takeIf { it.startsWith("https://") }
        return Track(
            id = "radio_$id",
            title = title,
            artist = subtitle,
            artistHandle = country?.takeIf { it.isNotBlank() } ?: "India",
            artworkUrl = art,
            artworkSmallUrl = art,
            genre = firstTag ?: langLabel ?: "Live Radio",
            durationSeconds = 0,
            releaseDate = null,
            playCount = clickCount ?: 0L,
            sourceId = AppSettings.BUILTIN_INDIA_RADIO_ID,
            sourceName = if (isIndia) "India Radio" else "Live Radio",
            sourceType = MusicSourceType.RADIO_STREAM,
            streamUrlOverride = stream,
            isLiveStream = true,
            isVerified = (clickCount ?: 0L) >= 200L,
        )
    }
}

interface RadioBrowserApi {
    @GET("json/stations/search")
    suspend fun searchStations(
        @Query("countrycode") countryCode: String? = "IN",
        @Query("name") name: String? = null,
        @Query("language") language: String? = null,
        @Query("tag") tag: String? = null,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("is_https") isHttps: Boolean = true,
        @Query("limit") limit: Int = 30,
    ): List<RadioBrowserStationDto>

    companion object {
        const val BASE_URL = "https://de1.api.radio-browser.info/"
    }
}
