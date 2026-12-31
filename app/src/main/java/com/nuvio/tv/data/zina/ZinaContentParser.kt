package com.nuvio.tv.data.zina

import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.IOException
import java.net.URLDecoder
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
    val episodeNumber: Int? = null
)

internal data class ZinaVodSection(
    val listUrl: String?,
    val homeItems: List<ZinaCatalogEntry>
)

internal data class ZinaLoginPayload(
    val account: ZinaAccountDetails,
    val categories: List<ZinaCategory>,
    val movies: ZinaVodSection,
    val series: ZinaVodSection
)

internal object ZinaContentParser {
    fun parseLoginPayload(body: String?, moshi: Moshi): ZinaLoginPayload? {
        if (body.isNullOrBlank()) return null
        val root = parseJson(body, moshi) as? Map<*, *> ?: return null
        val data = root["data"] as? Map<*, *> ?: root
        val account = ZinaAccountDetailsParser.parse(body, moshi) ?: return null
        return ZinaLoginPayload(
            account = account,
            categories = parseCategories(data["category"] ?: root["category"]),
            movies = parseVodSection(data["movie"] ?: root["movie"]),
            series = parseVodSection(data["series"] ?: root["series"])
        )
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
            collectEntries(json, results)
            val distinct = results.distinctBy {
                "${it.title}\u0000${it.streamUrl.orEmpty()}\u0000${it.nextPageUrl.orEmpty()}"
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

    private fun parseCategories(value: Any?): List<ZinaCategory> =
        (value as? List<*>)?.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val id = map.firstString("id", "category_id", "categoryId") ?: return@mapNotNull null
            val name = map.firstString("name", "title", "category_name") ?: return@mapNotNull null
            ZinaCategory(
                id = id,
                name = name,
                count = map["countStreamOn"].toIntOrNull()
                    ?: map["count_stream_on"].toIntOrNull()
                    ?: map["count"].toIntOrNull(),
                downloadUrl = map.firstString("download", "download-v2", "url", "link")
                    ?.takeIf(::isHttpUrl),
                iconUrl = map.firstString("icon", "image", "logo")
            )
        }.orEmpty()

    private fun parseVodSection(value: Any?): ZinaVodSection {
        val map = value as? Map<*, *> ?: return ZinaVodSection(null, parseEntries(value))
        val listValue = map["movie-list"] ?: map["series-list"] ?: map["list"]
        val homeValue = map["movie-home"] ?: map["series-home"] ?: map["home"]
        val listUrl = endpointUrl(listValue)
        val listEntries = if (listValue is List<*> || listValue is Map<*, *>) {
            parseEntries(listValue)
        } else {
            emptyList()
        }
        return ZinaVodSection(
            listUrl = listUrl,
            homeItems = (parseEntries(homeValue) + listEntries).distinctBy {
                "${it.title}\u0000${it.streamUrl.orEmpty()}\u0000${it.nextPageUrl.orEmpty()}"
            }
        )
    }

    private fun endpointUrl(value: Any?): String? = when (value) {
        is String -> value.trim().takeIf(::isHttpUrl)
        is Map<*, *> -> value.firstString("link", "url", "download")?.takeIf(::isHttpUrl)
        is List<*> -> value.firstNotNullOfOrNull(::endpointUrl)
        else -> null
    }

    private fun parseEntries(value: Any?): List<ZinaCatalogEntry> {
        val entries = ArrayList<ZinaCatalogEntry>()
        collectEntries(value, entries)
        return entries.distinctBy {
            "${it.title}\u0000${it.streamUrl.orEmpty()}\u0000${it.nextPageUrl.orEmpty()}"
        }
    }

    private fun collectEntries(value: Any?, output: MutableList<ZinaCatalogEntry>) {
        when (value) {
            is Map<*, *> -> {
                entryFrom(value)?.let(output::add)
                value.values.forEach { child ->
                    if (child is Map<*, *> || child is List<*>) collectEntries(child, output)
                }
            }
            is List<*> -> value.forEach { collectEntries(it, output) }
        }
    }

    private fun entryFrom(map: Map<*, *>): ZinaCatalogEntry? {
        val id = map.firstString("id", "channel_id", "movie_id", "series_id", "episode_id")
        val title = map.firstString(
            "channel_name", "name", "title", "movie_name", "series_name", "episode_name", "label"
        )
        val image = map.firstString("icon", "image", "poster", "thumbnail", "logo", "cover")
        val urlKeys = listOf("stream_url", "play_url", "channel_url", "url", "stream", "file", "source", "link", "download")
        var streamUrl: String? = null
        var nextPageUrl: String? = null
        for (key in urlKeys) {
            val raw = map.firstString(key) ?: continue
            val normalized = normalizePlayableUrl(raw)
            if (normalized != null && !isContentListUrl(raw)) {
                streamUrl = normalized
                break
            }
            if (nextPageUrl == null && isHttpUrl(raw)) nextPageUrl = raw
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
                    ?.let(::normalizePlayableUrl)
                    ?.let { streamUrl = it }
            }
        }
        if (streamUrl == null && nextPageUrl == null) return null
        val resolvedTitle = title?.takeIf(String::isNotBlank)
            ?: streamUrl?.substringAfterLast('/')?.takeIf(String::isNotBlank)
            ?: "Untitled"
        return ZinaCatalogEntry(
            id = id,
            title = resolvedTitle,
            streamUrl = streamUrl,
            nextPageUrl = nextPageUrl,
            imageUrl = image,
            seasonNumber = map.firstString("season", "season_number", "seasonNumber")?.toIntOrNull(),
            episodeNumber = map.firstString("episode", "episode_number", "episodeNumber")?.toIntOrNull()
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
                candidates += URLDecoder.decode(raw, StandardCharsets.UTF_8.name()).trim()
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

    private fun isContentListUrl(value: String): Boolean {
        if (!isHttpUrl(value)) return false
        val lower = value.lowercase()
        val path = lower.substringBefore('?').substringBefore('#').trimEnd('/')
        val isVodList = path.contains("/get-download-link/") &&
            (path.endsWith("/movie") || path.endsWith("/series"))
        return path.contains("/content/") ||
            isVodList ||
            Regex("[?&]content=").containsMatchIn(lower)
    }

    private fun isHttpUrl(value: String): Boolean =
        value.startsWith("http://", ignoreCase = true) ||
            value.startsWith("https://", ignoreCase = true)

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

    private fun Any?.toIntOrNull(): Int? = when (this) {
        is Number -> toInt()
        is String -> try {
            java.lang.Integer.parseInt(trim())
        } catch (_: NumberFormatException) {
            null
        }
        else -> null
    }
}
