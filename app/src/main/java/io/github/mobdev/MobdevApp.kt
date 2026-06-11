package io.github.mobdev

import android.app.Application
import io.github.mobdev.data.SessionStorage
import io.github.mobdev.network.NetworkClient

class MobdevApp : Application() {

    override fun onCreate() {
        super.onCreate()
        NetworkClient.init(SessionStorage(this))
    }
}
