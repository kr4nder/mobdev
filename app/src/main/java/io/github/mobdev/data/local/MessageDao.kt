package io.github.mobdev.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {

    @Query("SELECT * FROM messages WHERE channel = :channel ORDER BY sortKey ASC")
    fun observeByChannel(channel: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE channel = :channel ORDER BY sortKey ASC")
    suspend fun getByChannel(channel: String): List<MessageEntity>

    @Query(
        """
        SELECT * FROM messages
        WHERE channel = :channel AND sortKey < :beforeSortKey
        ORDER BY sortKey DESC
        LIMIT :limit
        """,
    )
    suspend fun getOlderThan(channel: String, beforeSortKey: Long, limit: Int): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(messages: List<MessageEntity>)
}
