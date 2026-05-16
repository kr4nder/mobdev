package io.github.mobdev.session

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.mobdev.data.LoginRequest
import io.github.mobdev.data.Network
import io.github.mobdev.data.TokenHolder
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

/** общее состояние «сессии» на всё приложение (activity-scoped) */
data class SessionState(
    val username: String? = null,
    val isLoggedIn: Boolean = false,
    val selectedChannel: String? = null,
    val fullscreenImagePath: String? = null,
    val isLoading: Boolean = false,
)

/** одноразовые события для навигации и диалогов */
sealed class SessionEvent {
    data object NavigateToChats : SessionEvent()
    data object NavigateToLogin : SessionEvent()
    data object ShowInvalidCredentials : SessionEvent()
    data class ShowError(val message: String) : SessionEvent()
}

/**
 * вход, выход, выбранный канал, открытая картинка.
 * переживает поворот экрана; selectedChannel и картинка — ещё и в SavedStateHandle.
 */
class SessionViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {

    private val credentialsStore = CredentialsStore(application)
    private val api = Network.api

    private val _state = MutableStateFlow(
        SessionState(
            selectedChannel = savedStateHandle.get<String>(KEY_CHANNEL),
            fullscreenImagePath = savedStateHandle.get<String>(KEY_IMAGE),
        ),
    )
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<SessionEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<SessionEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            TokenHolder.unauthorized.collect {
                onUnauthorized()
            }
        }
    }

    /** если логин/пароль уже сохранены — входим без показа экрана */
    fun tryAutoLogin() {
        if (_state.value.isLoggedIn || _state.value.isLoading) return
        viewModelScope.launch {
            val creds = credentialsStore.credentials.first() ?: return@launch
            loginInternal(creds.username, creds.password, saveCredentials = false, skipUiOnSuccess = true)
        }
    }

    // вход по кнопке на экране логина, сохраняет пароль в DataStore
    fun login(username: String, password: String) {
        viewModelScope.launch {
            loginInternal(username, password, saveCredentials = true, skipUiOnSuccess = false)
        }
    }

    // POST /login, кладёт токен в TokenHolder
    private suspend fun loginInternal(
        username: String,
        password: String,
        saveCredentials: Boolean,
        skipUiOnSuccess: Boolean,
    ) {
        _state.update { it.copy(isLoading = true) }
        try {
            val token = api.login(LoginRequest(username.trim(), password)).trim()
                .removePrefix("token:").trim()
                .trim('"', '\'')
            TokenHolder.token = token
            if (saveCredentials) {
                credentialsStore.save(username.trim(), password)
            }
            _state.update {
                it.copy(
                    username = username.trim(),
                    isLoggedIn = true,
                    isLoading = false,
                )
            }
            _events.emit(SessionEvent.NavigateToChats)
        } catch (e: HttpException) {
            _state.update { it.copy(isLoading = false) }
            if (e.code() == 401) {
                _events.emit(SessionEvent.ShowInvalidCredentials)
            } else {
                _events.emit(SessionEvent.ShowError(e.message() ?: "Error"))
            }
        } catch (e: Exception) {
            _state.update { it.copy(isLoading = false) }
            _events.emit(SessionEvent.ShowError(e.message ?: "Error"))
        }
    }

    /** выход: токен забываем, логин/пароль в DataStore остаются */
    fun logout() {
        viewModelScope.launch {
            try {
                api.logout()
            } catch (_: Exception) {
            }
            TokenHolder.clearToken()
            _state.update {
                it.copy(
                    isLoggedIn = false,
                    selectedChannel = null,
                    fullscreenImagePath = null,
                )
            }
            persistNavigation()
            _events.emit(SessionEvent.NavigateToLogin)
        }
    }

    // запоминает, какой канал открыт (для ландшафта и поворота)
    fun selectChannel(channel: String) {
        _state.update { it.copy(selectedChannel = channel) }
        persistNavigation()
    }

    // сбрасывает выбранный канал (кнопка «назад» в ландшафте)
    fun clearSelectedChannel() {
        _state.update { it.copy(selectedChannel = null) }
        persistNavigation()
    }

    // путь картинки для полноэкранного просмотра
    fun openImage(path: String) {
        _state.update { it.copy(fullscreenImagePath = path) }
        persistNavigation()
    }

    // закрыть полноэкранную картинку
    fun closeImage() {
        _state.update { it.copy(fullscreenImagePath = null) }
        persistNavigation()
    }

    // сработало при 401 — нужен повторный вход
    private fun onUnauthorized() {
        _state.update { it.copy(isLoggedIn = false) }
        viewModelScope.launch {
            _events.emit(SessionEvent.NavigateToLogin)
        }
    }

    // пишет канал и картинку в SavedStateHandle (переживут поворот)
    private fun persistNavigation() {
        val s = _state.value
        savedStateHandle[KEY_CHANNEL] = s.selectedChannel
        savedStateHandle[KEY_IMAGE] = s.fullscreenImagePath
    }

    // читает логин/пароль для автозаполнения полей
    suspend fun getStoredCredentials(): StoredCredentials? =
        credentialsStore.credentials.first()

    companion object {
        private const val KEY_CHANNEL = "selected_channel"
        private const val KEY_IMAGE = "image_path"
    }
}
