package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import org.json.JSONObject
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface YouTubeApi {
    @GET("search")
    suspend fun searchMusicVideos(
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        @Query("videoCategoryId") videoCategoryId: String = "10", // Music category
        @Query("videoEmbeddable") videoEmbeddable: String = "true",
        @Query("maxResults") maxResults: Int = 20,
        @Query("q") query: String,
        @Query("key") apiKey: String,
    ): Response<YouTubeSearchResponseDto>

    @GET("videos")
    suspend fun getVideosByIds(
        @Query("part") part: String = "snippet,contentDetails,status",
        @Query("id") ids: String,
        @Query("key") apiKey: String,
    ): Response<YouTubeVideosResponseDto>

    @GET("videos")
    suspend fun getPopularMusicVideos(
        @Query("part") part: String = "snippet,contentDetails,status",
        @Query("chart") chart: String = "mostPopular",
        @Query("videoCategoryId") videoCategoryId: String = "10", // Music category
        @Query("regionCode") regionCode: String? = null,
        @Query("maxResults") maxResults: Int = 20,
        @Query("key") apiKey: String,
    ): Response<YouTubeVideosResponseDto>

    companion object {
        const val BASE_URL = "https://www.googleapis.com/youtube/v3/"
        const val EMBED_REFERER = "https://www.kiramusic.app"
    }
}

@JsonClass(generateAdapter = true)
data class YouTubeSearchResponseDto(
    @Json(name = "items") val items: List<YouTubeSearchItemDto>? = null,
)

@JsonClass(generateAdapter = true)
data class YouTubeSearchItemDto(
    @Json(name = "id") val id: YouTubeSearchIdDto? = null,
    @Json(name = "snippet") val snippet: YouTubeSnippetDto? = null,
)

@JsonClass(generateAdapter = true)
data class YouTubeSearchIdDto(
    @Json(name = "videoId") val videoId: String? = null,
)

@JsonClass(generateAdapter = true)
data class YouTubeVideosResponseDto(
    @Json(name = "items") val items: List<YouTubeVideoItemDto>? = null,
)

@JsonClass(generateAdapter = true)
data class YouTubeVideoItemDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "snippet") val snippet: YouTubeSnippetDto? = null,
    @Json(name = "contentDetails") val contentDetails: YouTubeContentDetailsDto? = null,
    @Json(name = "status") val status: YouTubeVideoStatusDto? = null,
)

@JsonClass(generateAdapter = true)
data class YouTubeSnippetDto(
    @Json(name = "title") val title: String? = null,
    @Json(name = "channelTitle") val channelTitle: String? = null,
    @Json(name = "publishedAt") val publishedAt: String? = null,
    @Json(name = "thumbnails") val thumbnails: YouTubeThumbnailsDto? = null,
)

@JsonClass(generateAdapter = true)
data class YouTubeThumbnailsDto(
    @Json(name = "default") val default: YouTubeThumbnailDto? = null,
    @Json(name = "medium") val medium: YouTubeThumbnailDto? = null,
    @Json(name = "high") val high: YouTubeThumbnailDto? = null,
    @Json(name = "standard") val standard: YouTubeThumbnailDto? = null,
    @Json(name = "maxres") val maxres: YouTubeThumbnailDto? = null,
)

@JsonClass(generateAdapter = true)
data class YouTubeThumbnailDto(
    @Json(name = "url") val url: String? = null,
)

@JsonClass(generateAdapter = true)
data class YouTubeContentDetailsDto(
    @Json(name = "duration") val duration: String? = null,
)

@JsonClass(generateAdapter = true)
data class YouTubeVideoStatusDto(
    @Json(name = "embeddable") val embeddable: Boolean? = null,
)

object YouTubeApiParser {
    private val isoDurationRegex = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")

    fun parseIsoDurationSeconds(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val match = isoDurationRegex.matchEntire(raw.trim()) ?: return 0
        val hours = match.groupValues[1].toIntOrNull() ?: 0
        val minutes = match.groupValues[2].toIntOrNull() ?: 0
        val seconds = match.groupValues[3].toIntOrNull() ?: 0
        return (hours * 3600) + (minutes * 60) + seconds
    }

    fun decodeHtmlEntities(raw: String): String {
        return raw
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("""&#(\d+);""")) { match ->
                match.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: match.value
            }
    }

    fun parseHttpError(code: Int, rawErrorBody: String?): String {
        var reason = ""
        var message = ""
        if (!rawErrorBody.isNullOrBlank()) {
            runCatching {
                val root = JSONObject(rawErrorBody)
                val errObj = root.optJSONObject("error")
                message = errObj?.optString("message").orEmpty()
                val errorsArr = errObj?.optJSONArray("errors")
                if (errorsArr != null && errorsArr.length() > 0) {
                    reason = errorsArr.getJSONObject(0).optString("reason").orEmpty()
                }
                if (reason.isBlank()) {
                    reason = errObj?.optString("status").orEmpty()
                }
            }
        }

        val combined = "$reason $message".lowercase()
        return when {
            combined.contains("quotaexceeded") ||
                combined.contains("dailylimitexceeded") ||
                combined.contains("ratelimitexceeded") ||
                combined.contains("quota") ||
                code == 429 ->
                "YouTube API daily quota limit reached. Try again after the quota resets (midnight Pacific Time) or use another project key."

            combined.contains("keyinvalid") ||
                combined.contains("api_key_invalid") ||
                combined.contains("api key not valid") ||
                combined.contains("missing api key") ->
                "Invalid YouTube API key. Double-check the key in Settings → Audio sources."

            combined.contains("accessnotconfigured") ||
                combined.contains("has not been used in project") ||
                combined.contains("service_disabled") ->
                "YouTube Data API v3 is not enabled for this API key's project. Enable it in Google Cloud Console and try again."

            combined.contains("iprefererblocked") ||
                combined.contains("referrer_blocked") ||
                combined.contains("android_app_blocked") ||
                combined.contains("forbidden") ->
                "This YouTube API key blocked the request. Check its API/app restrictions in Google Cloud Console."

            code == 400 ->
                "Invalid YouTube API request or key. ${message.takeIf { it.isNotBlank() } ?: "Check your API key in Settings."}"

            code == 403 ->
                "YouTube API access denied. ${message.takeIf { it.isNotBlank() } ?: "Check your key and quota in Google Cloud Console."}"

            else ->
                message.takeIf { it.isNotBlank() }
                    ?: "YouTube API error (HTTP $code). Please try again."
        }
    }
}
