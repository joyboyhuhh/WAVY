package com.akshay.wavy.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.RoomDatabase
import com.akshay.wavy.domain.Song
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val songId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String?,
    val durationMs: Long,
    val trackNumber: Int,
    val albumId: Long,
    val contentUri: String,
    val dateAddedSeconds: Long,
    val mimeType: String?,
    val sizeBytes: Long,
    val folderPath: String,
    val artworkUri: String?,
    val favoritedAt: Long,
) {
    fun toSong() = Song(songId, title, artist, album, albumArtist, durationMs, trackNumber, albumId,
        contentUri, dateAddedSeconds, mimeType, sizeBytes, folderPath, artworkUri)

    companion object {
        fun from(song: Song, now: Long) = FavoriteEntity(
            song.id, song.title, song.artist, song.album, song.albumArtist, song.durationMs,
            song.trackNumber, song.albumId, song.contentUri, song.dateAddedSeconds, song.mimeType,
            song.sizeBytes, song.folderPath, song.artworkUri, now,
        )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "position"],
    indices = [Index("songId")],
    foreignKeys = [ForeignKey(
        entity = PlaylistEntity::class,
        parentColumns = ["id"],
        childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class PlaylistTrackEntity(
    val playlistId: String,
    val position: Int,
    val songId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val contentUri: String,
    val durationMs: Long,
    val artworkUri: String?,
)

@Entity(tableName = "play_history")
data class PlayedTrackEntity(
    @PrimaryKey val songId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val contentUri: String,
    val durationMs: Long,
    val artworkUri: String?,
    val playedAt: Long,
)

data class PlaylistWithTracks(
    @androidx.room.Embedded val playlist: PlaylistEntity,
    @Relation(parentColumn = "id", entityColumn = "playlistId") val tracks: List<PlaylistTrackEntity>,
)

@Dao
interface MusicDao {
    @Query("SELECT * FROM favorites ORDER BY favoritedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE songId = :songId)")
    fun observeFavorite(songId: Long): Flow<Boolean>

    @Upsert
    suspend fun saveFavorite(song: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE songId = :songId")
    suspend fun removeFavorite(songId: Long)

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun playlist(id: String): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun createPlaylist(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: String, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: String)

    @Transaction
    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observePlaylist(id: String): Flow<PlaylistWithTracks?>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :id ORDER BY position ASC")
    fun observePlaylistTracks(id: String): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :id ORDER BY position ASC")
    suspend fun playlistTracks(id: String): List<PlaylistTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTracks(tracks: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id AND songId = :songId")
    suspend fun removePlaylistSong(id: String, songId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id")
    suspend fun clearPlaylistTracks(id: String)

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT 20")
    fun observeRecentlyPlayed(): Flow<List<PlayedTrackEntity>>

    @Upsert
    suspend fun recordPlay(track: PlayedTrackEntity)

    @Transaction
    suspend fun replacePlaylistTracks(id: String, tracks: List<PlaylistTrackEntity>) {
        clearPlaylistTracks(id)
        insertPlaylistTracks(tracks.mapIndexed { index, track -> track.copy(playlistId = id, position = index) })
    }
}

@Database(entities = [FavoriteEntity::class, PlaylistEntity::class, PlaylistTrackEntity::class, PlayedTrackEntity::class], version = 1, exportSchema = true)
abstract class LocalMusicDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao
}

class LocalMusicRepository(private val dao: MusicDao) {
    fun observeFavorites() = dao.observeFavorites()
    fun observeRecentlyPlayed() = dao.observeRecentlyPlayed()
    suspend fun recordPlay(song: Song, now: Long = System.currentTimeMillis()) = dao.recordPlay(
        PlayedTrackEntity(song.id, song.title, song.artist, song.album, song.contentUri, song.durationMs, song.artworkUri, now),
    )
    fun observeIsFavorite(songId: Long) = dao.observeFavorite(songId)
    suspend fun setFavorite(song: Song, favorite: Boolean) {
        if (favorite) dao.saveFavorite(FavoriteEntity.from(song, System.currentTimeMillis()))
        else dao.removeFavorite(song.id)
    }
    fun observePlaylists() = dao.observePlaylists()
    fun observePlaylist(id: String) = dao.observePlaylistTracks(id)
    suspend fun createPlaylist(name: String, id: String, now: Long = System.currentTimeMillis()) {
        require(name.isNotBlank()) { "Playlist name cannot be blank" }
        dao.createPlaylist(PlaylistEntity(id, name.trim(), now))
    }
    suspend fun renamePlaylist(id: String, name: String) {
        require(name.isNotBlank()) { "Playlist name cannot be blank" }
        dao.renamePlaylist(id, name.trim())
    }
    suspend fun deletePlaylist(id: String) = dao.deletePlaylist(id)
    suspend fun addToPlaylist(id: String, song: Song) {
        val current = dao.playlistTracks(id)
        if (current.any { it.songId == song.id }) return
        dao.insertPlaylistTracks(current + PlaylistTrackEntity(
            playlistId = id, position = current.size, songId = song.id, title = song.title,
            artist = song.artist, album = song.album, contentUri = song.contentUri,
            durationMs = song.durationMs, artworkUri = song.artworkUri,
        ))
    }
    suspend fun removeFromPlaylist(id: String, songId: Long) {
        val current = dao.playlistTracks(id).filterNot { it.songId == songId }
        dao.replacePlaylistTracks(id, current)
    }
    suspend fun reorderPlaylist(id: String, orderedTracks: List<PlaylistTrackEntity>) = dao.replacePlaylistTracks(id, orderedTracks)
}

fun movePlaylistTrack(tracks: List<PlaylistTrackEntity>, fromIndex: Int, toIndex: Int): List<PlaylistTrackEntity> {
    if (fromIndex !in tracks.indices || toIndex !in tracks.indices) return tracks
    val reordered = tracks.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
    return reordered.mapIndexed { index, item -> item.copy(position = index) }
}
