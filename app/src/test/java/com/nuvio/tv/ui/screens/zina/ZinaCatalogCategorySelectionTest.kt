package com.nuvio.tv.ui.screens.zina

import com.nuvio.tv.data.zina.ZinaCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class ZinaCatalogCategorySelectionTest {
    @Test
    fun `initial category skips empty favorites when populated categories exist`() {
        val favorites = ZinaCategory("65536", "Favorites", 0, "http://stream.example/favorites", null)
        val sports = ZinaCategory("47", "Sport", 598, "http://stream.example/sport", null)

        assertEquals(sports, initialLiveCategory(listOf(favorites, sports)))
    }

    @Test
    fun `initial category uses an unknown-count category before an empty one`() {
        val favorites = ZinaCategory("65536", "Favorites", 0, "http://stream.example/favorites", null)
        val unknown = ZinaCategory("1", "News", null, "http://stream.example/news", null)

        assertEquals(unknown, initialLiveCategory(listOf(favorites, unknown)))
    }
}
