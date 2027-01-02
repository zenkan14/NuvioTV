package com.nuvio.tv.data.zina

import android.os.Build
import com.nuvio.tv.data.local.ZinaApiCredentials
import com.nuvio.tv.data.local.ZinaDevicePreferences
import kotlinx.coroutines.flow.first
import okhttp3.ResponseBody
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.GZIPInputStream
import javax.inject.Inject
import javax.inject.Singleton

internal data class ZinaAuthExchange(
    val httpCode: Int,
    val httpSuccessful: Boolean,
    val body: String?,
    val macAddress: String,
    val headers: Map<String, String>
)

@Singleton
internal class ZinaAuthService @Inject constructor(
    private val preferences: ZinaDevicePreferences,
    private val api: ZinaAuthApi,
    private val balancerResolver: ZinaBalancerResolver
) {
    internal suspend fun authenticate(parameters: Map<String, String> = emptyMap()): ZinaAuthExchange {
        val macAddress = preferences.resolvedMacAddress.first()
        val normalizedMac = MacAddress.normalize(macAddress)
            ?: throw IllegalStateException("Resolved Zina MAC address is not valid.")
        if (!AuthConfig.isConfigured) {
            throw ZinaAuthConfigurationException(
                "Zina authentication is not configured. Supply the authorized static key, hash, and app-auth token for this build."
            )
        }
        val credentials = ZinaApiCredentials(
            apiHash = AuthConfig.STATIC_HASH,
            apiKey = AuthConfig.STATIC_KEY,
            appAuthToken = AuthConfig.STATIC_AUTH_TOKEN
        )
        val headers = zinaRequestHeaders(normalizedMac, credentials.appAuthToken)
        val authenticationParameters = LinkedHashMap(parameters).apply {
            put("hash", credentials.apiHash)
            put("key", credentials.apiKey)
        }
        val response = api.login(
            parameters = zinaLoginParameters(
                parameters = authenticationParameters,
                resolvedMacAddress = normalizedMac,
                deviceModel = Build.MODEL,
                apiLevel = Build.VERSION.SDK_INT.toString()
            ),
            userAgent = headers.getValue("User-Agent"),
            acceptEncoding = ZINA_ACCEPT_ENCODING,
            cacheControl = headers.getValue("Cache-Control"),
            pragma = headers.getValue("Pragma"),
            host = ZINA_LOGIN_HOST,
            connection = ZINA_CONNECTION,
            userId = normalizedMac,
            platform = ZINA_PLATFORM,
            appAuthToken = credentials.appAuthToken
        )
        val responseBody = if (response.isSuccessful) response.body() else response.errorBody()
        val contentEncoding = response.headers()["Content-Encoding"]
        val body = responseBody?.use { it.readUtf8(contentEncoding) }
            ?.let(ZinaTokenDecoder::decodeApiResponse)
        return ZinaAuthExchange(
            httpCode = response.code(),
            httpSuccessful = response.isSuccessful,
            body = body,
            macAddress = normalizedMac,
            headers = headers
        )
    }

    internal suspend fun fetchContent(url: String, headers: Map<String, String>): ZinaFetchedResponse {
        require(isHttpUrl(url)) { "Zina content links must use HTTP or HTTPS." }
        val userId = MacAddress.normalize(headers["x-user-id"])
            ?: throw IllegalArgumentException("Zina request headers are missing a valid MAC address.")
        require(userId == headers["x-user-id"]) {
            "Zina request MAC address must use normalized lowercase compact form."
        }
        val response = api.fetchContent(
            url = url,
            userAgent = headers["User-Agent"].orEmpty(),
            acceptEncoding = ZINA_ACCEPT_ENCODING,
            cacheControl = headers.getValue("Cache-Control"),
            pragma = headers.getValue("Pragma"),
            connection = ZINA_CONNECTION,
            userId = userId,
            platform = ZINA_PLATFORM,
            appAuthToken = headers.getValue("x-app-auth-token")
        )
        val responseBody = if (response.isSuccessful) response.body() else response.errorBody()
        val body = responseBody?.use { it.readUtf8(response.headers()["Content-Encoding"]) }
        return ZinaFetchedResponse(response.code(), body)
    }

    internal suspend fun resolveBalancer(
        endpoint: String,
        contentPrefix: String,
        headers: Map<String, String>
    ): String = balancerResolver.resolve(endpoint, contentPrefix, headers)
}

internal data class ZinaFetchedResponse(
    val httpCode: Int,
    val body: String?
)

internal class ZinaAuthConfigurationException(message: String) : IOException(message)

internal const val ZINA_PLATFORM = "android_live_tv_v4"
internal const val ZINA_API_BASE_URL = "http://online.zina.tv/api/v4/"
internal const val ZINA_LOGIN_HOST = "online.zina.tv"
internal const val ZINA_CONNECTION = "Keep-Alive"
internal const val ZINA_ACCEPT_ENCODING = "gzip"
internal const val ZINA_CACHE_CONTROL = "no-cache, no-store, max-age=0"
internal const val ZINA_PRAGMA = "no-cache"

internal fun zinaRequestHeaders(
    macAddress: String,
    appAuthToken: String? = null
): Map<String, String> {
    val normalizedMac = MacAddress.normalize(macAddress)
        ?: throw IllegalArgumentException("MAC address must contain exactly six hexadecimal octets.")
    return buildMap {
        put("User-Agent", zinaUserAgent())
        put("Cache-Control", ZINA_CACHE_CONTROL)
        put("Pragma", ZINA_PRAGMA)
        put("x-platform", ZINA_PLATFORM)
        put("x-user-id", normalizedMac)
        appAuthToken?.takeIf(String::isNotBlank)?.let {
            put("x-app-auth-token", it)
        }
    }
}

internal fun resolveZinaApiCredentials(
    stored: ZinaApiCredentials,
    buildConfigApiHash: String,
    buildConfigApiKey: String,
    buildConfigAppAuthToken: String
): ZinaApiCredentials? {
    val resolved = ZinaApiCredentials(
        apiHash = stored.apiHash.ifBlank { buildConfigApiHash }.trim(),
        apiKey = stored.apiKey.ifBlank { buildConfigApiKey }.trim(),
        appAuthToken = stored.appAuthToken.ifBlank { buildConfigAppAuthToken }.trim()
    )
    return resolved.takeUnless { it.isEmpty() }
        ?.takeIf {
            it.apiHash.isNotBlank() &&
                it.apiKey.isNotBlank() &&
                it.appAuthToken.isNotBlank()
        }
}

internal fun zinaUserAgent(
    androidRelease: String? = Build.VERSION.RELEASE,
    deviceModel: String? = Build.MODEL,
    buildId: String? = Build.ID
): String {
    val release = androidRelease?.takeIf(String::isNotBlank) ?: "unknown"
    val model = deviceModel?.takeIf(String::isNotBlank) ?: "unknown"
    val id = buildId?.takeIf(String::isNotBlank) ?: "unknown"
    return "Dalvik/2.1.0 (Linux; U; Android $release; $model Build/$id)"
}

internal fun isHttpUrl(url: String): Boolean =
    url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)

internal fun ResponseBody.readUtf8(contentEncoding: String?): String {
    val bytes = byteStream().use { it.readBytes() }
    return decodeZinaBody(bytes, contentEncoding)
}

internal fun decodeZinaBody(bytes: ByteArray, contentEncoding: String?): String {
    if (!contentEncoding.orEmpty().contains("gzip", ignoreCase = true)) {
        return bytes.toString(Charsets.UTF_8)
    }
    return GZIPInputStream(ByteArrayInputStream(bytes)).use { gzip ->
        ByteArrayOutputStream().use { output ->
            gzip.copyTo(output)
            output.toByteArray().toString(Charsets.UTF_8)
        }
    }
}

internal fun zinaLoginParameters(
    parameters: Map<String, String>,
    resolvedMacAddress: String,
    deviceModel: String = "Android",
    apiLevel: String = "0"
): Map<String, String> {
    val macAddress = MacAddress.normalize(resolvedMacAddress)
        ?: throw IllegalStateException("Resolved Zina MAC address is not valid.")
    val result = linkedMapOf(
        "app" to ZINA_PLATFORM,
        "ac" to "0000000000",
        "model" to ZINA_PLATFORM,
        "version" to "3.8.6",
        "device" to deviceModel.ifBlank { "Android" },
        "api" to apiLevel,
        "x-platform" to ZINA_PLATFORM
    )
    parameters.forEach { (key, value) ->
        if (key.lowercase() !in RESERVED_LOGIN_PARAMETERS) {
            result[key] = value
        }
    }
    result["target"] = "login"
    result["device_id"] = macAddress
    result["mc"] = macAddress
    result["mac_address"] = macAddress
    result["x-user-id"] = macAddress
    return result
}

private val RESERVED_LOGIN_PARAMETERS = setOf(
    "app",
    "model",
    "version",
    "device",
    "api",
    "x-platform",
    "target",
    "device_id",
    "mc",
    "mac_address",
    "x-user-id"
)
