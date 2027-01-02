package com.nuvio.tv.data.zina

import java.net.InetAddress
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZinaBalancerResolverTest {
    @Test
    fun requestsBalancerAndReturnsLocationWithoutForwardingCredentials() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            val client = OkHttpClient.Builder()
                .dns { listOf(InetAddress.getByName("127.0.0.1")) }
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
            val endpoint = server.url("/content/balancer")
                .newBuilder()
                .host("stream-v2.bln-cv.com")
                .build()
                .toString()
            val redirect = server.url("/hls/index.m3u8?signature=fixture").toString()
            server.enqueue(MockResponse().setResponseCode(301).addHeader("Location", redirect))
            server.enqueue(MockResponse().setResponseCode(200).setBody("must not be requested"))

            val prefix = "signed+prefix/with?reserved"
            val playbackUrl = ZinaBalancerResolver(client).resolve(
                endpointText = endpoint,
                contentPrefix = prefix,
                sessionHeaders = zinaRequestHeaders("aabbccddeeff", "fixture-app-token")
            )

            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/content/balancer", request.requestUrl?.encodedPath)
            assertEquals(prefix, request.requestUrl?.queryParameter("content"))
            assertEquals("aabbccddeeff", request.getHeader("x-user-id"))
            assertEquals("fixture-app-token", request.getHeader("x-app-auth-token"))
            assertEquals(redirect, playbackUrl)
            assertEquals(1, server.requestCount)
            assertTrue(playbackUrl.startsWith("http://"))
            assertNotNull(request.getHeader("Host"))
        } finally {
            server.shutdown()
        }
    }
}
