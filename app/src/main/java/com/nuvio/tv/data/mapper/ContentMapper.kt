package com.nuvio.tv.data.mapper

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object ContentMapper {
    fun stableId(value: String?): String? = value?.trim()?.takeIf(String::isNotEmpty)

    fun requireStableId(value: String?): String = stableId(value) ?: throw MissingContentIdException()

    fun imageUrl(value: String?): HttpUrl? = value
        ?.trim()
        ?.takeIf(String::isNotEmpty)
        ?.toHttpUrlOrNull()

    fun <T, K> distinctByStableId(items: Iterable<T>, id: (T) -> K): List<T> {
        val seen = HashSet<K>()
        return items.filter { seen.add(id(it)) }
    }
}

class MissingContentIdException : IllegalArgumentException("Required content identifier is missing")
