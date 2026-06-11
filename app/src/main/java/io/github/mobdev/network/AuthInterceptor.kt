package io.github.mobdev.network

import io.github.mobdev.data.SessionStorage
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val sessionStorage: SessionStorage,
    private val unauthorizedHandler: UnauthorizedHandler,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = sessionStorage.getToken()
        val request = if (token.isNullOrBlank()) {
            original
        } else {
            original.newBuilder()
                .header("X-Auth-Token", token)
                .build()
        }
        val response = chain.proceed(request)
        if (response.code == 401 && !original.url.encodedPath.endsWith("/login")) {
            sessionStorage.clearToken()
            unauthorizedHandler.onUnauthorized()
        }
        return response
    }
}
