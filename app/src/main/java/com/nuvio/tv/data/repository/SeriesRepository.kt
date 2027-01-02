package com.nuvio.tv.data.repository

import com.nuvio.tv.data.model.CatalogCategory
import com.nuvio.tv.data.model.Episode
import com.nuvio.tv.data.model.Season
import com.nuvio.tv.data.model.Series

interface SeriesRepository {
    suspend fun categories(): ContentResult<List<CatalogCategory>>

    suspend fun catalog(categoryId: String?): ContentResult<List<Series>>

    suspend fun details(seriesId: String): ContentResult<Series>

    suspend fun seasons(seriesId: String): ContentResult<List<Season>>

    suspend fun episodes(seriesId: String, seasonId: String): ContentResult<List<Episode>>

    suspend fun recordPlayback(episodeId: String, positionMs: Long): ContentResult<Unit>
}
