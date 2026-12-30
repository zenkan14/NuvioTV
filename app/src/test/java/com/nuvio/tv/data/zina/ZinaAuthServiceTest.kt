package com.nuvio.tv.data.zina

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ZinaAuthServiceTest {
    @Test
    fun customMacIsNormalizedAndRequiresSixColonSeparatedOctets() {
        assertEquals("AA:BB:CC:DD:EE:FF", MacAddress.normalize(" aa:bb:cc:dd:ee:ff "))
        assertNull(MacAddress.normalize("AA-BB-CC-DD-EE-FF"))
        assertNull(MacAddress.normalize("AA:BB:CC:DD:EE"))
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
        assertEquals("AA:BB:CC:DD:EE:FF", parameters["device_id"])
        assertEquals(parameters["device_id"], parameters["mc"])
        assertEquals("example", parameters["account"])
    }

    @Test
    fun unsetMacHasAValidFallback() {
        assertEquals(MacAddress.FALLBACK, MacAddress.normalize(MacAddress.FALLBACK))
    }
}
