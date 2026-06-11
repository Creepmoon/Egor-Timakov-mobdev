package io.github.mobdev.network

import com.google.gson.GsonBuilder
import io.github.mobdev.data.SessionStorage
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object NetworkClient {

    const val BASE_URL = "https://faerytea.name/"

    val unauthorizedHandler: UnauthorizedHandler = UnauthorizedHandler()

    private lateinit var sessionStorage: SessionStorage

    private val gson = GsonBuilder().create()

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor(sessionStorage, unauthorizedHandler))
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                },
            )
            .build()
    }

    val api: ChatApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ChatApi::class.java)
    }

    fun init(storage: SessionStorage) {
        sessionStorage = storage
    }

    fun thumbUrl(path: String): String = "${BASE_URL}thumb/$path"

    fun imageUrl(path: String): String = "${BASE_URL}img/$path"
}
