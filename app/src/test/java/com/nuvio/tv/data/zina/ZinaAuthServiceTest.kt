package com.nuvio.tv.data.zina

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun loginQueryUsesTheSameResolvedMacForBothDeviceParameters() {
        val parameters = zinaLoginParameters(
            parameters = mapOf(
                "device_id" to "wrong-device",
                "mc" to "wrong-mac",
                "target" to "qr",
                "account" to "example"
            ),
            resolvedMacAddress = "aa:bb:cc:dd:ee:ff"
        )

        assertEquals("login", parameters["target"])
        assertEquals("aabbccddeeff", parameters["device_id"])
        assertEquals(parameters["device_id"], parameters["mc"])
        assertEquals("example", parameters["account"])
        assertEquals(ZINA_PLATFORM, parameters["app"])
        assertEquals(ZINA_PLATFORM, parameters["model"])
        assertEquals(ZINA_PLATFORM, parameters["x-platform"])
        assertEquals("1.0.0", parameters["version"])
    }

    @Test
    fun protocolIdentityParametersCannotBeOverriddenByCallers() {
        val parameters = zinaLoginParameters(
            parameters = mapOf(
                "app" to "wrong-app",
                "model" to "wrong-model",
                "version" to "9.9.9",
                "x-platform" to "wrong-platform"
            ),
            resolvedMacAddress = "aabbccddeeff"
        )

        assertEquals(ZINA_PLATFORM, parameters["app"])
        assertEquals(ZINA_PLATFORM, parameters["model"])
        assertEquals(ZINA_PLATFORM, parameters["x-platform"])
        assertEquals("1.0.0", parameters["version"])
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
