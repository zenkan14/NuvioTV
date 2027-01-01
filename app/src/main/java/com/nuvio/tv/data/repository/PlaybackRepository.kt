package com.nuvio.tv.data.repository

import com.nuvio.tv.data.model.Subtitle
import okhttp3.HttpUrl

data class AuthorizedPlaybackSource(
    val url: HttpUrl,
    val mimeType: String?,
    val requestHeaders: Map<String, String>,
    val subtitles: List<Subtitle>
)

data class ResolvedPlaybackSource(
    val url: HttpUrl,
    val mimeType: String?,
    val requestHeaders: Map<String, String>,
    val subtitles: List<Subtitle>
)

fun interface StreamResolver {
    suspend fun resolve(source: AuthorizedPlaybackSource): ContentResult<ResolvedPlaybackSource>
}

interface PlaybackRepository {
    suspend fun resolve(source: AuthorizedPlaybackSource): ContentResult<ResolvedPlaybackSource>
}
