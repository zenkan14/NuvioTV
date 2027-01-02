package com.nuvio.tv.data.zina

import com.squareup.moshi.Moshi
import com.nuvio.tv.data.local.ZinaDevicePreferences
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex

internal data class ZinaCatalogSession(
    val account: ZinaAccountDetails,
    val categories: List<ZinaCategory>,
    val subCategories: List<ZinaSubCategory> = emptyList(),
    val movies: ZinaVodSection,
    val series: ZinaVodSection,
    val headers: Map<String, String>,
    val tokenKeySuffix: String?
)

internal class ZinaSessionCache {
    private val mutex = Mutex()
    private var cachedMacAddress: String? = null
    private var cachedSession: ZinaCatalogSession? = null

    suspend fun getOrOpen(
        macAddress: String,
        open: suspend () -> ZinaCatalogSession
    ): ZinaCatalogSession {
        mutex.lock()
        try {
            if (cachedMacAddress == macAddress) {
                cachedSession?.let { return it }
            }
            val session = open()
            cachedMacAddress = macAddress
            cachedSession = session
            return session
        } finally {
            mutex.unlock()
        }
    }

    suspend fun clear() {
        mutex.lock()
        try {
            cachedMacAddress = null
            cachedSession = null
        } finally {
            mutex.unlock()
        }
    }
}

internal class ZinaInactiveAccountException(message: String) : IOException(message)

@Singleton
internal class ZinaCatalogRepository @Inject constructor(
    private val authService: ZinaAuthService,
    private val moshi: Moshi,
    private val devicePreferences: ZinaDevicePreferences
) {
    private val sessionCache = ZinaSessionCache()

    suspend fun openSession(): ZinaCatalogSession {
        val macAddress = MacAddress.normalize(devicePreferences.resolvedMacAddress.first())
            ?: throw IOException("Resolved Zina MAC address is not valid.")
        return sessionCache.getOrOpen(macAddress, ::openNewSession)
    }

    suspend fun invalidateSession() {
        sessionCache.clear()
    }

    private suspend fun openNewSession(): ZinaCatalogSession {
        val exchange = authService.authenticate()
        val payload = ZinaContentParser.parseLoginPayload(exchange.body, moshi)
            ?: throw IOException(
                if (exchange.body?.let(ZinaTokenDecoder::looksLikeEncryptedToken) == true) {
                    "Zina returned an encrypted authentication response that could not be decoded. " +
                        "Configure the response AES settings for this build."
                } else {
                    "Zina returned an unreadable authentication response (HTTP ${exchange.httpCode})."
                }
            )
        if (!exchange.httpSuccessful || !payload.account.isAuthenticated) {
            throw ZinaInactiveAccountException(
                payload.account.message?.takeIf(String::isNotBlank)
                    ?: "This Zina device is inactive. Check the MAC address or subscription."
            )
        }
        val tokenKeySuffix = payload.keyLogin
            ?.let(ZinaTokenDecoder::decodeKeyLogin)
            ?.takeIf { it.length >= TOKEN_KEY_SUFFIX_LENGTH }
            ?.takeLast(TOKEN_KEY_SUFFIX_LENGTH)
        val resolve: (String) -> String? = { raw -> resolveLink(raw, tokenKeySuffix) }
        return ZinaCatalogSession(
            account = payload.account,
            categories = payload.categories.map { category ->
                category.copy(downloadUrl = category.downloadUrl?.let { resolve(it) ?: it })
            },
            subCategories = payload.subCategories,
            movies = resolveVodSection(payload.movies, resolve),
            series = resolveVodSection(payload.series, resolve),
            headers = exchange.headers,
            tokenKeySuffix = tokenKeySuffix
        )
    }

    suspend fun fetchPage(
        url: String,
        title: String,
        session: ZinaCatalogSession
    ): List<ZinaCatalogEntry> {
        val resolvedUrl = resolveLink(url, session.tokenKeySuffix)
        if (resolvedUrl == null) {
            val decoded = ZinaTokenDecoder.decodeContentToken(url, session.tokenKeySuffix)
            val decodedEntries = decoded?.let { parsePageBody(it, title, session.tokenKeySuffix) }.orEmpty()
            if (decodedEntries.isNotEmpty()) return decodedEntries
            throw encryptedLinkException()
        }
        if (!ZinaContentParser.isHttpUrl(resolvedUrl)) {
            throw IOException("Zina content links must resolve to HTTP or HTTPS.")
        }
        tokenFromUrl(resolvedUrl)?.let { token ->
            ZinaTokenDecoder.decodeContentToken(token, session.tokenKeySuffix)?.let { decoded ->
                val decodedEntries = parsePageBody(decoded, title, session.tokenKeySuffix)
                if (decodedEntries.isNotEmpty()) return decodedEntries
            }
        }
        val response = authService.fetchContent(resolvedUrl, session.headers)
        if (response.httpCode !in 200..299) {
            throw IOException("Zina content request failed with HTTP ${response.httpCode}.")
        }
        return parsePageBody(response.body, title, session.tokenKeySuffix)
    }

    suspend fun resolveBalancer(
        entry: ZinaCatalogEntry,
        session: ZinaCatalogSession
    ): String {
        if (!entry.isBalancerBacked()) {
            throw IOException("Zina channel does not contain a supported balancer link.")
        }
        val endpoint = entry.channelUrl
            ?: throw IOException("Zina balancer channel is missing its endpoint.")
        val contentPrefix = entry.prefix
            ?: throw IOException("Zina balancer channel is missing its content token.")
        return authService.resolveBalancer(endpoint, contentPrefix, session.headers)
    }

    private fun resolveVodSection(
        section: ZinaVodSection,
        resolve: (String) -> String?
    ): ZinaVodSection = section.copy(
        listUrl = section.listUrl?.let { resolve(it) ?: it },
        homeItems = ZinaContentParser.resolveLinks(section.homeItems, resolve)
    )

    private fun resolveLink(raw: String, tokenKeySuffix: String?): String? =
        ZinaContentParser.normalizeLink(raw)
            ?: ZinaTokenDecoder.decodeContentToken(raw, tokenKeySuffix)
                ?.let(ZinaContentParser::normalizeLink)

    private fun parsePageBody(
        body: String?,
        title: String,
        tokenKeySuffix: String?
    ): List<ZinaCatalogEntry> {
        val parsed = ZinaContentParser.parseContentPage(body, moshi, title)
        if (parsed.isNotEmpty()) {
            return ZinaContentParser.resolveLinks(parsed) { resolveLink(it, tokenKeySuffix) }
        }
        val decoded = body?.trim()?.let { ZinaTokenDecoder.decodeContentToken(it, tokenKeySuffix) }
            ?: run {
                if (body?.let(ZinaTokenDecoder::looksLikeEncryptedToken) == true) {
                    throw encryptedLinkException()
                }
                return parsed
            }
        val decodedEntries = ZinaContentParser.parseContentPage(decoded, moshi, title)
        if (decodedEntries.isEmpty() && body?.let(ZinaTokenDecoder::looksLikeEncryptedToken) == true) {
            throw encryptedLinkException()
        }
        return ZinaContentParser.resolveLinks(decodedEntries) { resolveLink(it, tokenKeySuffix) }
    }

    private fun encryptedLinkException() = IOException(
        "Zina returned an encrypted content link that could not be decoded. " +
            "Configure the Zina login-key and token AES settings for this build."
    )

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

    private companion object {
        const val TOKEN_KEY_SUFFIX_LENGTH = 8
    }
}

internal fun decodeQueryComponentPreservingPlus(value: String): String =
    URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8.name())
