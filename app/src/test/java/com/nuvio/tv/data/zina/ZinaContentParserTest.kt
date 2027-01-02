package com.nuvio.tv.data.zina

import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

class ZinaContentParserTest {
    private val moshi = Moshi.Builder().build()

    @Test
    fun parsesActiveLoginMetadataLiveCategoriesAndVodHomeLinks() {
        val payload = ZinaContentParser.parseLoginPayload(
            """
                {
                  "status": 1,
                  "message": "Active",
                  "start_date": "2024-01-01",
                  "expire_date": "2025-01-01",
                  "user_code": "1234567890",
                  "data": {
                    "category": [{
                      "id": "10",
                      "name": "News",
                      "countStreamOn": "4",
                      "download": "http://stream.example/content/category?content=abc",
                      "icon": "http://cdn.example/news.png"
                    }],
                    "movie": {
                      "movie-list": "http://stream.example/content/movie?content=def",
                      "movie-home": [{"name": "Popular", "link": "http://stream.example/content/list?content=ghi"}]
                    },
                    "series": {
                      "series-list": "http://stream.example/content/series?content=jkl",
                      "series-home": [{"name": "Drama", "link": "http://stream.example/content/list?content=mno"}]
                    }
                  }
                }
            """.trimIndent(),
            moshi
        )

        assertTrue(payload?.account?.isAuthenticated == true)
        assertEquals("1234567890", payload?.account?.activeCode)
        assertEquals("2024-01-01", payload?.account?.startDate)
        assertEquals("2025-01-01", payload?.account?.expireDate)
        assertEquals("4", payload?.categories?.singleOrNull()?.count?.toString())
        assertEquals("http://stream.example/content/category?content=abc", payload?.categories?.singleOrNull()?.downloadUrl)
        assertEquals("http://stream.example/content/movie?content=def", payload?.movies?.listUrl)
        assertEquals("Popular", payload?.movies?.homeItems?.singleOrNull()?.title)
        assertEquals("Drama", payload?.series?.homeItems?.singleOrNull()?.title)
    }

    @Test
    fun parsesTheUnwrappedZinaLoginResponseShape() {
        val vodQuery = "t=2&mc=fixture-mac&ofc=0&lmt=100&pf=$ZINA_PLATFORM" +
            "&tmp=fixture-tmp&version=3.8.6&recent=1&hash=fixture-hash"
        val movieListUrl =
            "http://validate.vod-validation-api.com/get-download-link/v6/movie?$vodQuery"
        val seriesListUrl =
            "http://validate.vod-validation-api.com/get-download-link/v6/series?$vodQuery"
        val payload = ZinaContentParser.parseLoginPayload(
            """
                {
                  "status": 1,
                  "login_status": 1,
                  "key_login": "fixture-session-key",
                  "category": [{
                    "id": 10,
                    "name": "Sport",
                    "countStreamOn": 3,
                    "download": "http://stream.example/content/category?content=live-token",
                    "download-v2": "http://stream.example/content/category-v2?content=live-token"
                  }],
                  "movie": {
                    "movie-list": "$movieListUrl",
                    "movie-home": [{
                      "name": "Popular",
                      "link": "http://stream.example/get-download-link/v6/movie?group=popular"
                    }]
                  },
                  "series": {
                    "series-list": "$seriesListUrl",
                    "series-home": [{
                      "name": "Drama",
                      "link": "http://stream.example/get-download-link/v6/series?group=drama"
                    }]
                  }
                }
            """.trimIndent(),
            moshi
        )

        assertTrue(payload?.account?.isAuthenticated == true)
        assertEquals("fixture-session-key", payload?.keyLogin)
        assertEquals("Sport", payload?.categories?.singleOrNull()?.name)
        assertEquals("3", payload?.categories?.singleOrNull()?.count?.toString())
        assertEquals(
            "http://stream.example/content/category?content=live-token",
            payload?.categories?.singleOrNull()?.downloadUrl
        )
        assertEquals(movieListUrl, payload?.movies?.listUrl)
        assertEquals("Popular", payload?.movies?.homeItems?.singleOrNull()?.title)
        assertEquals(seriesListUrl, payload?.series?.listUrl)
        assertEquals("Drama", payload?.series?.homeItems?.singleOrNull()?.title)
    }

    @Test
    fun inactiveLoginDoesNotBecomeAnActivePayload() {
        val payload = ZinaContentParser.parseLoginPayload(
            """{"status":"0","message":"Inactive","data":{"category":[{"id":"1","name":"News"}]}}""",
            moshi
        )

        assertFalse(payload?.account?.isAuthenticated == true)
    }

    @Test
    fun preservesOriginalLoginKeyAndEncryptedCatalogLinks() {
        val payload = ZinaContentParser.parseLoginPayload(
            """
                {
                  "login_status": 1,
                  "data": {
                    "response": {
                      "key_login": "encrypted-session-key",
                      "category": [{"id":"live","name":"Live","download":"encrypted-category-link"}],
                      "movie": {
                        "movie-list": "encrypted-movie-list",
                        "movie-home": [{"name":"Featured","link":"encrypted-featured-link"}]
                      }
                    }
                  }
                }
            """.trimIndent(),
            moshi
        )

        assertTrue(payload?.account?.isAuthenticated == true)
        assertEquals("encrypted-session-key", payload?.keyLogin)
        assertEquals("encrypted-category-link", payload?.categories?.singleOrNull()?.downloadUrl)
        assertEquals("encrypted-movie-list", payload?.movies?.listUrl)
        assertEquals("encrypted-featured-link", payload?.movies?.homeItems?.singleOrNull()?.unresolvedLink)
        assertEquals("encrypted-featured-link", payload?.movies?.homeItems?.singleOrNull()?.nextPageUrl)
    }

    @Test
    fun parsesJsonChannelsAndTokenizedListEntriesSeparately() {
        val entries = ZinaContentParser.parseContentPage(
            """
                {"data":[
                  {"channel_name":"News HD","channel_url":"http://cdn.example/live.ts"},
                  {"name":"Sports","link":"http://stream-v2.bln-cv.com/content/category?content=token"}
                ]}
            """.trimIndent(),
            moshi,
            "Channels"
        )

        assertEquals(2, entries.size)
        assertEquals("http://cdn.example/live.ts", entries[0].streamUrl)
        assertEquals("http://stream-v2.bln-cv.com/content/category?content=token", entries[1].nextPageUrl)
        assertNull(entries[1].streamUrl)
    }

    @Test
    fun keepsEncryptedPlaybackAndNavigationLinksResolvable() {
        val entries = ZinaContentParser.parseContentPage(
            """
                [
                  {"name":"Movie","url":"encrypted-stream-link"},
                  {"name":"Drama","link":"encrypted-page-link"},
                  {"name":"Episode 2","episode":2,"link":"encrypted-episode-link"}
                ]
            """.trimIndent(),
            moshi,
            "Movies"
        )

        assertEquals(3, entries.size)
        val resolved = ZinaContentParser.resolveLinks(entries) { link ->
            when (link) {
                "encrypted-stream-link" -> "https://cdn.example/movie.mp4"
                "encrypted-page-link" -> "http://catalog.example/get-download-link/v6/series"
                "encrypted-episode-link" -> "http://cdn.example/content/episode-2.m3u8"
                else -> null
            }
        }

        assertEquals("https://cdn.example/movie.mp4", resolved[0].streamUrl)
        assertEquals("http://catalog.example/get-download-link/v6/series", resolved[1].nextPageUrl)
        assertEquals("http://cdn.example/content/episode-2.m3u8", resolved[2].streamUrl)
        assertEquals(2, resolved[2].episodeNumber)
        assertNull(resolved[0].unresolvedLink)
        assertNull(resolved[1].unresolvedLink)
        assertNull(resolved[2].unresolvedLink)
    }

    @Test
    fun parsesBalancerPrefixesAndVodHomeLinksAsCatalogPages() {
        val channel = ZinaContentParser.parseContentPage(
            """
                [{
                  "channel_name": "Test TV",
                  "channel_url": "http://stream.example/content/balancer",
                  "domain": "http://stream.example/content/balancer",
                  "prefix": "HS/A+B=="
                }]
            """.trimIndent(),
            moshi,
            "Channels"
        ).single()

        assertEquals("HS/A+B==", channel.prefix)
        assertEquals("http://stream.example/content/balancer", channel.channelUrl)
        assertEquals("http://stream.example/content/balancer", channel.domain)
        assertNull(channel.streamUrl)
        assertNull(channel.nextPageUrl)
        assertTrue(channel.isBalancerBacked())

        val payload = ZinaContentParser.parseLoginPayload(
            """
                {
                  "status": 1,
                  "movie": {
                    "movie-list": "http://validate.example/get-download-link/v6/movie",
                    "movie-home": [{
                      "name": "Popular",
                      "link": "http://validate.example/get-download-link/v6/movie?popular=1"
                    }]
                  },
                  "series": {
                    "series-list": "http://validate.example/get-download-link/v6/series",
                    "series-home": [{
                      "name": "Drama",
                      "link": "http://validate.example/get-download-link/v6/series?genre=drama"
                    }]
                  }
                }
            """.trimIndent(),
            moshi
        )

        assertNull(payload?.movies?.homeItems?.singleOrNull()?.streamUrl)
        assertEquals(
            "http://validate.example/get-download-link/v6/movie?popular=1",
            payload?.movies?.homeItems?.singleOrNull()?.nextPageUrl
        )
        assertNull(payload?.series?.homeItems?.singleOrNull()?.streamUrl)
        assertEquals(
            "http://validate.example/get-download-link/v6/series?genre=drama",
            payload?.series?.homeItems?.singleOrNull()?.nextPageUrl
        )
    }

    @Test
    fun parsesContentWhenTheApiWrapsJsonInsideStringFields() {
        val nestedLoginData = """
            {
              "categories": [{"id":"1","name":"News","download":"http://stream.example/news"}],
              "movies": {
                "movie_list": "http://stream.example/get-download-link/v6/movie",
                "movie_home": [{"name":"Popular","link":"http://stream.example/content/list?content=abc"}]
              }
            }
        """.trimIndent()
        val login = ZinaContentParser.parseLoginPayload(
            """{"status":1,"data":${moshi.adapter(String::class.java).toJson(nestedLoginData)}}""",
            moshi
        )
        assertEquals("News", login?.categories?.singleOrNull()?.name)
        assertEquals(
            "http://stream.example/get-download-link/v6/movie",
            login?.movies?.listUrl
        )
        assertEquals("Popular", login?.movies?.homeItems?.singleOrNull()?.title)

        val nestedPage = """[{"channel_name":"News HD","stream_url":"http://cdn.example/news.ts"}]"""
        val page = ZinaContentParser.parseContentPage(
            """{"data":${moshi.adapter(String::class.java).toJson(nestedPage)}}""",
            moshi,
            "Live TV"
        )
        assertEquals("News HD", page.single().title)
        assertEquals("http://cdn.example/news.ts", page.single().streamUrl)
    }

    @Test
    fun parsesStandardAndUrlSafeBase64TokensWithoutLosingTheirAlphabet() {
        val bytes = byteArrayOf(0xfb.toByte(), 0xff.toByte(), 0xef.toByte())
        val standard = java.util.Base64.getEncoder().encodeToString(bytes)
        val urlSafe = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

        assertEquals(bytes.toList(), ZinaTokenDecoder.decodeTokenBytes(standard)?.toList())
        assertEquals(bytes.toList(), ZinaTokenDecoder.decodeTokenBytes(urlSafe)?.toList())
        assertEquals(
            listOf(0xfb.toByte(), 0xff.toByte()),
            ZinaTokenDecoder.decodeTokenBytes("._8-")?.toList()
        )
        assertEquals(
            listOf(0xfb.toByte(), 0xff.toByte()),
            ZinaTokenDecoder.decodeCustomBase64("._8-")?.toList()
        )
    }

    @Test
    fun queryTokenDecodingPreservesLiteralPlusCharacters() {
        assertEquals(
            "YWJj+def/==",
            decodeQueryComponentPreservingPlus("YWJj+def%2F==")
        )
    }

    @Test
    fun parsesM3uNamesAndSafelyDecodesEncodedUrls() {
        val entries = ZinaContentParser.parseContentPage(
            "#EXTM3U\n#EXTINF:-1 tvg-name=\"City TV\",City TV\nhttps%3A%2F%2Fcdn.example%2Flive.m3u8",
            moshi,
            "Channels"
        )

        assertEquals(1, entries.size)
        assertEquals("City TV", entries.single().title)
        assertEquals("https://cdn.example/live.m3u8", entries.single().streamUrl)
    }

    @Test
    fun customTokenAlphabetDecodesBytesWithoutTryingToDecrypt() {
        assertEquals(listOf(0xfb.toByte(), 0xff.toByte()), ZinaTokenDecoder.decodeCustomBase64("._8-")?.toList())
        assertNull(ZinaTokenDecoder.decodeContentToken("._8-"))
    }

    @Test
    fun decompressesGzipResponseBodiesAsUtf8() {
        val source = """{"status":"1","message":"ok"}""".toByteArray(Charsets.UTF_8)
        val compressed = ByteArrayOutputStream().apply {
            GZIPOutputStream(this).use { it.write(source) }
        }.toByteArray()

        assertEquals(source.toString(Charsets.UTF_8), decodeZinaBody(compressed, "gzip"))
        assertEquals(source.toString(Charsets.UTF_8), decodeZinaBody(source, null))
    }
}
