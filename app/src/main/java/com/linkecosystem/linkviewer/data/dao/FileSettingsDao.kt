package com.linkecosystem.linkviewer.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.linkecosystem.linkviewer.data.model.FileSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface FileSettingsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: FileSettings)

    @Query("SELECT * FROM file_settings WHERE document_id = :documentId")
    suspend fun get(documentId: Long): FileSettings?

    @Query("SELECT * FROM file_settings WHERE document_id = :documentId")
    fun observe(documentId: Long): Flow<FileSettings?>

    /**
     * Removes any overrides for a file, falling back to global defaults.
     * The row itself is kept so last-read-page tracking continues to work.
     */
    @Query("UPDATE file_settings SET zoom_level = NULL, reading_mode_override = NULL, color_mode_override = NULL WHERE document_id = :documentId")
    suspend fun resetOverrides(documentId: Long)

    @Query("DELETE FROM file_settings")
    suspend fun deleteAll()
}
