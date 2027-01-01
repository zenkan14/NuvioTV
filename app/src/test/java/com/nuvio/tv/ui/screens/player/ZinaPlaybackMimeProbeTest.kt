package com.nuvio.tv.ui.screens.player

import androidx.media3.common.MimeTypes
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZinaPlaybackMimeProbeTest {
    private val zinaHeaders = mapOf("x-platform" to "android_live_tv_v4")

    @Test
    fun `probes unknown and default transport stream Zina types`() {
        assertTrue(PlayerPlaybackNetworking.shouldProbeZinaStreamMimeType(zinaHeaders, null))
        assertTrue(
            PlayerPlaybackNetworking.shouldProbeZinaStreamMimeType(
                zinaHeaders,
                MimeTypes.VIDEO_MP2T
            )
        )
    }

    @Test
    fun `does not look up external metadata for Zina provider-local ids`() {
        assertFalse(PlayerPlaybackNetworking.shouldLookupExternalMetadata(zinaHeaders))
        assertTrue(PlayerPlaybackNetworking.shouldLookupExternalMetadata(emptyMap()))
    }

    @Test
    fun `does not override explicit formats or probe non-Zina streams`() {
        assertFalse(
            PlayerPlaybackNetworking.shouldProbeZinaStreamMimeType(
                zinaHeaders,
                MimeTypes.APPLICATION_M3U8
            )
        )
        assertFalse(
            PlayerPlaybackNetworking.shouldProbeZinaStreamMimeType(
                emptyMap(),
                null
            )
        )
    }
}
