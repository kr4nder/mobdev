package io.github.mobdev

import android.app.Application
import io.github.mobdev.data.ChatRepository
import io.github.mobdev.data.NetworkMonitor
import io.github.mobdev.data.local.ChatDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class ChatApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob())

    lateinit var repository: ChatRepository
        private set

    lateinit var networkMonitor: NetworkMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        val db = ChatDatabase.create(this)
        networkMonitor = NetworkMonitor(this)
        repository = ChatRepository(db, networkMonitor, appScope = appScope)
    }
}
