package com.nuvio.tv.core.security.crypto

class CryptoProvider(
    val keyGenerator: KeyGenerator,
    val hashGenerator: HashGenerator,
    val tokenGenerator: TokenGenerator,
    val deviceIdentity: DeviceIdentity
)
