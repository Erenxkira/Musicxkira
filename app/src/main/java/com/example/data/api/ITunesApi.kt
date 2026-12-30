package com.example.data.api

import com.example.data.model.AppSettings
import com.example.data.model.ArtistItem
import com.example.data.model.MusicSourceType
import com.example.data.model.Track
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class ITunesSearchResponse(
    val resultCount: Int = 0,
    val results: List<ITunesTrackDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ITunesTrackDto(
    val wrapperType: String? = null,
    val kind: String? = null,
    val artistId: Long? = null,
    val collectionId: Long? = null,
    val trackId: Long? = null,
    val artistName: String? = null,
    val collectionName: String? = null,
    val trackName: String? = null,
    val previewUrl: String? = null,
    val artworkUrl100: String? = null,
    val releaseDate: String? = null,
    val trackTimeMillis: Long? = null,
    val primaryGenreName: String? = null,
    val isStreamable: Boolean? = null,
) {
    fun highResArt(size: Int = 600): String? = artworkUrl100
        ?.takeIf { it.isNotBlank() }
        ?.replace(Regex("""\d+x\d+bb"""), "${size}x${size}bb")

    fun toDomain(): Track? {
        val id = trackId?.takeIf { it > 0L } ?: return null
        val title = trackName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val artist = artistName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val preview = previewUrl?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
            ?: return null
        val artLarge = highResArt(600)
        val artSmall = highResArt(300) ?: artLarge
        val durationSec = ((trackTimeMillis ?: 30_000L) / 1000L).toInt().coerceAtLeast(30)
        return Track(
            id = "itunes_$id",
            title = title,
            artist = artist,
            artistHandle = artist,
            artworkUrl = artLarge,
            artworkSmallUrl = artSmall,
            genre = primaryGenreName?.takeIf { it.isNotBlank() },
            durationSeconds = durationSec,
            releaseDate = releaseDate?.takeIf { it.isNotBlank() },
            sourceId = AppSettings.BUILTIN_ITUNES_ID,
            sourceName = "iTunes",
            sourceType = MusicSourceType.ITUNES,
            streamUrlOverride = preview,
            isVerified = true,
            albumName = collectionName?.trim()?.takeIf { it.isNotEmpty() },
            isPreview = true,
        )
    }

    fun toArtistItem(): ArtistItem? {
        val id = artistId?.takeIf { it > 0L } ?: return null
        val rawName = artistName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val primaryName = rawName.split(",", "&").firstOrNull()?.trim()?.takeIf { it.isNotEmpty() } ?: rawName
        return ArtistItem(
            id = "itunes_artist_$id",
            name = primaryName,
            handle = primaryName,
            photoUrl = highResArt(480),
            followerCount = 0L,
            isVerified = true,
        )
    }
}

// iTunes RSS Top Songs feed models (https://itunes.apple.com/in/rss/topsongs/limit=25/json)
@JsonClass(generateAdapter = true)
data class ITunesRssResponse(
    val feed: ITunesRssFeed? = null,
)

@JsonClass(generateAdapter = true)
data class ITunesRssFeed(
    val entry: List<ITunesRssEntry>? = null,
)

@JsonClass(generateAdapter = true)
data class ITunesRssEntry(
    val id: ITunesRssId? = null,
    @Json(name = "im:name") val name: ITunesRssLabel? = null,
    @Json(name = "im:artist") val artist: ITunesRssLabel? = null,
    @Json(name = "im:image") val images: List<ITunesRssLabel>? = null,
    @Json(name = "im:collection") val collection: ITunesRssCollection? = null,
    @Json(name = "im:releaseDate") val releaseDate: ITunesRssLabel? = null,
    val category: ITunesRssCategory? = null,
    val link: List<ITunesRssLink>? = null,
) {
    fun toDomain(): Track? {
        val trackId = id?.attributes?.id?.takeIf { it.isNotBlank() } ?: return null
        val title = name?.label?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val artistName = artist?.label?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val previewLink = link?.firstOrNull {
            val attrs = it.attributes
            attrs?.rel == "enclosure" && (attrs.type?.startsWith("audio/") == true || attrs.href?.contains(".m4a") == true)
        }?.attributes?.href?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: return null

        val rawImage = images?.lastOrNull()?.label?.takeIf { it.isNotBlank() }
        val artLarge = rawImage?.replace(Regex("""\d+x\d+bb"""), "600x600bb")
        val artSmall = rawImage?.replace(Regex("""\d+x\d+bb"""), "300x300bb") ?: artLarge
        val albumTitle = collection?.name?.label?.trim()?.takeIf { it.isNotEmpty() }
        val genreLabel = category?.attributes?.label?.takeIf { it.isNotBlank() }

        return Track(
            id = "itunes_$trackId",
            title = title,
            artist = artistName,
            artistHandle = artistName,
            artworkUrl = artLarge,
            artworkSmallUrl = artSmall,
            genre = genreLabel,
            durationSeconds = 30,
            releaseDate = releaseDate?.label?.takeIf { it.isNotBlank() },
            sourceId = AppSettings.BUILTIN_ITUNES_ID,
            sourceName = "iTunes",
            sourceType = MusicSourceType.ITUNES,
            streamUrlOverride = previewLink,
            isVerified = true,
            albumName = albumTitle,
            isPreview = true,
        )
    }
}

@JsonClass(generateAdapter = true)
data class ITunesRssLabel(val label: String? = null)

@JsonClass(generateAdapter = true)
data class ITunesRssId(val attributes: ITunesRssIdAttrs? = null)

@JsonClass(generateAdapter = true)
data class ITunesRssIdAttrs(@Json(name = "im:id") val id: String? = null)

@JsonClass(generateAdapter = true)
data class ITunesRssCollection(@Json(name = "im:name") val name: ITunesRssLabel? = null)

@JsonClass(generateAdapter = true)
data class ITunesRssCategory(val attributes: ITunesRssCategoryAttrs? = null)

@JsonClass(generateAdapter = true)
data class ITunesRssCategoryAttrs(val label: String? = null)

@JsonClass(generateAdapter = true)
data class ITunesRssLink(val attributes: ITunesRssLinkAttrs? = null)

@JsonClass(generateAdapter = true)
data class ITunesRssLinkAttrs(
    val rel: String? = null,
    val type: String? = null,
    val href: String? = null,
)

interface ITunesApi {
    @GET("search")
    suspend fun searchSongs(
        @Query("term") term: String,
        @Query("country") country: String = "IN",
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 30,
    ): ITunesSearchResponse

    @GET("{country}/rss/topsongs/limit={limit}/json")
    suspend fun getTopSongsRss(
        @Path("country") country: String = "in",
        @Path("limit") limit: Int = 25,
    ): ITunesRssResponse

    companion object {
        const val BASE_URL = "https://itunes.apple.com/"
    }
}
