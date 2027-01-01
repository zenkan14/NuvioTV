package com.nuvio.tv.core.security.crypto

import java.security.SecureRandom
import javax.crypto.SecretKey

class KeyGenerator(
    private val secureRandom: SecureRandom = SecureRandom()
) {
    fun generateSecretKey(algorithm: String, keySizeBits: Int): SecretKey {
        require(algorithm.isNotBlank()) { "Algorithm must not be blank" }
        require(keySizeBits > 0) { "Key size must be positive" }

        return javax.crypto.KeyGenerator.getInstance(algorithm).run {
            init(keySizeBits, secureRandom)
            generateKey()
        }
    }
}
