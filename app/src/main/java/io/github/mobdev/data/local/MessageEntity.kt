package io.github.mobdev.data.local

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "messages",
    primaryKeys = ["id", "channel"],
    indices = [Index("channel"), Index("sortKey")],
)
data class MessageEntity(
    val id: String,
    val channel: String,
    val fromUser: String,
    val toChannel: String?,
    val text: String?,
    val imageLink: String?,
    val time: String?,
    val sortKey: Long,
)
