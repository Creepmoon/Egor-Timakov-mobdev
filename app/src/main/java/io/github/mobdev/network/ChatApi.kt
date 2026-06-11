package io.github.mobdev.network

import io.github.mobdev.data.model.LoginRequest
import io.github.mobdev.data.model.Message
import io.github.mobdev.data.model.SendMessageRequest
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ChatApi {

    @POST("login")
    suspend fun login(@Body request: LoginRequest): ResponseBody

    @GET("channels")
    suspend fun getChannels(): List<String>

    @GET("channel/{name}")
    suspend fun getChannelMessages(
        @Path("name") channel: String,
        @Query("limit") limit: Int,
        @Query("lastKnownId") lastKnownId: String,
        @Query("reverse") reverse: Boolean,
    ): List<Message>

    @POST("messages")
    suspend fun sendMessage(@Body message: SendMessageRequest): ResponseBody

    @POST("logout")
    suspend fun logout(): ResponseBody
}
