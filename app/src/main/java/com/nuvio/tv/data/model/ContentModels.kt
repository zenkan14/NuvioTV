package com.nuvio.tv.data.model

import okhttp3.HttpUrl

data class LiveCategory(
    val id: String,
    val name: String?,
    val streamCount: Int?,
    val timeShiftCount: Int?,
    val downloadReference: String?,
    val iconUrl: HttpUrl?,
    val alternateIconUrl: HttpUrl?,
    val subcategoryCount: Int?
)

data class LiveSubCategory(
    val id: String,
    val parentCategoryId: String?,
    val name: String?,
    val flag: String?,
    val languageId: Int?
)

data class LiveChannel(
    val id: String,
    val categoryId: String?,
    val subCategoryId: String?,
    val channelName: String?,
    val sourceReference: String?,
    val isFavorite: Boolean?,
    val iconUrl: HttpUrl?,
    val languageId: Int?,
    val order: Int?,
    val prefix: String?,
    val replayDelay: Long?,
    val sourceSub: Int?,
    val timeShift: String?,
    val type: String?,
    val additional: String?
)

data class CatalogCategory(
    val id: String,
    val name: String?,
    val imageUrl: HttpUrl?,
    val contentReference: String?
)

data class Movie(
    val id: String,
    val name: String?,
    val favorite: Boolean?,
    val genre: String?,
    val coverUrl: HttpUrl?,
    val posterUrl: HttpUrl?,
    val thumbnailUrl: HttpUrl?
)

data class MovieDetails(
    val movie: Movie,
    val description: String?,
    val trailerReference: String?,
    val sourceReference: String?,
    val subtitles: List<Subtitle>
)

data class Series(
    val id: String,
    val name: String?,
    val favorite: Boolean?,
    val genre: String?,
    val coverUrl: HttpUrl?,
    val posterUrl: HttpUrl?,
    val thumbnailUrl: HttpUrl?,
    val seasonLabel: String?,
    val trailerReference: String?
)

data class Season(
    val id: String,
    val seriesId: String,
    val name: String?,
    val episodes: List<Episode>
)

data class Episode(
    val id: String,
    val episodeNumber: Int?,
    val name: String?,
    val sourceReference: String?,
    val subtitles: List<Subtitle>
)

data class Subtitle(
    val language: String?,
    val sourceReference: String?
)
