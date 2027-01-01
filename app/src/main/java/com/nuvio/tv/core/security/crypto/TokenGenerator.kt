package com.nuvio.tv.core.security.crypto

/**
 * Protocol boundary for token issuance. Request and response bytes are opaque and defined
 * by the authorized backend contract; this module does not construct or parse token formats.
 */
fun interface TokenGenerator {
    suspend fun generate(backendDefinedRequest: ByteArray): ByteArray
}
