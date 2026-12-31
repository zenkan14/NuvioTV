package com.nuvio.tv.data.zina

import com.nuvio.tv.BuildConfig
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

internal object ZinaTokenDecoder {
    fun decodeApiResponse(body: String): String = decodeApiResponse(
        body = body,
        keyText = BuildConfig.ZINA_RESPONSE_AES_KEY,
        ivText = BuildConfig.ZINA_RESPONSE_AES_IV
    )

    internal fun decodeApiResponse(body: String, keyText: String, ivText: String): String {
        val trimmed = body.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) return body
        return decodeConfiguredToken(
            token = trimmed,
            keyText = keyText,
            ivText = ivText
        ) ?: body
    }

    fun decodeKeyLogin(token: String): String? =
        decodeConfiguredToken(
            token = token,
            keyText = BuildConfig.ZINA_KEY_LOGIN_AES_KEY,
            ivText = BuildConfig.ZINA_KEY_LOGIN_AES_IV
        )

    fun decodeContentToken(token: String, sessionSuffix: String? = null): String? {
        val suffix = sessionSuffix?.takeIf { it.length == SESSION_SUFFIX_LENGTH }
        if (suffix != null) {
            decodeSessionToken(
                token = token,
                sessionSuffix = suffix,
                keyPrefix = BuildConfig.ZINA_TOKEN_AES_KEY,
                ivPrefix = BuildConfig.ZINA_TOKEN_AES_IV
            )?.let { return it }
        }
        decodeConfiguredToken(
            token = token,
            keyText = BuildConfig.ZINA_KEY_LOGIN_AES_KEY,
            ivText = BuildConfig.ZINA_KEY_LOGIN_AES_IV
        )?.let { return it }
        return decodeConfiguredToken(
            token = token,
            keyText = BuildConfig.ZINA_TOKEN_AES_KEY,
            ivText = BuildConfig.ZINA_TOKEN_AES_IV
        )
    }

    internal fun decodeSessionToken(
        token: String,
        sessionSuffix: String,
        keyPrefix: String,
        ivPrefix: String
    ): String? {
        if (sessionSuffix.length != SESSION_SUFFIX_LENGTH) return null
        val key = (keyPrefix + sessionSuffix).toByteArray(StandardCharsets.UTF_8)
        val iv = (ivPrefix + sessionSuffix).toByteArray(StandardCharsets.UTF_8)
        return decodeToken(token, key, iv)
    }

    internal fun decodeConfiguredToken(token: String, keyText: String, ivText: String): String? {
        val keys = configuredSecretCandidates(keyText)
            .filter { it.size in AES_KEY_LENGTHS }
        val ivs = configuredSecretCandidates(ivText)
            .filter { it.size == AES_BLOCK_SIZE }
        if (keys.isEmpty() || ivs.isEmpty()) return null
        for (key in keys) {
            for (iv in ivs) {
                decodeToken(token, key, iv)?.let { return it }
            }
        }
        return null
    }

    internal fun decodeToken(token: String, key: ByteArray, iv: ByteArray): String? {
        if (key.size !in AES_KEY_LENGTHS || iv.size != AES_BLOCK_SIZE) return null
        val encoded = decodeTokenBytes(token) ?: return null
        if (encoded.isEmpty() || encoded.size % AES_BLOCK_SIZE != 0) return null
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

    internal fun looksLikeEncryptedToken(token: String): Boolean {
        val bytes = decodeTokenBytes(token) ?: return false
        return bytes.size >= AES_BLOCK_SIZE && bytes.size % AES_BLOCK_SIZE == 0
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

    private fun configuredSecretCandidates(value: String): List<ByteArray> {
        val normalized = value.trim()
        if (normalized.isEmpty()) return emptyList()

        if (normalized.startsWith("hex:", ignoreCase = true)) {
            return decodeHex(normalized.substringAfter(':'))?.let(::listOf).orEmpty()
        }
        if (normalized.startsWith("base64:", ignoreCase = true)) {
            return decodeBase64(normalized.substringAfter(':'))?.let(::listOf).orEmpty()
        }

        val candidates = ArrayList<ByteArray>()
        candidates += normalized.toByteArray(StandardCharsets.UTF_8)
        val hexValue = normalized.removePrefix("0x").removePrefix("0X")
        if (hexValue.length % 2 == 0 && hexValue.matches(Regex("[0-9a-fA-F]+"))) {
            decodeHex(hexValue)?.let(candidates::add)
        }
        decodeBase64(normalized)?.let(candidates::add)
        return candidates.fold(mutableListOf<ByteArray>()) { unique, candidate ->
            if (unique.none { it.contentEquals(candidate) }) unique += candidate
            unique
        }
    }

    private fun decodeHex(value: String): ByteArray? {
        if (value.isEmpty() || value.length % 2 != 0 || !value.matches(Regex("[0-9a-fA-F]+"))) {
            return null
        }
        return value.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    private fun decodeBase64(value: String): ByteArray? = try {
        Base64.getDecoder().decode(value)
    } catch (_: IllegalArgumentException) {
        null
    }

    private const val AES_BLOCK_SIZE = 16
    private const val SESSION_SUFFIX_LENGTH = 8
    private val AES_KEY_LENGTHS = setOf(16, 24, 32)
}
