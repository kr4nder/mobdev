package io.github.mobdev.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.mobdev.data.MessagePaging
import io.github.mobdev.data.Network
import io.github.mobdev.data.SendMessageData
import io.github.mobdev.data.SendMessageRequest
import io.github.mobdev.data.TextBody
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MessagesUiState(
    val messages: List<io.github.mobdev.data.Message> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: String? = null,
)

sealed class SendMessageEvent {
    data object Success : SendMessageEvent()
    data class Failed(val message: String) : SendMessageEvent()
}

/**
 * сообщения одного канала: загрузка, пагинация вверх, отправка.
 * кэш в памяти до закрытия процесса; после перезапуска — снова GET с сервера.
 */
class MessagesViewModel : ViewModel() {

    private val api = Network.api
    private val cache = mutableMapOf<String, MessagesUiState>()

    private val _state = MutableStateFlow(MessagesUiState())
    val state: StateFlow<MessagesUiState> = _state.asStateFlow()

    private val _sendEvents = MutableSharedFlow<SendMessageEvent>(extraBufferCapacity = 1)
    val sendEvents: SharedFlow<SendMessageEvent> = _sendEvents.asSharedFlow()

    private var currentChannel: String? = null

    // при открытии чата: взять из кэша или загрузить с сервера
    fun bindChannel(channel: String) {
        if (currentChannel == channel) return
        currentChannel = channel
        val cached = cache[channel]
        if (cached != null) {
            _state.value = cached
        } else {
            _state.value = MessagesUiState()
            loadInitial(channel)
        }
    }

    /** последние 20 сообщений с сервера (не самые старые в канале) */
    fun loadInitial(channel: String) {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                applyNewestPage(channel)
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun loadOlder(channel: String) {
        val current = _state.value
        if (current.isLoadingMore || !current.hasMore || current.messages.isEmpty()) return
        val oldestId = current.messages.minByOrNull { it.id.toLongOrNull() ?: Long.MAX_VALUE }?.id
            ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            try {
                val older = MessagePaging.fetchOlderPage(api, channel, oldestId)
                val merged = (older + current.messages)
                    .distinctBy { it.id }
                    .sortedBy { it.id.toLongOrNull() ?: 0L }
                val newState = current.copy(
                    messages = merged,
                    isLoadingMore = false,
                    hasMore = older.size >= MessagePaging.PAGE_SIZE,
                )
                _state.value = newState
                cache[channel] = newState
            } catch (e: Exception) {
                _state.update { it.copy(isLoadingMore = false, error = e.message) }
            }
        }
    }

    // POST /messages, затем перечитать последние сообщения с сервера
    fun sendMessage(channel: String, username: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || username.isBlank()) return
        viewModelScope.launch {
            try {
                val request = SendMessageRequest(
                    from = username,
                    to = channel,
                    data = SendMessageData(text = TextBody(trimmed)),
                )
                api.sendMessage(request)
                applyNewestPage(channel)
                _sendEvents.emit(SendMessageEvent.Success)
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
                _sendEvents.emit(
                    SendMessageEvent.Failed(e.message ?: "Send failed"),
                )
            }
        }
    }

    // обновляет список в state и в кэше по каналу
    private suspend fun applyNewestPage(channel: String) {
        val list = MessagePaging.fetchNewestPage(api, channel)
        val newState = MessagesUiState(
            messages = list,
            isLoading = false,
            hasMore = list.size >= MessagePaging.PAGE_SIZE,
            error = null,
        )
        _state.value = newState
        cache[channel] = newState
    }

    companion object {
        const val PAGE_SIZE = MessagePaging.PAGE_SIZE
    }
}
