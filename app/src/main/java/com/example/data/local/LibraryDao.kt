package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class PlaylistSummaryTuple(
    val id: Long,
    val name: String,
    val description: String,
    val createdAt: Long,
    val trackCount: Int,
    val coverArtworkUrl: String?,
)

@Dao
interface LibraryDao {
    @Query("SELECT * FROM favorite_tracks ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteTrackEntity>>

    @Query("SELECT id FROM favorite_tracks")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(entity: FavoriteTrackEntity)

    @Query("DELETE FROM favorite_tracks WHERE id = :trackId")
    suspend fun deleteFavorite(trackId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedTrack(entity: SavedTrackEntity)

    @Query(
        """
        SELECT p.id, p.name, p.description, p.createdAt,
               COUNT(pt.track_id) AS trackCount,
               (
                   SELECT st.artworkSmallUrl
                   FROM playlist_tracks pt2
                   INNER JOIN saved_tracks st ON st.id = pt2.track_id
                   WHERE pt2.playlist_id = p.id
                   ORDER BY pt2.position ASC, pt2.addedAt ASC
                   LIMIT 1
               ) AS coverArtworkUrl
        FROM playlists p
        LEFT JOIN playlist_tracks pt ON pt.playlist_id = p.id
        GROUP BY p.id
        ORDER BY p.createdAt DESC
        """
    )
    fun observePlaylistSummaries(): Flow<List<PlaylistSummaryTuple>>

    @Query(
        """
        SELECT st.*
        FROM saved_tracks st
        INNER JOIN playlist_tracks pt ON pt.track_id = st.id
        WHERE pt.playlist_id = :playlistId
        ORDER BY pt.position ASC, pt.addedAt ASC
        """
    )
    fun observeTracksForPlaylist(playlistId: Long): Flow<List<SavedTrackEntity>>

    @Query("SELECT playlist_id FROM playlist_tracks WHERE track_id = :trackId")
    fun observePlaylistIdsContainingTrack(trackId: String): Flow<List<Long>>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlist_id = :playlistId")
    suspend fun getNextPositionForPlaylist(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(entity: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, description = :description WHERE id = :playlistId")
    suspend fun updatePlaylist(playlistId: Long, name: String, description: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistTrack(crossRef: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlist_id = :playlistId AND track_id = :trackId")
    suspend fun deletePlaylistTrack(playlistId: Long, trackId: String)

    // Custom Music Sources
    @Query("SELECT * FROM custom_sources ORDER BY createdAt DESC")
    fun observeCustomSources(): Flow<List<CustomSourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomSource(entity: CustomSourceEntity)

    @Query("UPDATE custom_sources SET isEnabled = :enabled WHERE id = :sourceId")
    suspend fun setCustomSourceEnabled(sourceId: String, enabled: Boolean)

    @Query("DELETE FROM custom_sources WHERE id = :sourceId")
    suspend fun deleteCustomSource(sourceId: String)

    // Local Imported Audio Files
    @Query("SELECT * FROM local_tracks ORDER BY addedAt DESC")
    fun observeLocalTracks(): Flow<List<LocalTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalTracks(entities: List<LocalTrackEntity>)

    @Query("DELETE FROM local_tracks WHERE id = :trackId")
    suspend fun deleteLocalTrack(trackId: String)

    @Query("DELETE FROM local_tracks")
    suspend fun clearLocalTracks()

    // Offline Downloaded Tracks
    @Query("SELECT * FROM downloaded_tracks ORDER BY downloadedAt DESC")
    fun observeDownloads(): Flow<List<DownloadedTrackEntity>>

    @Query("SELECT id FROM downloaded_tracks")
    fun observeDownloadedIds(): Flow<List<String>>

    @Query("SELECT * FROM downloaded_tracks WHERE id = :trackId LIMIT 1")
    suspend fun getDownloadById(trackId: String): DownloadedTrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(entity: DownloadedTrackEntity)

    @Query("DELETE FROM downloaded_tracks WHERE id = :trackId")
    suspend fun deleteDownload(trackId: String)

    @Query("DELETE FROM downloaded_tracks")
    suspend fun clearDownloads()
}
