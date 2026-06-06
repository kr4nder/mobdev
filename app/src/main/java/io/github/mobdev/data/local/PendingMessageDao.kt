package io.github.mobdev.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingMessageDao {

    @Query("SELECT * FROM pending_messages WHERE channel = :channel ORDER BY createdAt ASC")
    fun observeByChannel(channel: String): Flow<List<PendingMessageEntity>>

    @Query("SELECT * FROM pending_messages ORDER BY createdAt ASC")
    suspend fun getAll(): List<PendingMessageEntity>

    @Insert
    suspend fun insert(pending: PendingMessageEntity)

    @Delete
    suspend fun delete(pending: PendingMessageEntity)
}
