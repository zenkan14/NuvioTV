package com.nuvio.tv.data.zina

import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ZinaTokenDecoderTest {
    @Test
    fun decryptsSessionTokenWithTheLoginKeySuffixAppendedToBothPrefixes() {
        val suffix = "SufFix12"
        val key = "keypref_$suffix".toByteArray(StandardCharsets.UTF_8)
        val iv = "ivpref__$suffix".toByteArray(StandardCharsets.UTF_8)
        val token = encrypt("https://cdn.example/video.m3u8", key, iv)

        assertEquals(
            "https://cdn.example/video.m3u8",
            ZinaTokenDecoder.decodeSessionToken(token, suffix, "keypref_", "ivpref__")
        )
        assertNull(ZinaTokenDecoder.decodeSessionToken(token, "short", "keypref_", "ivpref__"))
    }

    @Test
    fun supportsRawConfiguredLoginKeyAndIvStrings() {
        val key = "login-key-123456".toByteArray(StandardCharsets.UTF_8)
        val iv = "login-iv--123456".toByteArray(StandardCharsets.UTF_8)
        val token = encrypt("session-login-key", key, iv)

        assertEquals(
            "session-login-key",
            ZinaTokenDecoder.decodeConfiguredToken(token, key.toString(StandardCharsets.UTF_8), iv.toString(StandardCharsets.UTF_8))
        )
    }

    @Test
    fun decryptsEncryptedApiResponseAndLeavesJsonResponsesUntouched() {
        val key = "response-key-123".toByteArray(StandardCharsets.UTF_8)
        val iv = "response-iv--123".toByteArray(StandardCharsets.UTF_8)
        val response = """{"data":{"category":[]}}"""
        val encrypted = encrypt(response, key, iv)

        assertEquals(
            response,
            ZinaTokenDecoder.decodeApiResponse(
                encrypted,
                key.toString(StandardCharsets.UTF_8),
                iv.toString(StandardCharsets.UTF_8)
            )
        )
        assertEquals(
            response,
            ZinaTokenDecoder.decodeApiResponse(
                response,
                key.toString(StandardCharsets.UTF_8),
                iv.toString(StandardCharsets.UTF_8)
            )
        )
    }

    private fun encrypt(value: String, key: ByteArray, iv: ByteArray): String {
        val encrypted = Cipher.getInstance("AES/CBC/PKCS5Padding").run {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
            doFinal(value.toByteArray(StandardCharsets.UTF_8))
        }
        return Base64.getEncoder().encodeToString(encrypted)
    }
}
