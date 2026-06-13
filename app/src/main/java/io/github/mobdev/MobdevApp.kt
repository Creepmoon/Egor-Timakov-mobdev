package io.github.mobdev

import android.app.Application
import io.github.mobdev.data.ChatRepository
import io.github.mobdev.data.SessionStorage
import io.github.mobdev.data.local.LocalCacheStorage
import io.github.mobdev.data.local.PendingMessageStorage
import io.github.mobdev.network.NetworkClient
import io.github.mobdev.network.NetworkMonitor

class MobdevApp : Application() {

    lateinit var repository: ChatRepository
        private set

    lateinit var networkMonitor: NetworkMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        val sessionStorage = SessionStorage(this)
        NetworkClient.init(sessionStorage)
        networkMonitor = NetworkMonitor(this)
        repository = ChatRepository(
            api = NetworkClient.api,
            sessionStorage = sessionStorage,
            localCache = LocalCacheStorage(this),
            pendingStorage = PendingMessageStorage(this),
            networkMonitor = networkMonitor,
        )
    }

    companion object {
        fun from(application: Application): MobdevApp = application as MobdevApp
    }
}
