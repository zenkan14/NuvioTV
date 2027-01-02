package com.nuvio.tv.data.zina

import com.nuvio.tv.data.local.ZinaApiCredentials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZinaAuthServiceTest {
    @Test
    fun customMacAcceptsCompactOrColonSeparatedSixOctets() {
        assertEquals("aabbccddeeff", MacAddress.normalize(" aa:bb:cc:dd:ee:ff "))
        assertEquals("aabbccddeeff", MacAddress.normalize("AABBCCDDEEFF"))
        assertEquals("aabbccddeeff", MacAddress.normalize("aa-bb-cc-dd-ee-ff"))
        assertEquals("AA:BB:CC:DD:EE:FF", MacAddress.display("aabbccddeeff"))
        assertNull(MacAddress.normalize("AA:BB:CC:DD:EE"))
        assertNull(MacAddress.normalize("GG:BB:CC:DD:EE:FF"))
    }

    @Test
    fun loginQueryIncludesMcAndMacAddressForTheResolvedDevice() {
        val parameters = zinaLoginParameters(
            parameters = mapOf(
                "device_id" to "wrong-device",
                "mc" to "wrong-mac",
                "mac_address" to "wrong-address",
                "x-user-id" to "wrong-user",
                "target" to "qr",
                "account" to "example"
            ),
            resolvedMacAddress = "aa:bb:cc:dd:ee:ff"
        )

        assertEquals("login", parameters["target"])
        assertEquals("aabbccddeeff", parameters["device_id"])
        assertEquals(parameters["device_id"], parameters["mc"])
        assertEquals(parameters["device_id"], parameters["mac_address"])
        assertEquals(parameters["device_id"], parameters["x-user-id"])
        assertEquals("example", parameters["account"])
        assertEquals(ZINA_PLATFORM, parameters["app"])
        assertEquals(ZINA_PLATFORM, parameters["model"])
        assertEquals(ZINA_PLATFORM, parameters["x-platform"])
        assertEquals("3.8.6", parameters["version"])
    }

    @Test
    fun protocolIdentityParametersCannotBeOverriddenByCallers() {
        val parameters = zinaLoginParameters(
            parameters = mapOf(
                "app" to "wrong-app",
                "model" to "wrong-model",
                "version" to "9.9.9",
                "x-platform" to "wrong-platform",
                "mac_address" to "wrong-address",
                "x-user-id" to "wrong-user"
            ),
            resolvedMacAddress = "aabbccddeeff"
        )

        assertEquals(ZINA_PLATFORM, parameters["app"])
        assertEquals(ZINA_PLATFORM, parameters["model"])
        assertEquals(ZINA_PLATFORM, parameters["x-platform"])
        assertEquals("3.8.6", parameters["version"])
        assertEquals("aabbccddeeff", parameters["mac_address"])
        assertEquals("aabbccddeeff", parameters["x-user-id"])
    }

    @Test
    fun loginHeadersMatchTheCapturedCacheAndPlatformHeaders() {
        val headers = zinaRequestHeaders(
            macAddress = "aa:bb:cc:dd:ee:ff",
            appAuthToken = "fixture-app-token"
        )

        assertTrue(headers["User-Agent"]?.startsWith("Dalvik/2.1.0 ") == true)
        assertEquals("no-cache, no-store, max-age=0", headers["Cache-Control"])
        assertEquals("no-cache", headers["Pragma"])
        assertEquals(ZINA_PLATFORM, headers["x-platform"])
        assertEquals("aabbccddeeff", headers["x-user-id"])
        assertEquals("fixture-app-token", headers["x-app-auth-token"])
    }

    @Test
    fun runtimeCredentialsOverrideBuildConfigAndFillEveryRequiredField() {
        val credentials = resolveZinaApiCredentials(
            stored = ZinaApiCredentials(
                apiHash = "runtime-hash",
                apiKey = "runtime-key",
                appAuthToken = "runtime-app-token"
            ),
            buildConfigApiHash = "build-hash",
            buildConfigApiKey = "build-key",
            buildConfigAppAuthToken = "build-app-token"
        )

        assertEquals(
            ZinaApiCredentials("runtime-hash", "runtime-key", "runtime-app-token"),
            credentials
        )
    }

    @Test
    fun buildConfigCredentialsAreFallbacksAndIncompleteCredentialsAreRejected() {
        val fallback = resolveZinaApiCredentials(
            stored = ZinaApiCredentials(),
            buildConfigApiHash = "build-hash",
            buildConfigApiKey = "build-key",
            buildConfigAppAuthToken = "build-app-token"
        )
        val incomplete = resolveZinaApiCredentials(
            stored = ZinaApiCredentials(apiHash = "runtime-hash"),
            buildConfigApiHash = "",
            buildConfigApiKey = "",
            buildConfigAppAuthToken = ""
        )

        assertEquals(
            ZinaApiCredentials("build-hash", "build-key", "build-app-token"),
            fallback
        )
        assertNull(incomplete)
    }

    @Test
    fun unsetMacHasAValidFallback() {
        assertEquals("020000000000", MacAddress.normalize(MacAddress.FALLBACK))
    }

    @Test
    fun usesTheOriginalZinaApiHost() {
        assertEquals("http://online.zina.tv/api/v4/", ZINA_API_BASE_URL)
        assertEquals("online.zina.tv", ZINA_LOGIN_HOST)
    }

    @Test
    fun savedMacAddressesPreserveOrderAndMigrateTheLegacyAddress() {
        assertEquals(
            listOf("aabbccddeeff", "112233445566"),
            MacAddress.savedAddresses(
                serialized = "aa:bb:cc:dd:ee:ff\n11:22:33:44:55:66\naa:bb:cc:dd:ee:ff",
                legacyAddress = "00:00:00:00:00:01"
            )
        )
        assertEquals(
            listOf("aabbccddeeff"),
            MacAddress.savedAddresses(serialized = null, legacyAddress = "aa:bb:cc:dd:ee:ff")
        )
        assertEquals(emptyList<String>(), MacAddress.savedAddresses(serialized = null, legacyAddress = null))
        assertEquals(MacAddress.FALLBACK, MacAddress.resolveSavedAddress(emptyList(), null))
    }

    @Test
    fun selectedMacMustBeInTheSavedList() {
        val addresses = listOf("aabbccddeeff", "112233445566")

        assertEquals(
            "112233445566",
            MacAddress.resolveSavedAddress(addresses, "112233445566")
        )
        assertEquals(
            "aabbccddeeff",
            MacAddress.resolveSavedAddress(addresses, "00:00:00:00:00:01")
        )
    }
}
