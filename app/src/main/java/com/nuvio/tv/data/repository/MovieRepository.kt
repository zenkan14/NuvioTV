package com.nuvio.tv.data.repository

import com.nuvio.tv.data.model.CatalogCategory
import com.nuvio.tv.data.model.Movie
import com.nuvio.tv.data.model.MovieDetails

interface MovieRepository {
    suspend fun categories(): ContentResult<List<CatalogCategory>>

    suspend fun catalog(categoryId: String?): ContentResult<List<Movie>>

    suspend fun details(movieId: String): ContentResult<MovieDetails>

    suspend fun recordPlayback(movieId: String, positionMs: Long): ContentResult<Unit>
}
