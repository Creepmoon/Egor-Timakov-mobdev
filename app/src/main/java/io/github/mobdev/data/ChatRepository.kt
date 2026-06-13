package io.github.mobdev.data

import io.github.mobdev.data.local.LocalCacheStorage
import io.github.mobdev.data.local.PendingMessage
import io.github.mobdev.data.local.PendingMessageStorage
import io.github.mobdev.data.model.LoginRequest
import io.github.mobdev.data.model.Message
import io.github.mobdev.data.model.MessageData
import io.github.mobdev.data.model.SendMessageRequest
import io.github.mobdev.data.model.TextContent
import io.github.mobdev.network.ChatApi
import io.github.mobdev.network.NetworkMonitor
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID

class ChatRepository(
    private val api: ChatApi,
    private val sessionStorage: SessionStorage,
    private val localCache: LocalCacheStorage,
    private val pendingStorage: PendingMessageStorage,
    private val networkMonitor: NetworkMonitor,
) {

    suspend fun login(username: String, password: String): Result<Unit> {
        return try {
            val responseBody = api.login(LoginRequest(username, password))
            val token = responseBody.string().trim()
            if (token.isBlank()) {
                Result.failure(IOException("Empty token"))
            } else {
                sessionStorage.saveCredentials(username, password)
                sessionStorage.saveToken(token)
                Result.success(Unit)
            }
        } catch (exception: HttpException) {
            if (exception.code() == 401) {
                Result.failure(InvalidCredentialsException())
            } else {
                Result.failure(exception)
            }
        } catch (exception: IOException) {
            Result.failure(exception)
        }
    }

    suspend fun loginWithSavedCredentials(): Result<Unit> {
        val username = sessionStorage.getUsername()
        val password = sessionStorage.getPassword()
        if (username.isNullOrBlank() || password.isNullOrBlank()) {
            return Result.failure(IOException("No saved credentials"))
        }
        return login(username, password)
    }

    suspend fun logout() {
        try {
            if (networkMonitor.isCurrentlyOnline()) {
                api.logout()
            }
        } catch (_: Exception) {
            // logout always succeeds on server; ignore network errors
        } finally {
            sessionStorage.clearSession()
        }
    }

    fun getCachedChannels(): List<String> = localCache.getChannels()

    fun getCachedMessages(channel: String): List<Message> =
        mergeWithPending(localCache.getMessages(channel), channel)

    suspend fun getChannels(): Result<List<String>> {
        if (!networkMonitor.isCurrentlyOnline()) {
            val cached = localCache.getChannels()
            return if (cached.isNotEmpty()) {
                Result.success(cached)
            } else {
                Result.failure(IOException("Offline and no cached channels"))
            }
        }
        return try {
            val channels = api.getChannels()
            localCache.saveChannels(channels)
            Result.success(channels)
        } catch (exception: Exception) {
            val cached = localCache.getChannels()
            if (cached.isNotEmpty()) {
                Result.success(cached)
            } else {
                Result.failure(exception)
            }
        }
    }

    suspend fun getMessages(
        channel: String,
        lastKnownId: String,
        reverse: Boolean,
    ): Result<List<Message>> {
        if (!networkMonitor.isCurrentlyOnline()) {
            val cached = getCachedMessagesForPagination(channel, lastKnownId, reverse)
            return if (cached.isNotEmpty() || localCache.getMessages(channel).isNotEmpty()) {
                Result.success(cached)
            } else {
                Result.failure(IOException("Offline and no cached messages"))
            }
        }
        return try {
            val remote = api.getChannelMessages(
                channel = channel,
                limit = PAGE_SIZE,
                lastKnownId = lastKnownId,
                reverse = reverse,
            )
            val merged = if (reverse && lastKnownId == INITIAL_LAST_KNOWN_ID) {
                mergeAndCache(channel, remote, replaceAll = true)
            } else {
                mergeAndCache(channel, remote, replaceAll = false)
            }
            Result.success(merged)
        } catch (exception: Exception) {
            val cached = getCachedMessagesForPagination(channel, lastKnownId, reverse)
            if (cached.isNotEmpty() || localCache.getMessages(channel).isNotEmpty()) {
                Result.success(cached)
            } else {
                Result.failure(exception)
            }
        }
    }

    suspend fun sendTextMessage(channel: String, text: String): Result<Unit> {
        val username = sessionStorage.getUsername()
            ?: return Result.failure(IllegalStateException("Not logged in"))
        val trimmed = text.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Empty message"))
        }
        if (!networkMonitor.isCurrentlyOnline()) {
            pendingStorage.add(
                PendingMessage(
                    localId = "${PendingMessageStorage.PENDING_ID_PREFIX}${UUID.randomUUID()}",
                    channel = channel,
                    text = trimmed,
                    from = username,
                    createdAt = System.currentTimeMillis(),
                ),
            )
            return Result.success(Unit)
        }
        return try {
            api.sendMessage(
                SendMessageRequest(
                    from = username,
                    to = channel,
                    data = MessageData(Text = TextContent(trimmed), Image = null),
                ),
            )
            Result.success(Unit)
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    suspend fun flushPendingMessages() {
        if (!networkMonitor.isCurrentlyOnline()) {
            return
        }
        val username = sessionStorage.getUsername() ?: return
        for (message in pendingStorage.getAll()) {
            try {
                api.sendMessage(
                    SendMessageRequest(
                        from = username,
                        to = message.channel,
                        data = MessageData(Text = TextContent(message.text), Image = null),
                    ),
                )
                pendingStorage.remove(message.localId)
            } catch (_: Exception) {
                break
            }
        }
    }

    fun getUsername(): String? = sessionStorage.getUsername()

    fun hasSavedCredentials(): Boolean = sessionStorage.hasSavedCredentials()

    fun isOnline(): Boolean = networkMonitor.isCurrentlyOnline()

    private fun mergeAndCache(
        channel: String,
        remote: List<Message>,
        replaceAll: Boolean,
    ): List<Message> {
        val existing = if (replaceAll) emptyList() else localCache.getMessages(channel)
        val merged = (existing + remote)
            .distinctBy { it.id }
            .sortedBy { sortKey(it) }
        localCache.saveMessages(channel, merged)
        return mergeWithPending(merged, channel)
    }

    private fun mergeWithPending(cached: List<Message>, channel: String): List<Message> {
        val pending = pendingStorage.getForChannel(channel).map { it.toMessage() }
        return (cached + pending)
            .distinctBy { it.id }
            .sortedBy { sortKey(it) }
    }

    private fun getCachedMessagesForPagination(
        channel: String,
        lastKnownId: String,
        reverse: Boolean,
    ): List<Message> {
        val all = mergeWithPending(localCache.getMessages(channel), channel)
        if (lastKnownId == INITIAL_LAST_KNOWN_ID && reverse) {
            return all.takeLast(PAGE_SIZE)
        }
        val pivot = lastKnownId.toLongOrNull() ?: return emptyList()
        return if (reverse) {
            all.filter { (it.id.toLongOrNull() ?: Long.MAX_VALUE) < pivot }.takeLast(PAGE_SIZE)
        } else {
            all.filter { (it.id.toLongOrNull() ?: 0L) > pivot }.take(PAGE_SIZE)
        }
    }

    private fun sortKey(message: Message): Long =
        message.time?.toLongOrNull() ?: message.id.toLongOrNull() ?: 0L

    companion object {
        const val PAGE_SIZE = 20
        const val INITIAL_LAST_KNOWN_ID = "999999999999999"
    }
}

class InvalidCredentialsException : IOException()
