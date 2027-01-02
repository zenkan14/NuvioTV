package com.nuvio.tv.core.security.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.nio.charset.StandardCharsets

class CryptoProviderTest {

    private val hashGenerator = HashGenerator()

    @Test
    fun `digest matches SHA-256 known-answer vectors`() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            hashGenerator.digest("SHA-256", byteArrayOf()).toHex()
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            hashGenerator.digest("SHA-256", "abc".toByteArray(StandardCharsets.UTF_8)).toHex()
        )
    }

    @Test
    fun `digest rejects blank algorithm names`() {
        assertThrows(IllegalArgumentException::class.java) {
            hashGenerator.digest(" ", byteArrayOf())
        }
    }

    @Test
    fun `key generation uses the explicitly requested algorithm and size`() {
        val key = KeyGenerator().generateSecretKey("HmacSHA256", 256)

        assertEquals("HmacSHA256", key.algorithm)
        assertEquals(32, key.encoded.size)
    }

    @Test
    fun `key generation rejects non-positive sizes`() {
        assertThrows(IllegalArgumentException::class.java) {
            KeyGenerator().generateSecretKey("HmacSHA256", 0)
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
