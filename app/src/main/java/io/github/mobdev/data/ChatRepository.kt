package io.github.mobdev.data

import io.github.mobdev.data.model.LoginRequest
import io.github.mobdev.data.model.Message
import io.github.mobdev.data.model.MessageData
import io.github.mobdev.data.model.SendMessageRequest
import io.github.mobdev.data.model.TextContent
import io.github.mobdev.network.ChatApi
import retrofit2.HttpException
import java.io.IOException

class ChatRepository(
    private val api: ChatApi,
    private val sessionStorage: SessionStorage,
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
            api.logout()
        } catch (_: Exception) {
            // logout always succeeds on server; ignore network errors
        } finally {
            sessionStorage.clearSession()
        }
    }

    suspend fun getChannels(): Result<List<String>> = runCatching {
        api.getChannels()
    }

    suspend fun getMessages(
        channel: String,
        lastKnownId: String,
        reverse: Boolean,
    ): Result<List<Message>> = runCatching {
        api.getChannelMessages(
            channel = channel,
            limit = PAGE_SIZE,
            lastKnownId = lastKnownId,
            reverse = reverse,
        )
    }

    suspend fun sendTextMessage(channel: String, text: String): Result<Unit> {
        val username = sessionStorage.getUsername()
            ?: return Result.failure(IllegalStateException("Not logged in"))
        return runCatching {
            api.sendMessage(
                SendMessageRequest(
                    from = username,
                    to = channel,
                    data = MessageData(Text = TextContent(text), Image = null),
                ),
            )
        }
    }

    fun getUsername(): String? = sessionStorage.getUsername()

    fun hasSavedCredentials(): Boolean = sessionStorage.hasSavedCredentials()

    companion object {
        const val PAGE_SIZE = 20
    }
}

class InvalidCredentialsException : IOException()
