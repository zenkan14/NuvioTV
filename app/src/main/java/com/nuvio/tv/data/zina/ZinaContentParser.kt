package com.nuvio.tv.data.zina

import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.Base64

internal data class ZinaCategory(
    val id: String,
    val name: String,
    val count: Int?,
    val downloadUrl: String?,
    val iconUrl: String?
)

internal data class ZinaCatalogEntry(
    val id: String?,
    val title: String,
    val streamUrl: String?,
    val nextPageUrl: String?,
    val imageUrl: String?,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val unresolvedLink: String? = null,
    val unresolvedLinkIsPlayback: Boolean = false
)

internal data class ZinaVodSection(
    val listUrl: String?,
    val homeItems: List<ZinaCatalogEntry>
)

internal data class ZinaLoginPayload(
    val account: ZinaAccountDetails,
    val keyLogin: String?,
    val categories: List<ZinaCategory>,
    val movies: ZinaVodSection,
    val series: ZinaVodSection
)

internal object ZinaContentParser {
    private val nestedObjectKeys = listOf("data", "response", "result", "payload")

    fun parseLoginPayload(body: String?, moshi: Moshi): ZinaLoginPayload? {
        if (body.isNullOrBlank()) return null
        val parsed = parseJson(body, moshi)
        val root = parsed as? Map<*, *>
            ?: (parsed as? String)?.let { parseJson(it, moshi) as? Map<*, *> }
            ?: return null
        val candidates = nestedMaps(root, moshi)
        val account = ZinaAccountDetailsParser.parse(body, moshi) ?: return null
        return ZinaLoginPayload(
            account = account,
            keyLogin = candidates.firstString("key_login", "keyLogin"),
            categories = parseCategories(
                candidates.firstValue("category", "categories", "live_tv", "live", "channels"),
                moshi
            ),
            movies = parseVodSection(
                candidates.firstValue("movie", "movies", "movie_list", "movie_list_url"),
                moshi
            ),
            series = parseVodSection(
                candidates.firstValue("series", "tv_series", "series_list", "series_list_url"),
                moshi
            )
        )
    }

    private fun nestedMaps(root: Map<*, *>, moshi: Moshi): List<Map<*, *>> {
        val candidates = mutableListOf(root)
        var index = 0
        while (index < candidates.size && candidates.size < MAX_NESTED_OBJECTS) {
            val current = candidates[index++]
            nestedObjectKeys.forEach { key ->
                val nested = when (val value = current[key]) {
                    is Map<*, *> -> value
                    is String -> parseJson(value, moshi) as? Map<*, *>
                    else -> null
                }
                if (nested != null) candidates += nested
            }
        }
        return candidates
    }

    fun parseContentPage(body: String?, moshi: Moshi, defaultTitle: String): List<ZinaCatalogEntry> {
        if (body.isNullOrBlank()) return emptyList()
        val trimmed = body.trim()
        if (trimmed.startsWith("#EXTM3U", ignoreCase = true) || trimmed.startsWith("#EXTINF")) {
            return parseM3u(trimmed, defaultTitle)
        }
        val json = parseJson(trimmed, moshi)
        if (json != null) {
            val results = ArrayList<ZinaCatalogEntry>()
            collectEntries(json, results, moshi)
            val distinct = results.distinctBy {
                "${it.title}\u0000${it.streamUrl.orEmpty()}\u0000${it.nextPageUrl.orEmpty()}\u0000${it.unresolvedLink.orEmpty()}"
            }
            if (distinct.isNotEmpty()) return distinct
            normalizePlayableUrl(trimmed)?.let {
                return listOf(ZinaCatalogEntry(null, defaultTitle, it, null, null))
            }
        }
        val textUrl = trimmed.lineSequence()
            .map(String::trim)
            .firstOrNull { normalizePlayableUrl(it) != null }
        return textUrl?.let {
            listOf(ZinaCatalogEntry(null, defaultTitle, normalizePlayableUrl(it), null, null))
        }.orEmpty()
    }

    private fun parseJson(body: String, moshi: Moshi): Any? = try {
        moshi.adapter(Any::class.java).fromJson(body)
    } catch (_: IOException) {
        null
    } catch (_: JsonDataException) {
        null
    }

    private fun parseCategories(value: Any?, moshi: Moshi): List<ZinaCategory> = when (value) {
        is List<*> -> value.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val id = map.firstString("id", "category_id", "categoryId") ?: return@mapNotNull null
            val name = map.firstString("name", "title", "category_name") ?: return@mapNotNull null
            ZinaCategory(
                id = id,
                name = name,
                count = map["countStreamOn"].toIntOrNull()
                    ?: map["count_stream_on"].toIntOrNull()
                    ?: map["count"].toIntOrNull(),
                downloadUrl = map.firstString("download", "download-v2", "url", "link"),
                iconUrl = map.firstString("icon", "image", "logo")
            )
        }
        is Map<*, *> -> parseCategories(value.firstValue("items", "list", "data", "category", "categories"), moshi)
        is String -> parseJson(value, moshi)?.let { parseCategories(it, moshi) }.orEmpty()
        else -> emptyList()
    }

    private fun parseVodSection(value: Any?, moshi: Moshi): ZinaVodSection {
        val map = value as? Map<*, *>
        if (map == null) {
            val listUrl = (value as? String)?.let(::endpointUrl)
            return ZinaVodSection(
                listUrl = listUrl,
                homeItems = if (listUrl == null) parseEntries(value, moshi) else emptyList()
            )
        }
        val listValue = map.firstValue(
            "movie-list", "movie_list", "movieList",
            "series-list", "series_list", "seriesList", "list"
        )
        val homeValue = map.firstValue(
            "movie-home", "movie_home", "movieHome",
            "series-home", "series_home", "seriesHome", "home", "categories"
        )
        val listUrl = endpointUrl(listValue)
        val listEntries = if (listValue is List<*> || listValue is Map<*, *>) {
            parseEntries(listValue, moshi)
        } else {
            emptyList()
        }
        return ZinaVodSection(
            listUrl = listUrl,
            homeItems = (parseEntries(homeValue, moshi) + listEntries).distinctBy {
                "${it.title}\u0000${it.streamUrl.orEmpty()}\u0000${it.nextPageUrl.orEmpty()}"
            }
        )
    }

    private fun endpointUrl(value: Any?): String? = when (value) {
        is String -> value.trim().takeIf(String::isNotBlank)
        is Map<*, *> -> value.firstString("link", "url", "download")
        is List<*> -> value.firstNotNullOfOrNull(::endpointUrl)
        else -> null
    }

    private fun parseEntries(value: Any?, moshi: Moshi): List<ZinaCatalogEntry> {
        val entries = ArrayList<ZinaCatalogEntry>()
        collectEntries(value, entries, moshi)
        return entries.distinctBy {
            "${it.title}\u0000${it.streamUrl.orEmpty()}\u0000${it.nextPageUrl.orEmpty()}\u0000${it.unresolvedLink.orEmpty()}"
        }
    }

    fun resolveLinks(
        entries: List<ZinaCatalogEntry>,
        resolve: (String) -> String?
    ): List<ZinaCatalogEntry> = entries.map { entry ->
        val unresolvedLink = entry.unresolvedLink ?: return@map entry
        val resolved = resolve(unresolvedLink)?.let(::normalizePlayableUrl)
            ?: return@map entry.copy(nextPageUrl = entry.nextPageUrl ?: unresolvedLink)
        if (entry.unresolvedLinkIsPlayback || !isContentListUrl(resolved)) {
            entry.copy(
                streamUrl = resolved,
                nextPageUrl = null,
                unresolvedLink = null,
                unresolvedLinkIsPlayback = false
            )
        } else {
            entry.copy(
                streamUrl = null,
                nextPageUrl = resolved,
                unresolvedLink = null,
                unresolvedLinkIsPlayback = false
            )
        }
    }

    private fun collectEntries(value: Any?, output: MutableList<ZinaCatalogEntry>, moshi: Moshi) {
        when (value) {
            is Map<*, *> -> {
                entryFrom(value)?.let(output::add)
                value.values.forEach { child ->
                    collectEntries(child, output, moshi)
                }
            }
            is List<*> -> value.forEach { collectEntries(it, output, moshi) }
            is String -> {
                val trimmed = value.trim()
                if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                    parseJson(trimmed, moshi)?.let { collectEntries(it, output, moshi) }
                }
            }
        }
    }

    private fun entryFrom(map: Map<*, *>): ZinaCatalogEntry? {
        val id = map.firstString("id", "channel_id", "movie_id", "series_id", "episode_id")
        val title = map.firstString(
            "channel_name", "name", "title", "movie_name", "series_name", "episode_name", "label"
        )
        val image = map.firstString("icon", "image", "poster", "thumbnail", "logo", "cover")
        val urlKeys = listOf(
            "stream_url", "streamUrl", "play_url", "playUrl",
            "channel_url", "channelUrl", "movie_url", "movieUrl",
            "series_url", "seriesUrl", "episode_url", "episodeUrl",
            "url", "stream", "file", "source", "link", "download", "download_url"
        )
        var streamUrl: String? = null
        var nextPageUrl: String? = null
        var unresolvedLink: String? = null
        var unresolvedLinkIsPlayback = false
        val playbackKeys = setOf(
            "stream_url", "streamUrl", "play_url", "playUrl",
            "channel_url", "channelUrl", "movie_url", "movieUrl",
            "series_url", "seriesUrl", "episode_url", "episodeUrl",
            "url", "stream", "file", "source"
        )
        val hasEpisodeMetadata = listOf("episode", "episode_number", "episodeNumber", "episode_id")
            .any(map::containsKey)
        for (key in urlKeys) {
            val raw = map.firstString(key) ?: continue
            if (!map.firstString("prefix").isNullOrBlank() &&
                (key == "channel_url" || key == "channelUrl")
            ) {
                continue
            }
            val normalized = normalizePlayableUrl(raw)
            val isPlaybackLink = key in playbackKeys ||
                (hasEpisodeMetadata && key in setOf("link", "download", "download_url"))
            if (normalized != null && (isPlaybackLink || !isContentListUrl(normalized))) {
                streamUrl = normalized
                break
            }
            if (nextPageUrl == null && isHttpUrl(raw)) nextPageUrl = raw
            if (unresolvedLink == null && !isHttpUrl(raw)) {
                unresolvedLink = raw
                unresolvedLinkIsPlayback = isPlaybackLink
            }
        }
        if (streamUrl == null) {
            val baseUrl = map.firstString("channel_url", "domain")
            val prefix = map.firstString("prefix")
            if (!baseUrl.isNullOrBlank() && !prefix.isNullOrBlank()) {
                baseUrl.toHttpUrlOrNull()
                    ?.newBuilder()
                    ?.setQueryParameter("prefix", prefix)
                    ?.build()
                    ?.toString()
                    ?.let { streamUrl = it }
            }
        }
        if (streamUrl == null && nextPageUrl == null && unresolvedLink == null) return null
        if (nextPageUrl == null && unresolvedLink != null) nextPageUrl = unresolvedLink
        val resolvedTitle = title?.takeIf(String::isNotBlank)
            ?: streamUrl?.substringAfterLast('/')?.takeIf(String::isNotBlank)
            ?: "Untitled"
        return ZinaCatalogEntry(
            id = id,
            title = resolvedTitle,
            streamUrl = streamUrl,
            nextPageUrl = nextPageUrl,
            imageUrl = image,
            seasonNumber = map.firstValue("season", "season_number", "seasonNumber").toIntOrNull(),
            episodeNumber = map.firstValue("episode", "episode_number", "episodeNumber").toIntOrNull(),
            unresolvedLink = unresolvedLink,
            unresolvedLinkIsPlayback = unresolvedLinkIsPlayback
        )
    }

    private fun parseM3u(body: String, defaultTitle: String): List<ZinaCatalogEntry> {
        val results = ArrayList<ZinaCatalogEntry>()
        var pendingTitle: String? = null
        body.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val displayName = line.substringAfterLast(',', "").trim()
                    val tvgName = Regex("""tvg-name="([^"]+)"""", RegexOption.IGNORE_CASE)
                        .find(line)?.groupValues?.getOrNull(1)
                    pendingTitle = displayName.takeIf(String::isNotBlank)
                        ?: tvgName?.takeIf(String::isNotBlank)
                        ?: defaultTitle
                }
                line.startsWith("#") || line.isBlank() -> Unit
                normalizePlayableUrl(line) != null -> {
                    val url = normalizePlayableUrl(line) ?: return@forEach
                    results += ZinaCatalogEntry(
                        id = null,
                        title = pendingTitle ?: defaultTitle,
                        streamUrl = url,
                        nextPageUrl = null,
                        imageUrl = null
                    )
                    pendingTitle = null
                }
            }
        }
        return results
    }

    private fun normalizePlayableUrl(raw: String): String? {
        val candidates = ArrayList<String>()
        candidates += raw.trim().trim('"', '\'')
        if (raw.contains('%')) {
            try {
                candidates += decodeQueryComponentPreservingPlus(raw).trim()
            } catch (_: IllegalArgumentException) {
                // Malformed percent escapes are ignored; the original value is still checked.
            }
        }
        for (candidate in candidates) {
            if (isPlayableUrl(candidate)) return candidate
            val decoded = decodeBase64Url(candidate)
            if (decoded != null && isPlayableUrl(decoded)) return decoded
        }
        return null
    }

    private fun decodeBase64Url(value: String): String? {
        if (value.startsWith("http", ignoreCase = true) || value.length < 12) return null
        val decoders = listOf<(String) -> ByteArray>(
            { Base64.getUrlDecoder().decode(it) },
            { Base64.getDecoder().decode(it) },
            { Base64.getDecoder().decode(it.replace('.', '+').replace('_', '/').replace('-', '=')) }
        )
        for (decode in decoders) {
            try {
                val bytes = decode(value)
                val text = bytes.toString(StandardCharsets.UTF_8).trim()
                if (isPlayableUrl(text)) return text
            } catch (_: IllegalArgumentException) {
                // Try the next safe Base64 alphabet.
            }
        }
        return null
    }

    private fun isPlayableUrl(value: String): Boolean =
        listOf("http://", "https://", "rtmp://", "rtsp://")
            .any { value.startsWith(it, ignoreCase = true) }

    internal fun isContentListUrl(value: String): Boolean {
        if (!isHttpUrl(value)) return false
        val lower = value.lowercase()
        val path = lower.substringBefore('?').substringBefore('#').trimEnd('/')
        val isVodList = path.contains("/get-download-link/") &&
            (path.endsWith("/movie") || path.endsWith("/series"))
        return path.contains("/content/") ||
            isVodList ||
            Regex("[?&]content=").containsMatchIn(lower)
    }

    internal fun isHttpUrl(value: String): Boolean =
        value.startsWith("http://", ignoreCase = true) ||
            value.startsWith("https://", ignoreCase = true)

    internal fun normalizeLink(value: String): String? = normalizePlayableUrl(value)

    private fun Map<*, *>.firstString(vararg keys: String): String? {
        for (key in keys) {
            val value = when (val field = this[key]) {
                is String -> field.trim()
                is Number -> field.toString()
                else -> null
            }
            if (!value.isNullOrBlank()) return value
        }
        return null
    }

    private fun Map<*, *>.firstValue(vararg keys: String): Any? =
        keys.firstNotNullOfOrNull { this[it] }

    private fun List<Map<*, *>>.firstString(vararg keys: String): String? =
        firstNotNullOfOrNull { it.firstString(*keys) }

    private fun List<Map<*, *>>.firstValue(vararg keys: String): Any? =
        firstNotNullOfOrNull { it.firstValue(*keys) }

    private fun Any?.toIntOrNull(): Int? = when (this) {
        is Number -> toInt()
        is String -> try {
            java.lang.Integer.parseInt(trim())
        } catch (_: NumberFormatException) {
            null
        }
        else -> null
    }

    private const val MAX_NESTED_OBJECTS = 32
}
