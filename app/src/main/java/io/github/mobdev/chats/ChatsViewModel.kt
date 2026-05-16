package io.github.mobdev.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.mobdev.data.Network
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** состояние экрана списка каналов */
data class ChatsUiState(
    val channels: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
)

/**
 * загружает список каналов с сервера (GET /channels).
 * новые каналы, созданные вручную, можно добавить в список локально.
 */
class ChatsViewModel : ViewModel() {

    private val api = Network.api

    private val _state = MutableStateFlow(ChatsUiState())
    val state: StateFlow<ChatsUiState> = _state.asStateFlow()

    /** запрос к серверу только один раз, пока процесс жив (поворот экрана не дублирует) */
    fun loadChannelsIfNeeded() {
        if (_state.value.loaded || _state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val channels = api.getChannels()
                _state.update {
                    it.copy(
                        channels = channels,
                        isLoading = false,
                        loaded = true,
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = e.message,
                    )
                }
            }
        }
    }

    // добавить имя@channel в список до появления на сервере
    fun addLocalChannel(channel: String) {
        _state.update { state ->
            if (channel in state.channels) {
                state
            } else {
                state.copy(channels = state.channels + channel)
            }
        }
    }
}
