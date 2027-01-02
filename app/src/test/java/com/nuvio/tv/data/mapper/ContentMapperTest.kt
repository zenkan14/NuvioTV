package com.nuvio.tv.data.mapper

import com.nuvio.tv.data.model.LiveChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ContentMapperTest {

    @Test
    fun `blank or malformed image URLs are dropped`() {
        assertNull(ContentMapper.imageUrl(null))
        assertNull(ContentMapper.imageUrl("  "))
        assertNull(ContentMapper.imageUrl("not a URL"))
        assertEquals("https://images.example/poster.jpg", ContentMapper.imageUrl("https://images.example/poster.jpg")?.toString())
    }

    @Test
    fun `missing stable identifiers fail explicitly`() {
        assertThrows(MissingContentIdException::class.java) {
            ContentMapper.requireStableId("  ")
        }
    }

    @Test
    fun `stable duplicate filtering keeps first item and accepts empty input`() {
        assertEquals(emptyList<String>(), ContentMapper.distinctByStableId(emptyList<String>()) { it })
        assertEquals(listOf("first", "second"), ContentMapper.distinctByStableId(listOf("first", "second", "first")) { it })
    }

    @Test
    fun `live channel filtering combines category language favorites and text`() {
        val channels = listOf(
            channel(id = "one", name = "News HD", category = "news", language = 1, favorite = true),
            channel(id = "two", name = "News Plus", category = "news", language = 2, favorite = false),
            channel(id = "three", name = "Sports", category = "sports", language = 1, favorite = true)
        )

        assertEquals(
            listOf("one"),
            filterLiveChannels(
                channels,
                LiveChannelFilter(categoryId = "news", languageId = 1, query = "news", favoritesOnly = true)
            ).map(LiveChannel::id)
        )
    }

    private fun channel(
        id: String,
        name: String,
        category: String,
        language: Int,
        favorite: Boolean
    ) = LiveChannel(
        id = id,
        categoryId = category,
        subCategoryId = null,
        channelName = name,
        sourceReference = null,
        isFavorite = favorite,
        iconUrl = null,
        languageId = language,
        order = null,
        prefix = null,
        replayDelay = null,
        sourceSub = null,
        timeShift = null,
        type = null,
        additional = null
    )
}
