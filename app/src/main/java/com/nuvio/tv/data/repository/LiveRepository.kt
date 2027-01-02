package com.nuvio.tv.data.repository

import com.nuvio.tv.data.model.LiveCategory
import com.nuvio.tv.data.model.LiveChannel
import com.nuvio.tv.data.model.LiveSubCategory

interface LiveRepository {
    suspend fun categories(): ContentResult<List<LiveCategory>>

    suspend fun subcategories(categoryId: String): ContentResult<List<LiveSubCategory>>

    suspend fun channels(
        categoryId: String?,
        subCategoryId: String?
    ): ContentResult<List<LiveChannel>>

    suspend fun setFavorite(channelId: String, favorite: Boolean): ContentResult<Unit>

    suspend fun favoriteChannels(): ContentResult<List<LiveChannel>>

    suspend fun recentlyWatched(limit: Int): ContentResult<List<LiveChannel>>

    suspend fun recordPlayback(channelId: String): ContentResult<Unit>
}
