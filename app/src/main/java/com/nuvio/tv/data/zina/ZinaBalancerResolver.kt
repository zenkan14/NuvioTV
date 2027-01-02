package com.nuvio.tv.data.zina

import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal class ZinaBalancerResolver @Inject constructor(
    @Named("zina-balancer") private val client: OkHttpClient
) {
    suspend fun resolve(
        endpointText: String,
        contentPrefix: String,
        sessionHeaders: Map<String, String>
    ): String = withContext(Dispatchers.IO) {
        val endpoint = endpointText.toHttpUrlOrNull()
            ?: throw IOException("Zina returned an invalid balancer URL.")
        if (!endpoint.encodedPath.trimEnd('/').equals(BALANCER_PATH, ignoreCase = true)) {
            throw IOException("Zina returned an unsupported balancer URL.")
        }
        if (endpoint.host != BALANCER_HOST && !endpoint.host.endsWith(".$BALANCER_HOST")) {
            throw IOException("Zina returned an untrusted balancer host.")
        }
        if (endpoint.username.isNotEmpty() || endpoint.password.isNotEmpty()) {
            throw IOException("Zina returned a balancer URL with embedded credentials.")
        }

        val requestUrl = endpoint.newBuilder()
            .setQueryParameter("content", contentPrefix)
            .build()
        val userId = sessionHeaders["x-user-id"]?.let { MacAddress.normalize(it) }
            ?: throw IOException("Zina balancer request is missing a valid device ID.")
        val userAgent = sessionHeaders["User-Agent"]?.takeIf(String::isNotBlank)
            ?: throw IOException("Zina balancer request is missing a user agent.")
        val appAuthToken = sessionHeaders["x-app-auth-token"]?.takeIf(String::isNotBlank)
            ?: throw IOException("Zina balancer request is missing authentication.")
        val request = Request.Builder()
            .url(requestUrl)
            .get()
            .header("User-Agent", userAgent)
            .header("Accept-Encoding", ZINA_ACCEPT_ENCODING)
            .header("Cache-Control", sessionHeaders["Cache-Control"] ?: ZINA_CACHE_CONTROL)
            .header("Pragma", sessionHeaders["Pragma"] ?: ZINA_PRAGMA)
            .header("Connection", ZINA_CONNECTION)
            .header("x-platform", sessionHeaders["x-platform"] ?: ZINA_PLATFORM)
            .header("x-user-id", userId)
            .header("x-app-auth-token", appAuthToken)
            .build()

        val response = try {
            client.newCall(request).execute()
        } catch (exception: IOException) {
            throw IOException("Zina balancer request failed (${exception.javaClass.simpleName}).")
        }
        response.use {
            if (it.code !in 300..399) {
                throw IOException("Zina balancer returned HTTP ${it.code}.")
            }
            val location = it.header("Location")
                ?: throw IOException("Zina balancer response did not include a redirect.")
            val target = requestUrl.resolve(location)
                ?: throw IOException("Zina balancer returned an invalid redirect.")
            if (target.scheme !in ALLOWED_SCHEMES ||
                target.username.isNotEmpty() ||
                target.password.isNotEmpty()
            ) {
                throw IOException("Zina balancer returned an unsupported playback URL.")
            }
            target.toString()
        }
    }

    private companion object {
        const val BALANCER_PATH = "/content/balancer"
        const val BALANCER_HOST = "bln-cv.com"
        val ALLOWED_SCHEMES = setOf("http", "https")
    }
}
