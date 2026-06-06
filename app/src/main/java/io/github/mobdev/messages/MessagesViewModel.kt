package io.github.mobdev.messages

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.mobdev.ChatApplication
import io.github.mobdev.data.ChatRepository
import io.github.mobdev.data.Message
import io.github.mobdev.data.NetworkMonitor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MessagesUiState(
    val messages: List<Message> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val isOffline: Boolean = false,
    val error: String? = null,
)

sealed class SendMessageEvent {
    data object Success : SendMessageEvent()
    data object Queued : SendMessageEvent()
    data class Failed(val message: String) : SendMessageEvent()
}

/**
 * сообщения канала: Room (офлайн) + синхронизация при появлении сети.
 */
class MessagesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ChatRepository =
        (application as ChatApplication).repository
    private val networkMonitor: NetworkMonitor =
        (application as ChatApplication).networkMonitor

    private val _state = MutableStateFlow(MessagesUiState())
    val state: StateFlow<MessagesUiState> = _state.asStateFlow()

    private val _sendEvents = MutableSharedFlow<SendMessageEvent>(extraBufferCapacity = 1)
    val sendEvents: SharedFlow<SendMessageEvent> = _sendEvents.asSharedFlow()

    private var currentChannel: String? = null
    private var observeJob: Job? = null
    private var networkJob: Job? = null

    fun bindChannel(channel: String) {
        if (currentChannel == channel && observeJob?.isActive == true) return
        currentChannel = channel
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repository.observeMessages(channel).collect { messages ->
                _state.update { it.copy(messages = messages) }
            }
        }
        startNetworkObserver()
        loadInitial(channel)
    }

    private fun startNetworkObserver() {
        networkJob?.cancel()
        networkJob = viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _state.update { it.copy(isOffline = !online) }
                val ch = currentChannel ?: return@collect
                if (online) {
                    refreshFromNetwork(ch)
                }
            }
        }
    }

    fun loadInitial(channel: String) {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, isOffline = !repository.isOnline()) }
            val hasMore = if (repository.isOnline()) {
                repository.refreshNewestMessages(channel)
            } else {
                false
            }
            _state.update {
                it.copy(
                    isLoading = false,
                    hasMore = hasMore,
                    isOffline = !repository.isOnline(),
                )
            }
        }
    }

    fun loadOlder(channel: String) {
        val current = _state.value
        if (current.isLoadingMore || !current.hasMore) return
        viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            val hasMore = repository.loadOlderMessages(channel)
            _state.update {
                it.copy(
                    isLoadingMore = false,
                    hasMore = hasMore,
                    isOffline = !repository.isOnline(),
                )
            }
        }
    }

    fun sendMessage(channel: String, username: String, text: String) {
        viewModelScope.launch {
            when (val result = repository.sendMessage(channel, username, text)) {
                ChatRepository.SendResult.Sent -> _sendEvents.emit(SendMessageEvent.Success)
                ChatRepository.SendResult.Queued -> _sendEvents.emit(SendMessageEvent.Queued)
                is ChatRepository.SendResult.Failed -> _sendEvents.emit(
                    SendMessageEvent.Failed(result.reason),
                )
            }
        }
    }

    private suspend fun refreshFromNetwork(channel: String) {
        val hasMore = repository.refreshNewestMessages(channel)
        _state.update { it.copy(hasMore = hasMore, isOffline = false) }
    }
}
