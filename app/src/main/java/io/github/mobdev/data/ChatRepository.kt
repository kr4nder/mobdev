package io.github.mobdev.data

import io.github.mobdev.data.local.ChannelDao
import io.github.mobdev.data.local.ChannelEntity
import io.github.mobdev.data.local.ChatDatabase
import io.github.mobdev.data.local.MessageDao
import io.github.mobdev.data.local.MessageEntity
import io.github.mobdev.data.local.PendingMessageDao
import io.github.mobdev.data.local.PendingMessageEntity
import io.github.mobdev.data.local.mergeMessages
import io.github.mobdev.data.local.toEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * единая точка: Room + сеть.
 * офлайн - читаем из БД; онлайн - синхронизируем и отправляем очередь.
 */
class ChatRepository(
    private val database: ChatDatabase,
    private val networkMonitor: NetworkMonitor,
    private val api: ChatApi = Network.api,
    appScope: CoroutineScope,
) {

    private val channelDao: ChannelDao = database.channelDao()
    private val messageDao: MessageDao = database.messageDao()
    private val pendingDao: PendingMessageDao = database.pendingMessageDao()

    init {
        appScope.launch {
            networkMonitor.isOnline.collect { online ->
                    if (online) {
                        syncPendingMessages()
                        refreshChannelsFromNetwork()
                    }
                }
        }
    }

    fun isOnline(): Boolean = networkMonitor.isCurrentlyOnline()

    fun observeChannelNames(): Flow<List<String>> = channelDao.observeAll()

    // объединяет кэш и очередь без повторов по id
    fun observeMessages(channel: String): Flow<List<io.github.mobdev.data.Message>> =
        combine(
            messageDao.observeByChannel(channel),
            pendingDao.observeByChannel(channel),
        ) { cached, pending ->
            mergeMessages(cached, pending)
        }

    suspend fun refreshChannelsFromNetwork() {
        if (!isOnline()) return
        try {
            val channels = api.getChannels()
            channelDao.insertAll(channels.map { ChannelEntity(it) })
        } catch (_: Exception) {
        }
    }

    suspend fun addChannel(name: String) {
        channelDao.insert(ChannelEntity(name))
    }

    // последние 20 с сервера → Room; true если есть ещё страницы
    suspend fun refreshNewestMessages(channel: String): Boolean {
        if (!isOnline()) return false
        return try {
            val fromNetwork = MessagePaging.fetchNewestPage(api, channel)
            messageDao.upsertAll(fromNetwork.map { it.toEntity(channel) })
            fromNetwork.size >= MessagePaging.PAGE_SIZE
        } catch (_: Exception) {
            false
        }
    }

    // подгрузка старых (только онлайн; офлайн всё уже в observe из Room)
    suspend fun loadOlderMessages(channel: String): Boolean {
        if (!isOnline()) return false
        val current = messageDao.getByChannel(channel)
        val oldestKey = current.minOfOrNull { it.sortKey } ?: return false
        if (oldestKey <= 0L) return false
        return try {
            val older = MessagePaging.fetchOlderPage(api, channel, oldestKey.toString())
            if (older.isEmpty()) return false
            messageDao.upsertAll(older.map { it.toEntity(channel) })
            older.size >= MessagePaging.PAGE_SIZE
        } catch (_: Exception) {
            false
        }
    }

    suspend fun sendMessage(channel: String, username: String, text: String): SendResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || username.isBlank()) return SendResult.Failed("empty")

        if (!isOnline()) {
            queueMessage(channel, username, trimmed)
            return SendResult.Queued
        }

        return try {
            val request = SendMessageRequest(
                from = username,
                to = channel,
                data = SendMessageData(text = TextBody(trimmed)),
            )
            api.sendMessage(request)
            refreshNewestMessages(channel)
            SendResult.Sent
        } catch (_: Exception) {
            queueMessage(channel, username, trimmed)
            SendResult.Queued
        }
    }

    private suspend fun queueMessage(channel: String, username: String, text: String) {
        channelDao.insert(ChannelEntity(channel))
        pendingDao.insert(
            PendingMessageEntity(
                localId = UUID.randomUUID().toString(),
                channel = channel,
                fromUser = username,
                text = text,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun syncPendingMessages() {
        if (!isOnline()) return
        val pending = pendingDao.getAll()
        for (item in pending) {
            try {
                val request = SendMessageRequest(
                    from = item.fromUser,
                    to = item.channel,
                    data = SendMessageData(text = TextBody(item.text)),
                )
                val response = api.sendMessage(request)
                val postId = PostIdParser.parse(response.string())
                pendingDao.delete(item)
                messageDao.upsertAll(
                    listOf(
                        MessageEntity(
                            id = postId,
                            channel = item.channel,
                            fromUser = item.fromUser,
                            toChannel = item.channel,
                            text = item.text,
                            imageLink = null,
                            time = null,
                            sortKey = postId.toLongOrNull() ?: System.currentTimeMillis(),
                        ),
                    ),
                )
                refreshNewestMessages(item.channel)
            } catch (_: Exception) {
                break
            }
        }
    }

    sealed class SendResult {
        data object Sent : SendResult()
        data object Queued : SendResult()
        data class Failed(val reason: String) : SendResult()
    }
}
