package io.github.mobdev.chats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.mobdev.ChatApplication
import io.github.mobdev.data.ChatRepository
import io.github.mobdev.data.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatsUiState(
    val channels: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val isOffline: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
)

class ChatsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ChatRepository =
        (application as ChatApplication).repository
    private val networkMonitor: NetworkMonitor =
        (application as ChatApplication).networkMonitor

    private val _state = MutableStateFlow(ChatsUiState())
    val state: StateFlow<ChatsUiState> = _state.asStateFlow()

    private var networkStarted = false
    private var refreshStarted = false

    init {
        viewModelScope.launch {
            repository.observeChannelNames().collect { names ->
                _state.update {
                    it.copy(
                        channels = names,
                        loaded = names.isNotEmpty() || it.loaded,
                    )
                }
            }
        }
    }

    fun loadChannelsIfNeeded() {
        if (refreshStarted) return
        refreshStarted = true
        observeNetwork()
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            repository.refreshChannelsFromNetwork()
            _state.update {
                it.copy(
                    isLoading = false,
                    isOffline = !repository.isOnline(),
                    loaded = true,
                )
            }
        }
    }

    private fun observeNetwork() {
        if (networkStarted) return
        networkStarted = true
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _state.update { it.copy(isOffline = !online) }
                if (online) {
                    repository.refreshChannelsFromNetwork()
                }
            }
        }
    }

    fun addLocalChannel(channel: String) {
        viewModelScope.launch {
            repository.addChannel(channel)
        }
    }
}
