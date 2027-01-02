package com.nuvio.tv

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.nuvio.tv.ui.screens.settings.ZinaMacAddressSettingsCard
import com.nuvio.tv.ui.screens.zina.ZinaCatalogScreen
import com.nuvio.tv.ui.screens.zina.ZinaCatalogSection
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ZenTvActivity : androidx.activity.ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NuvioTheme {
                var section by rememberSaveable { mutableStateOf(ZinaCatalogSection.LIVE_TV) }
                var showZinaSettings by rememberSaveable { mutableStateOf(false) }
                var playback by remember { mutableStateOf<ZenPlayback?>(null) }

                BackHandler(enabled = playback != null || showZinaSettings) {
                    if (playback != null) {
                        playback = null
                    } else {
                        showZinaSettings = false
                    }
                }
                if (playback == null) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            modifier = Modifier.padding(start = 24.dp, top = 18.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                ZinaCatalogSection.LIVE_TV to R.string.zina_live_tv,
                                ZinaCatalogSection.MOVIES to R.string.zina_movies,
                                ZinaCatalogSection.SERIES to R.string.zina_series
                            ).forEach { (tab, label) ->
                                if (section == tab) {
                                    Button(onClick = {
                                        section = tab
                                        showZinaSettings = false
                                    }) {
                                        Text(stringResource(label))
                                    }
                                } else {
                                    OutlinedButton(onClick = {
                                        section = tab
                                        showZinaSettings = false
                                    }) {
                                        Text(stringResource(label))
                                    }
                                }
                            }
                            if (showZinaSettings) {
                                Button(onClick = { showZinaSettings = false }) {
                                    Text(stringResource(R.string.action_back))
                                }
                            } else {
                                OutlinedButton(onClick = { showZinaSettings = true }) {
                                    Text(stringResource(R.string.zina_settings_title))
                                }
                            }
                        }
                        if (showZinaSettings) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                ZinaMacAddressSettingsCard()
                            }
                        } else {
                            Box(modifier = Modifier.weight(1f)) {
                                ZinaCatalogScreen(
                                    section = section,
                                    onPlay = { _, entry, headers ->
                                        entry.streamUrl?.takeIf(String::isNotBlank)?.let { url ->
                                            playback = ZenPlayback(url, entry.title, headers)
                                        }
                                    }
                                )
                            }
                        }
                    }
                } else {
                    ZenTvPlayer(playback = playback!!, onBack = { playback = null })
                }
            }
        }
    }
}

private data class ZenPlayback(
    val url: String,
    val title: String,
    val headers: Map<String, String>
)

@Composable
private fun ZenTvPlayer(playback: ZenPlayback, onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player = remember(playback.url, playback.headers) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(playback.headers)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(DefaultDataSource.Factory(context, httpFactory))
            )
            .build()
            .apply {
                setMediaItem(
                    MediaItem.Builder()
                        .setUri(playback.url)
                        .setMediaMetadata(
                            MediaMetadata.Builder().setTitle(playback.title).build()
                        )
                        .build()
                )
                prepare()
                playWhenReady = true
            }
    }

    BackHandler(onBack = onBack)
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { viewContext -> PlayerView(viewContext).apply { this.player = player } },
        update = { it.player = player }
    )
}
