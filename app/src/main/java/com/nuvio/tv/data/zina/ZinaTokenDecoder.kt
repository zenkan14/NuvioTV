package com.nuvio.tv.data.zina

import com.nuvio.tv.BuildConfig
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

internal object ZinaTokenDecoder {
    fun decodeContentToken(token: String): String? {
        val encoded = decodeTokenBytes(token) ?: return null
        val keyText = BuildConfig.ZINA_TOKEN_AES_KEY.trim()
        val ivText = BuildConfig.ZINA_TOKEN_AES_IV.trim()
        if (keyText.isEmpty() || ivText.isEmpty()) return null

        val key = decodeConfiguredSecret(keyText) ?: return null
        val iv = decodeConfiguredSecret(ivText) ?: return null
        if (key.size !in setOf(16, 24, 32) || iv.size != 16) return null

        val plaintext = try {
            Cipher.getInstance("AES/CBC/PKCS5Padding").run {
                init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
                doFinal(encoded)
            }
        } catch (_: GeneralSecurityException) {
            return null
        }
        return plaintext.toString(StandardCharsets.UTF_8)
            .trimEnd('\u0000')
            .takeIf(String::isNotBlank)
    }

    internal fun decodeTokenBytes(token: String): ByteArray? {
        val normalized = token.filterNot { it.isWhitespace() }
        if (normalized.isEmpty()) return null
        val custom = normalized
            .replace('.', '+')
            .replace('_', '/')
            .replace('-', '=')
            .let { it + "=".repeat((4 - it.length % 4) % 4) }
        val candidates = listOf(
            { Base64.getDecoder().decode(normalized) },
            { Base64.getUrlDecoder().decode(normalized) },
            { Base64.getDecoder().decode(custom) }
        )
        for (decode in candidates) {
            try {
                return decode()
            } catch (_: IllegalArgumentException) {
                continue
            }
        }
        return null
    }

    internal fun decodeCustomBase64(token: String): ByteArray? {
        val mapped = token.trim()
            .replace('.', '+')
            .replace('_', '/')
            .replace('-', '=')
        if (mapped.isEmpty()) return null
        val padded = mapped + "=".repeat((4 - mapped.length % 4) % 4)
        return try {
            Base64.getDecoder().decode(padded)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun decodeConfiguredSecret(value: String): ByteArray? {
        val normalized = value.removePrefix("0x").removePrefix("0X")
        if (normalized.length % 2 == 0 && normalized.matches(Regex("[0-9a-fA-F]+"))) {
            return normalized.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        }
        return try {
            Base64.getDecoder().decode(normalized)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
