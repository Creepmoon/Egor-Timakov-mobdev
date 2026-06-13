package io.github.mobdev.data.local

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.github.mobdev.data.model.Message
import io.github.mobdev.data.model.MessageData
import io.github.mobdev.data.model.TextContent

data class PendingMessage(
    val localId: String,
    val channel: String,
    val text: String,
    val from: String,
    val createdAt: Long,
) {
    fun toMessage(): Message = Message(
        id = localId,
        from = from,
        to = channel,
        data = MessageData(Text = TextContent(text), Image = null),
        time = createdAt.toString(),
    )
}

class PendingMessageStorage(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getAll(): List<PendingMessage> = readAll()

    fun getForChannel(channel: String): List<PendingMessage> =
        readAll().filter { it.channel == channel }

    fun add(message: PendingMessage) {
        val updated = readAll() + message
        saveAll(updated)
    }

    fun remove(localId: String) {
        saveAll(readAll().filter { it.localId != localId })
    }

    private fun readAll(): List<PendingMessage> {
        val json = prefs.getString(KEY_PENDING, null) ?: return emptyList()
        val type = object : TypeToken<List<PendingMessage>>() {}.type
        return gson.fromJson(json, type)
    }

    private fun saveAll(messages: List<PendingMessage>) {
        prefs.edit().putString(KEY_PENDING, gson.toJson(messages)).apply()
    }

    companion object {
        private const val PREFS_NAME = "chat_pending_messages"
        private const val KEY_PENDING = "pending"
        const val PENDING_ID_PREFIX = "pending-"
    }
}
