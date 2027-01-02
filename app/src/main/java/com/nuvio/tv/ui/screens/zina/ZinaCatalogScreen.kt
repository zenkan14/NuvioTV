package com.nuvio.tv.ui.screens.zina

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.R
import com.nuvio.tv.data.zina.ZinaCatalogEntry
import com.nuvio.tv.data.zina.isBalancerBacked
import kotlinx.coroutines.launch

@Composable
internal fun ZinaCatalogScreen(
    section: ZinaCatalogSection,
    onPlay: (ZinaCatalogSection, ZinaCatalogEntry, Map<String, String>) -> Unit,
    viewModel: ZinaCatalogViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackScope = rememberCoroutineScope()
    LaunchedEffect(section) { viewModel.load(section) }
    BackHandler(enabled = state.canGoBack) { viewModel.goBack() }

    fun handleEntryClick(entry: ZinaCatalogEntry) {
        when {
            !entry.streamUrl.isNullOrBlank() ->
                onPlay(section, entry, state.playbackHeaders)
            section == ZinaCatalogSection.LIVE_TV && entry.isBalancerBacked() ->
                playbackScope.launch {
                    val playback = viewModel.resolveBalancerPlayback(entry) ?: return@launch
                    onPlay(section, entry.copy(streamUrl = playback.url), playback.headers)
                }
            else -> viewModel.openEntry(entry)
        }
    }

    val title = when (section) {
        ZinaCatalogSection.LIVE_TV -> stringResource(R.string.zina_live_tv)
        ZinaCatalogSection.MOVIES -> stringResource(R.string.zina_movies)
        ZinaCatalogSection.SERIES -> stringResource(R.string.zina_series)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    if (state.pageTitle != section.title) {
                        Text(state.pageTitle, style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (state.canGoBack) {
                    OutlinedButton(onClick = viewModel::goBack) {
                        Text(stringResource(R.string.zina_back))
                    }
                    Spacer(Modifier.width(8.dp))
                }
                OutlinedButton(onClick = { viewModel.load(section, forceRefresh = true) }) {
                    Text(stringResource(R.string.zina_refresh))
                }
            }
        }

        state.account?.let { account ->
            item {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        account.message?.takeIf(String::isNotBlank)
                            ?: stringResource(R.string.zina_account_active),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val code = account.activeCode?.takeIf(String::isNotBlank)
                    val startDate = account.startDate?.takeIf(String::isNotBlank)
                    val expireDate = account.expireDate?.takeIf(String::isNotBlank)
                    val detailLabels = listOfNotNull(
                        code?.let { stringResource(R.string.zina_active_code, it) },
                        startDate?.let { stringResource(R.string.zina_start_date, it) },
                        expireDate?.let { stringResource(R.string.zina_expire_date, it) }
                    )
                    if (detailLabels.isNotEmpty()) {
                        Text(
                            detailLabels.joinToString("  ·  "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (section == ZinaCatalogSection.LIVE_TV && state.categories.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.categories, key = ZinaCategoryKey) { category ->
                        val selected = category.id == state.selectedCategoryId
                        if (selected) {
                            Button(onClick = { viewModel.selectCategory(category) }) {
                                Text(category.name)
                            }
                        } else {
                            OutlinedButton(onClick = { viewModel.selectCategory(category) }) {
                                Text(category.name)
                            }
                        }
                    }

                }
            }
        }

        if (section == ZinaCatalogSection.LIVE_TV && state.subCategories.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "all-subcategories") {
                        if (state.selectedSubCategoryId == null) {
                            Button(onClick = { viewModel.selectSubCategory(null) }) {
                                Text("All")
                            }
                        } else {
                            OutlinedButton(onClick = { viewModel.selectSubCategory(null) }) {
                                Text("All")
                            }
                        }
                    }
                    items(state.subCategories, key = { it.id }) { subCategory ->
                        val selected = subCategory.id == state.selectedSubCategoryId
                        if (selected) {
                            Button(onClick = { viewModel.selectSubCategory(subCategory) }) {
                                Text(subCategory.name)
                            }
                        } else {
                            OutlinedButton(onClick = { viewModel.selectSubCategory(subCategory) }) {
                                Text(subCategory.name)
                            }
                        }
                    }
                }
            }
        }

        if (section != ZinaCatalogSection.LIVE_TV && state.vodCategories.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.vodCategories, key = ZinaEntryKey) { entry ->
                        OutlinedButton(
                            onClick = { handleEntryClick(entry) }
                        ) {
                            Text(entry.title, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (state.isLoading) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.zina_loading))
                }
            }
        }

        state.error?.let { error ->
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { viewModel.load(section, forceRefresh = true) }) {
                        Text(stringResource(R.string.zina_retry))
                    }
                }
            }
        }

        if (!state.isLoading && state.error == null && state.entries.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.zina_no_content),
                    modifier = Modifier.padding(vertical = 20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(state.entries, key = ZinaEntryKey) { entry ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { handleEntryClick(entry) },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            entry.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (entry.streamUrl != null) {
                            stringResource(R.string.zina_watch)
                        } else if (entry.nextPageUrl != null) {
                            stringResource(R.string.zina_open)
                        } else {
                            stringResource(R.string.zina_unavailable)
                        },
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

private val ZinaCategoryKey: (com.nuvio.tv.data.zina.ZinaCategory) -> String = { it.id }
private val ZinaEntryKey: (ZinaCatalogEntry) -> String = {
    "${it.id.orEmpty()}|${it.title}|${it.streamUrl.orEmpty()}|${it.nextPageUrl.orEmpty()}"
}
