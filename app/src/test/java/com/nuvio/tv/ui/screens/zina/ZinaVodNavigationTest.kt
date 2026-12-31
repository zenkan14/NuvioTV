package com.nuvio.tv.ui.screens.zina

import com.nuvio.tv.data.zina.ZinaCatalogEntry
import com.nuvio.tv.data.zina.ZinaVodSection
import org.junit.Assert.assertEquals
import org.junit.Test

class ZinaVodNavigationTest {
    @Test
    fun `home categories and all items link remain available`() {
        val homeLink = "http://validate.example/get-download-link/v6/movie?popular=1"
        val listLink = "http://validate.example/get-download-link/v6/movie"
        val section = ZinaVodSection(
            listUrl = listLink,
            homeItems = listOf(
                ZinaCatalogEntry(
                    id = null,
                    title = "Popular",
                    streamUrl = null,
                    nextPageUrl = homeLink,
                    imageUrl = null
                )
            )
        )

        val navigationItems = vodHomeNavigationItems(section, "All movies")

        assertEquals(listOf("Popular", "All movies"), navigationItems.map { it.title })
        assertEquals(homeLink, navigationItems[0].nextPageUrl)
        assertEquals(listLink, navigationItems[1].nextPageUrl)
    }
}
