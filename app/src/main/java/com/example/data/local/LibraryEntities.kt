package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AppSettings
import com.example.data.model.MusicSourceItem
import com.example.data.model.MusicSourceType
import com.example.data.model.Track
import android.net.Uri
import java.io.File

@Entity(tableName = "favorite_tracks")
data class FavoriteTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val artistHandle: String,
    val artworkUrl: String?,
    val artworkSmallUrl: String?,
    val genre: String?,
    val durationSeconds: Int,
    val releaseDate: String?,
    val addedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "builtin_audius") val sourceId: String = AppSettings.BUILTIN_AUDIUS_ID,
    @ColumnInfo(defaultValue = "Audius") val sourceName: String = "Audius",
    @ColumnInfo(defaultValue = "AUDIUS") val sourceType: String = MusicSourceType.AUDIUS.name,
    val streamUrlOverride: String? = null,
    val lyricsUrlOverride: String? = null,
    @ColumnInfo(defaultValue = "0") val isLiveStream: Boolean = false,
) {
    fun toDomain(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        artistHandle = artistHandle,
        artworkUrl = artworkUrl,
        artworkSmallUrl = artworkSmallUrl,
        genre = genre,
        durationSeconds = durationSeconds,
        releaseDate = releaseDate,
        sourceId = sourceId,
        sourceName = sourceName,
        sourceType = runCatching { MusicSourceType.valueOf(sourceType) }.getOrDefault(MusicSourceType.AUDIUS),
        streamUrlOverride = streamUrlOverride,
        lyricsUrlOverride = lyricsUrlOverride,
        isLiveStream = isLiveStream,
    )

    companion object {
        fun fromDomain(track: Track): FavoriteTrackEntity = FavoriteTrackEntity(
            id = track.id,
            title = track.title,
            artist = track.artist,
            artistHandle = track.artistHandle,
            artworkUrl = track.artworkUrl,
            artworkSmallUrl = track.artworkSmallUrl,
            genre = track.genre,
            durationSeconds = track.durationSeconds,
            releaseDate = track.releaseDate,
            sourceId = track.sourceId,
            sourceName = track.sourceName,
            sourceType = track.sourceType.name,
            streamUrlOverride = track.streamUrlOverride,
            lyricsUrlOverride = track.lyricsUrlOverride,
            isLiveStream = track.isLiveStream,
        )
    }
}

@Entity(tableName = "saved_tracks")
data class SavedTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val artistHandle: String,
    val artworkUrl: String?,
    val artworkSmallUrl: String?,
    val genre: String?,
    val durationSeconds: Int,
    val releaseDate: String?,
    @ColumnInfo(defaultValue = "builtin_audius") val sourceId: String = AppSettings.BUILTIN_AUDIUS_ID,
    @ColumnInfo(defaultValue = "Audius") val sourceName: String = "Audius",
    @ColumnInfo(defaultValue = "AUDIUS") val sourceType: String = MusicSourceType.AUDIUS.name,
    val streamUrlOverride: String? = null,
    val lyricsUrlOverride: String? = null,
    @ColumnInfo(defaultValue = "0") val isLiveStream: Boolean = false,
) {
    fun toDomain(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        artistHandle = artistHandle,
        artworkUrl = artworkUrl,
        artworkSmallUrl = artworkSmallUrl,
        genre = genre,
        durationSeconds = durationSeconds,
        releaseDate = releaseDate,
        sourceId = sourceId,
        sourceName = sourceName,
        sourceType = runCatching { MusicSourceType.valueOf(sourceType) }.getOrDefault(MusicSourceType.AUDIUS),
        streamUrlOverride = streamUrlOverride,
        lyricsUrlOverride = lyricsUrlOverride,
        isLiveStream = isLiveStream,
    )

    companion object {
        fun fromDomain(track: Track): SavedTrackEntity = SavedTrackEntity(
            id = track.id,
            title = track.title,
            artist = track.artist,
            artistHandle = track.artistHandle,
            artworkUrl = track.artworkUrl,
            artworkSmallUrl = track.artworkSmallUrl,
            genre = track.genre,
            durationSeconds = track.durationSeconds,
            releaseDate = track.releaseDate,
            sourceId = track.sourceId,
            sourceName = track.sourceName,
            sourceType = track.sourceType.name,
            streamUrlOverride = track.streamUrlOverride,
            lyricsUrlOverride = track.lyricsUrlOverride,
            isLiveStream = track.isLiveStream,
        )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlist_id", "track_id"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlist_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = SavedTrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["track_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["playlist_id"]),
        Index(value = ["track_id"]),
    ],
)
data class PlaylistTrackCrossRef(
    @ColumnInfo(name = "playlist_id") val playlistId: Long,
    @ColumnInfo(name = "track_id") val trackId: String,
    val position: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_sources")
data class CustomSourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val url: String,
    val artist: String = "",
    val artworkUrl: String = "",
    val lyricsUrl: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toDomain(trackCount: Int = 0): MusicSourceItem = MusicSourceItem(
        id = id,
        name = name,
        type = runCatching { MusicSourceType.valueOf(type) }.getOrDefault(MusicSourceType.DIRECT_AUDIO),
        url = url,
        artist = artist,
        artworkUrl = artworkUrl,
        lyricsUrl = lyricsUrl,
        isEnabled = isEnabled,
        isBuiltIn = false,
        trackCount = trackCount,
        createdAt = createdAt,
    )
}

@Entity(tableName = "local_tracks")
data class LocalTrackEntity(
    @PrimaryKey val id: String,
    val contentUri: String,
    val title: String,
    val artist: String,
    val genre: String?,
    val durationSeconds: Int,
    val artworkPath: String?,
    val addedAt: Long = System.currentTimeMillis(),
) {
    fun toDomain(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        artistHandle = artist,
        artworkUrl = artworkPath,
        artworkSmallUrl = artworkPath,
        genre = genre,
        durationSeconds = durationSeconds,
        releaseDate = null,
        sourceId = AppSettings.BUILTIN_LOCAL_ID,
        sourceName = "Local Files",
        sourceType = MusicSourceType.LOCAL,
        streamUrlOverride = contentUri,
        lyricsUrlOverride = null,
        isLiveStream = false,
    )
}

@Entity(tableName = "downloaded_tracks")
data class DownloadedTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val artistHandle: String,
    val artworkUrl: String?,
    val artworkSmallUrl: String?,
    val genre: String?,
    val durationSeconds: Int,
    val releaseDate: String?,
    val sourceId: String = AppSettings.BUILTIN_AUDIUS_ID,
    val sourceName: String = "Audius",
    val sourceType: String = MusicSourceType.AUDIUS.name,
    val lyricsUrlOverride: String? = null,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val mimeType: String? = null,
    val codecLabel: String? = null,
    val downloadedAt: Long = System.currentTimeMillis(),
) {
    fun toDomain(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        artistHandle = artistHandle,
        artworkUrl = artworkUrl,
        artworkSmallUrl = artworkSmallUrl,
        genre = genre,
        durationSeconds = durationSeconds,
        releaseDate = releaseDate,
        sourceId = sourceId,
        sourceName = sourceName,
        sourceType = runCatching { MusicSourceType.valueOf(sourceType) }.getOrDefault(MusicSourceType.AUDIUS),
        streamUrlOverride = Uri.fromFile(File(localFilePath)).toString(),
        lyricsUrlOverride = lyricsUrlOverride,
        isLiveStream = false,
    )
}
