package com.nuvio.tv.core.security.crypto

/**
 * Supplies the identity selected by the approved Zen TV enrollment/backend policy.
 * The identity source and representation are intentionally not selected here.
 */
fun interface DeviceIdentity {
    fun currentIdentity(): ByteArray
}
