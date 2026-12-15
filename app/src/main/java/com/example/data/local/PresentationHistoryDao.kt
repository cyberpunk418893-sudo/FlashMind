package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PresentationHistoryDao {

    @Query("SELECT * FROM presentation_history WHERE userId = :userId ORDER BY updatedAtMillis DESC, createdAtMillis DESC")
    fun observeHistoryByUser(userId: String): Flow<List<PresentationHistoryEntity>>

    @Query("SELECT * FROM presentation_history WHERE deckId = :deckId LIMIT 1")
    suspend fun getByDeckId(deckId: String): PresentationHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entry: PresentationHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(entries: List<PresentationHistoryEntity>)

    @Query("UPDATE presentation_history SET lastExportFormat = :format, lastExportedAtMillis = :exportedAtMillis WHERE deckId = :deckId")
    suspend fun markExported(deckId: String, format: String, exportedAtMillis: Long)

    @Query("DELETE FROM presentation_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM presentation_history WHERE userId = :userId")
    suspend fun clearByUser(userId: String)
}
