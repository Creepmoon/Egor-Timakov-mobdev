package io.github.mobdev.data.local

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.github.mobdev.data.model.Message

class LocalCacheStorage(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveChannels(channels: List<String>) {
        prefs.edit().putString(KEY_CHANNELS, gson.toJson(channels)).apply()
    }

    fun getChannels(): List<String> {
        val json = prefs.getString(KEY_CHANNELS, null) ?: return emptyList()
        val type = object : TypeToken<List<String>>() {}.type
        return gson.fromJson(json, type)
    }

    fun saveMessages(channel: String, messages: List<Message>) {
        prefs.edit().putString(channelKey(channel), gson.toJson(messages)).apply()
    }

    fun getMessages(channel: String): List<Message> {
        val json = prefs.getString(channelKey(channel), null) ?: return emptyList()
        val type = object : TypeToken<List<Message>>() {}.type
        return gson.fromJson(json, type)
    }

    private fun channelKey(channel: String): String = "$KEY_MESSAGES_PREFIX$channel"

    companion object {
        private const val PREFS_NAME = "chat_local_cache"
        private const val KEY_CHANNELS = "channels"
        private const val KEY_MESSAGES_PREFIX = "messages_"
    }
}
