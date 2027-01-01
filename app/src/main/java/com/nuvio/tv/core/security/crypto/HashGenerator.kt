package com.nuvio.tv.core.security.crypto

class HashGenerator {
    fun digest(algorithm: String, input: ByteArray): ByteArray {
        require(algorithm.isNotBlank()) { "Algorithm must not be blank" }
        return java.security.MessageDigest.getInstance(algorithm).digest(input)
    }
}
