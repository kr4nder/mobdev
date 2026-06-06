package io.github.mobdev.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** исходящее сообщение, ещё не доставленное на сервер */
@Entity(tableName = "pending_messages")
data class PendingMessageEntity(
    @PrimaryKey val localId: String,
    val channel: String,
    val fromUser: String,
    val text: String,
    val createdAt: Long,
)
