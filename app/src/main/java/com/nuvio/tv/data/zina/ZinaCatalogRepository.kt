package com.nuvio.tv.data.zina

import com.squareup.moshi.Moshi
import dagger.hilt.android.scopes.ViewModelScoped
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject

internal data class ZinaCatalogSession(
    val account: ZinaAccountDetails,
    val categories: List<ZinaCategory>,
    val movies: ZinaVodSection,
    val series: ZinaVodSection,
    val headers: Map<String, String>
)

internal class ZinaInactiveAccountException(message: String) : IOException(message)

@ViewModelScoped
internal class ZinaCatalogRepository @Inject constructor(
    private val authService: ZinaAuthService,
    private val moshi: Moshi
) {
    suspend fun openSession(): ZinaCatalogSession {
        val exchange = authService.authenticate()
        val payload = ZinaContentParser.parseLoginPayload(exchange.body, moshi)
            ?: throw IOException("Zina returned an unreadable authentication response (HTTP ${exchange.httpCode}).")
        if (!exchange.httpSuccessful || !payload.account.isAuthenticated) {
            throw ZinaInactiveAccountException(
                payload.account.message?.takeIf(String::isNotBlank)
                    ?: "This Zina device is inactive. Check the MAC address or subscription."
            )
        }
        return ZinaCatalogSession(
            account = payload.account,
            categories = payload.categories,
            movies = payload.movies,
            series = payload.series,
            headers = exchange.headers
        )
    }

    suspend fun fetchPage(
        url: String,
        title: String,
        session: ZinaCatalogSession
    ): List<ZinaCatalogEntry> {
        require(url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
            "Zina content link must use HTTP or HTTPS."
        }
        tokenFromUrl(url)?.let { token ->
            ZinaTokenDecoder.decodeContentToken(token)?.let { decoded ->
                val decodedEntries = ZinaContentParser.parseContentPage(decoded, moshi, title)
                if (decodedEntries.isNotEmpty()) return decodedEntries
            }
        }
        val response = authService.fetchContent(url, session.headers)
        if (response.httpCode !in 200..299) {
            throw IOException("Zina content request failed with HTTP ${response.httpCode}.")
        }
        return ZinaContentParser.parseContentPage(response.body, moshi, title)
    }

    private fun tokenFromUrl(url: String): String? {
        val query = try {
            URI(url).rawQuery
        } catch (_: URISyntaxException) {
            null
        } ?: return null
        return query.split('&').firstNotNullOfOrNull { component ->
            val separator = component.indexOf('=')
            if (separator < 0 || component.substring(0, separator) != "content") {
                null
            } else {
                try {
                    decodeQueryComponentPreservingPlus(component.substring(separator + 1))
                } catch (_: IllegalArgumentException) {
                    null
                }
            }
        }
    }
}

internal fun decodeQueryComponentPreservingPlus(value: String): String =
    URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8.name())
