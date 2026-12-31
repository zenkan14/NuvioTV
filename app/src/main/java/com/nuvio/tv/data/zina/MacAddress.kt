package com.nuvio.tv.data.zina

import java.util.Locale

internal object MacAddress {
    const val FALLBACK = "02:00:00:00:00:00"

    private val compactFormat = Regex("[0-9A-F]{12}")
    private val separatedFormat = Regex("[0-9A-F]{2}([:-][0-9A-F]{2}){5}")

    fun normalize(value: String?): String? {
        val uppercase = value?.trim()?.uppercase(Locale.ROOT) ?: return null
        if (!compactFormat.matches(uppercase) && !separatedFormat.matches(uppercase)) return null
        return uppercase.replace(":", "").replace("-", "").lowercase(Locale.ROOT)
    }

    fun display(value: String): String =
        normalize(value)?.uppercase(Locale.ROOT)?.chunked(2)?.joinToString(":") ?: value

    fun savedAddresses(serialized: String?, legacyAddress: String?): List<String> {
        val addresses = serialized.orEmpty()
            .lineSequence()
            .mapNotNull(::normalize)
            .distinct()
            .toList()
        return addresses.ifEmpty { listOfNotNull(normalize(legacyAddress)) }
    }

    fun resolveSavedAddress(addresses: List<String>, selectedAddress: String?): String {
        return configuredAddress(addresses, selectedAddress) ?: FALLBACK
    }

    fun configuredAddress(addresses: List<String>, selectedAddress: String?): String? {
        val validAddresses = addresses.mapNotNull(::normalize).distinct()
        return normalize(selectedAddress)?.takeIf(validAddresses::contains)
            ?: validAddresses.firstOrNull()
    }
}
