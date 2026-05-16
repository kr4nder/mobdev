package io.github.mobdev.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * токен после логина хранится в памяти (не в DataStore).
 * [AuthInterceptor] читает его для заголовков; при 401 — [notifyUnauthorized].
 */
object TokenHolder {
    @Volatile
    var token: String? = null

    private val _unauthorized = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val unauthorized: SharedFlow<Unit> = _unauthorized.asSharedFlow()

    // обнуляет токен при выходе или 401
    fun clearToken() {
        token = null
    }

    // вызывается из UnauthorizedInterceptor
    fun notifyUnauthorized() {
        clearToken()
        _unauthorized.tryEmit(Unit)
    }
}
