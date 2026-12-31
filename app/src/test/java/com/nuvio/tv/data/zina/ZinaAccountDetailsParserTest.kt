package com.nuvio.tv.data.zina

import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ZinaAccountDetailsParserTest {
    private val moshi = Moshi.Builder().build()

    @Test
    fun parsesAccountDetailsFromSuccessfulResponse() {
        val details = ZinaAccountDetailsParser.parse(
            """{"status":1,"message":"Active","user_code":"1234567890","key_login":"opaque-login-token","start_date":"2025-01-02","expire_date":"2026-01-02"}""",
            moshi
        )

        assertEquals("1", details?.status)
        assertEquals("Active", details?.message)
        assertEquals("1234567890", details?.activeCode)
        assertEquals("2025-01-02", details?.startDate)
        assertEquals("2026-01-02", details?.expireDate)
    }

    @Test
    fun acceptsOriginalZinaLoginStatusField() {
        val details = ZinaAccountDetailsParser.parse(
            """{"status":"ok","data":{"login_status":1,"message":"Active"}}""",
            moshi
        )

        assertEquals("1", details?.status)
        assertEquals(true, details?.isAuthenticated)
    }

    @Test
    fun doesNotTreatLoginKeyAsTheActiveCode() {
        val details = ZinaAccountDetailsParser.parse(
            """{"status":1,"key_login":"opaque-login-token"}""",
            moshi
        )

        assertNull(details?.activeCode)
    }

    @Test
    fun parsesAccountDetailsNestedInData() {
        val details = ZinaAccountDetailsParser.parse(
            """{"data":{"status":"1","activeCode":"ZEN-456","startDate":"2025-03-04","expiry_date":"2026-03-04"}}""",
            moshi
        )

        assertEquals(true, details?.isAuthenticated)
        assertEquals("ZEN-456", details?.activeCode)
        assertEquals("2025-03-04", details?.startDate)
        assertEquals("2026-03-04", details?.expireDate)
    }

    @Test
    fun returnsNullWhenResponseHasNoAccountDetails() {
        assertNull(ZinaAccountDetailsParser.parse("""{"ok":true}""", moshi))
        assertNull(ZinaAccountDetailsParser.parse("not-json", moshi))
    }

    @Test
    fun inactiveStatusDoesNotCountAsAuthenticationSuccess() {
        val details = ZinaAccountDetailsParser.parse(
            """{"status":0,"message":"Inactive"}""",
            moshi
        )

        assertEquals("Inactive", details?.message)
        assertEquals(false, details?.isAuthenticated)
    }
}
