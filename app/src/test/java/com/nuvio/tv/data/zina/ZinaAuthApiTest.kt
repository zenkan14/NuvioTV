package com.nuvio.tv.data.zina

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit

class ZinaAuthApiTest {
    @Test
    fun loginUsesTheCapturedQueryAndHeaderContract() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/api/v4/"))
                .build()
                .create(ZinaAuthApi::class.java)
            server.enqueue(MockResponse().setResponseCode(200).setBody("{}"))
            val response = api.login(
                parameters = zinaLoginParameters(
                    parameters = mapOf("hash" to "fixture-hash", "key" to "fixture-key"),
                    resolvedMacAddress = "aa:bb:cc:dd:ee:ff",
                    deviceModel = "RMX3624",
                    apiLevel = "33"
                ),
                userAgent = "fixture-agent",
                acceptEncoding = ZINA_ACCEPT_ENCODING,
                cacheControl = ZINA_CACHE_CONTROL,
                pragma = ZINA_PRAGMA,
                host = ZINA_LOGIN_HOST,
                connection = ZINA_CONNECTION,
                userId = "aabbccddeeff",
                platform = ZINA_PLATFORM,
                appAuthToken = "fixture-app-token"
            )
            response.body()?.close()

            val request = server.takeRequest()
            val requestUrl = requireNotNull(request.requestUrl)
            assertEquals("GET", request.method)
            assertEquals("/api/v4/", requestUrl.encodedPath)
            assertEquals(ZINA_PLATFORM, requestUrl.queryParameter("app"))
            assertEquals("0000000000", requestUrl.queryParameter("ac"))
            assertEquals("aabbccddeeff", requestUrl.queryParameter("mc"))
            assertEquals("aabbccddeeff", requestUrl.queryParameter("mac_address"))
            assertEquals("aabbccddeeff", requestUrl.queryParameter("x-user-id"))
            assertEquals(ZINA_PLATFORM, requestUrl.queryParameter("x-platform"))
            assertEquals(ZINA_PLATFORM, requestUrl.queryParameter("model"))
            assertEquals("3.8.6", requestUrl.queryParameter("version"))
            assertEquals("RMX3624", requestUrl.queryParameter("device"))
            assertEquals("33", requestUrl.queryParameter("api"))
            assertEquals("fixture-hash", requestUrl.queryParameter("hash"))
            assertEquals("login", requestUrl.queryParameter("target"))
            assertEquals("aabbccddeeff", requestUrl.queryParameter("device_id"))
            assertEquals("fixture-key", requestUrl.queryParameter("key"))
            assertEquals(
                setOf(
                    "app", "ac", "mc", "mac_address", "x-user-id", "x-platform",
                    "model", "version", "device", "api", "hash", "target", "device_id", "key"
                ),
                requestUrl.queryParameterNames()
            )
            assertEquals("fixture-agent", request.getHeader("User-Agent"))
            assertEquals("gzip", request.getHeader("Accept-Encoding"))
            assertEquals(ZINA_CACHE_CONTROL, request.getHeader("Cache-Control"))
            assertEquals(ZINA_PRAGMA, request.getHeader("Pragma"))
            assertEquals(ZINA_LOGIN_HOST, request.getHeader("Host"))
            assertEquals(ZINA_CONNECTION, request.getHeader("Connection"))
            assertEquals("aabbccddeeff", request.getHeader("x-user-id"))
            assertEquals(ZINA_PLATFORM, request.getHeader("x-platform"))
            assertEquals("fixture-app-token", request.getHeader("x-app-auth-token"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun movieAndSeriesRequestsPreserveTheCapturedUrlAndHeaders() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/api/v4/"))
                .build()
                .create(ZinaAuthApi::class.java)
            val query = "t=2&mc=fixture-mac&ofc=0&lmt=100&pf=$ZINA_PLATFORM" +
                "&tmp=fixture-tmp&version=3.8.6&recent=1&hash=fixture-hash"

            listOf("movie", "series").forEach { section ->
                server.enqueue(MockResponse().setResponseCode(200).setBody("[]"))
                val url = server.url("/get-download-link/v6/$section?$query").toString()
                val response = api.fetchContent(
                    url = url,
                    userAgent = "fixture-agent",
                    acceptEncoding = ZINA_ACCEPT_ENCODING,
                    cacheControl = ZINA_CACHE_CONTROL,
                    pragma = ZINA_PRAGMA,
                    connection = ZINA_CONNECTION,
                    userId = "fixture-mac",
                    platform = ZINA_PLATFORM,
                    appAuthToken = "fixture-app-token"
                )
                response.body()?.close()

                val request = server.takeRequest()
                assertEquals("GET", request.method)
                assertEquals("/get-download-link/v6/$section?$query", request.path)
                val contentHost = server.url("/").let { "${it.host}:${it.port}" }
                assertEquals(contentHost, request.getHeader("Host"))
                assertEquals("fixture-agent", request.getHeader("User-Agent"))
                assertEquals("gzip", request.getHeader("Accept-Encoding"))
                assertEquals(ZINA_CACHE_CONTROL, request.getHeader("Cache-Control"))
                assertEquals(ZINA_PRAGMA, request.getHeader("Pragma"))
                assertEquals(ZINA_CONNECTION, request.getHeader("Connection"))
                assertEquals(ZINA_PLATFORM, request.getHeader("x-platform"))
                assertEquals("fixture-mac", request.getHeader("x-user-id"))
                assertEquals("fixture-app-token", request.getHeader("x-app-auth-token"))
            }
        } finally {
            server.shutdown()
        }
    }
}
