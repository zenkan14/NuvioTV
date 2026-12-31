package com.nuvio.tv.data.zina

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class ZinaSessionCacheTest {
    @Test
    fun reusesTheSessionForTheSelectedMacAndOpensANewOneAfterSwitching() = runBlocking {
        val cache = ZinaSessionCache()
        var openCount = 0

        val first = cache.getOrOpen("aabbccddeeff") {
            openCount++
            session("aabbccddeeff")
        }
        val reused = cache.getOrOpen("aabbccddeeff") {
            openCount++
            session("aabbccddeeff")
        }
        val switched = cache.getOrOpen("112233445566") {
            openCount++
            session("112233445566")
        }

        assertSame(first, reused)
        assertNotSame(first, switched)
        assertEquals(2, openCount)
    }

    @Test
    fun clearingTheCacheForcesTheNextAuthenticationToOpenANewSession() = runBlocking {
        val cache = ZinaSessionCache()
        var openCount = 0
        val openSession: suspend () -> ZinaCatalogSession = {
            openCount++
            session("aabbccddeeff")
        }

        val first = cache.getOrOpen("aabbccddeeff", openSession)
        cache.clear()
        val reopened = cache.getOrOpen("aabbccddeeff", openSession)

        assertNotSame(first, reopened)
        assertEquals(2, openCount)
    }

    private fun session(macAddress: String) = ZinaCatalogSession(
        account = ZinaAccountDetails("1", null, null, null, null),
        categories = emptyList(),
        movies = ZinaVodSection(null, emptyList()),
        series = ZinaVodSection(null, emptyList()),
        headers = mapOf("x-user-id" to macAddress),
        tokenKeySuffix = null
    )
}
