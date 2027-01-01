package com.nuvio.tv.data.mapper

import com.nuvio.tv.data.model.LiveChannel

data class LiveChannelFilter(
    val categoryId: String? = null,
    val subCategoryId: String? = null,
    val languageId: Int? = null,
    val query: String = "",
    val favoritesOnly: Boolean = false,
    val sourceOrder: Boolean = false
)

fun filterLiveChannels(
    channels: List<LiveChannel>,
    filter: LiveChannelFilter
): List<LiveChannel> {
    val query = filter.query.trim()
    val filtered = channels.filter { channel ->
        (filter.categoryId == null || channel.categoryId == filter.categoryId) &&
            (filter.subCategoryId == null || channel.subCategoryId == filter.subCategoryId) &&
            (filter.languageId == null || channel.languageId == filter.languageId) &&
            (!filter.favoritesOnly || channel.isFavorite == true) &&
            (query.isEmpty() || channel.channelName?.contains(query, ignoreCase = true) == true)
    }
    if (!filter.sourceOrder) return filtered

    return filtered.withIndex()
        .sortedWith(compareBy<IndexedValue<LiveChannel>>({ it.value.order ?: Int.MAX_VALUE }, { it.index }))
        .map { it.value }
}
