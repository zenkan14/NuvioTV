package com.nuvio.tv.data.zina

import java.util.Locale

internal object MacAddress {
    const val FALLBACK = "02:00:00:00:00:00"

    private val format = Regex("[0-9A-F]{2}(:[0-9A-F]{2}){5}")

    fun normalize(value: String?): String? =
        value?.trim()?.uppercase(Locale.ROOT)?.takeIf(format::matches)
}
