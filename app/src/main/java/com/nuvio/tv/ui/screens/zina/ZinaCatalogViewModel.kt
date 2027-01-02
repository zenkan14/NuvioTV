package com.nuvio.tv.ui.screens.zina

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.data.local.ZinaDevicePreferences
import com.nuvio.tv.data.zina.ZinaAccountDetails
import com.nuvio.tv.data.zina.ZinaCatalogEntry
import com.nuvio.tv.data.zina.ZinaCatalogRepository
import com.nuvio.tv.data.zina.ZinaCatalogSession
import com.nuvio.tv.data.zina.ZinaCategory
import com.nuvio.tv.data.zina.ZinaInactiveAccountException
import com.nuvio.tv.data.zina.ZinaSubCategory
import com.nuvio.tv.data.zina.ZinaVodSection
import com.nuvio.tv.data.zina.isBalancerBacked
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class ZinaCatalogSection(val title: String, val contentType: String) {
    LIVE_TV("Live TV", "channel"),
    MOVIES("Movies", "movie"),
    SERIES("Series", "series")
}

internal data class ZinaCatalogUiState(
    val section: ZinaCatalogSection = ZinaCatalogSection.LIVE_TV,
    val isLoading: Boolean = false,
    val error: String? = null,
    val account: ZinaAccountDetails? = null,
    val categories: List<ZinaCategory> = emptyList(),
    val subCategories: List<ZinaSubCategory> = emptyList(),
    val selectedSubCategoryId: String? = null,
    val vodCategories: List<ZinaCatalogEntry> = emptyList(),
    val selectedCategoryId: String? = null,
    val entries: List<ZinaCatalogEntry> = emptyList(),
    val pageTitle: String = ZinaCatalogSection.LIVE_TV.title,
    val canGoBack: Boolean = false,
    val playbackHeaders: Map<String, String> = emptyMap()
)

internal data class ZinaResolvedPlayback(
    val url: String,
    val headers: Map<String, String>
)

private data class ZinaCatalogPage(
    val title: String,
    val entries: List<ZinaCatalogEntry>,
    val vodCategories: List<ZinaCatalogEntry>
)

internal fun initialLiveCategory(categories: List<ZinaCategory>): ZinaCategory? =
    categories.firstOrNull { it.downloadUrl != null && (it.count ?: 0) > 0 }
        ?: categories.firstOrNull { it.downloadUrl != null && it.count == null }
        ?: categories.firstOrNull { it.downloadUrl != null }

internal fun vodHomeNavigationItems(
    vod: ZinaVodSection,
    allItemsTitle: String
): List<ZinaCatalogEntry> {
    val entries = vod.homeItems.toMutableList()
    vod.listUrl?.let { listUrl ->
        if (entries.none { it.nextPageUrl == listUrl }) {
            entries += ZinaCatalogEntry(
                id = null,
                title = allItemsTitle,
                streamUrl = null,
                nextPageUrl = listUrl,
                imageUrl = null
            )
        }
    }
    return entries
}

@HiltViewModel
internal class ZinaCatalogViewModel @Inject constructor(
    private val repository: ZinaCatalogRepository,
    devicePreferences: ZinaDevicePreferences
) : ViewModel() {
    private val _uiState = MutableStateFlow(ZinaCatalogUiState())
    val uiState = _uiState.asStateFlow()

    private var activeSession: ZinaCatalogSession? = null
    private var pageStack: List<ZinaCatalogPage> = emptyList()
    private var liveEntries: List<ZinaCatalogEntry> = emptyList()
    private var loadGeneration = 0

    init {
        viewModelScope.launch {
            var previousMacAddress: String? = null
            devicePreferences.resolvedMacAddress.collect { macAddress ->
                val changed = previousMacAddress != null && previousMacAddress != macAddress
                previousMacAddress = macAddress
                if (changed && activeSession != null) {
                    load(_uiState.value.section, forceRefresh = true)
                }
            }
        }
    }

    fun load(section: ZinaCatalogSection, forceRefresh: Boolean = false) {
        if (!forceRefresh && _uiState.value.section == section && activeSession != null) return
        val generation = ++loadGeneration
        activeSession = null
        pageStack = emptyList()
        liveEntries = emptyList()
        _uiState.value = ZinaCatalogUiState(section = section, isLoading = true, pageTitle = section.title)
        viewModelScope.launch {
            try {
                val session = repository.openSession()
                if (generation != loadGeneration) return@launch
                activeSession = session
                when (section) {
                    ZinaCatalogSection.LIVE_TV -> loadLiveCategories(session, generation)
                    ZinaCatalogSection.MOVIES -> loadVodSection(session, session.movies, "All movies", generation)
                    ZinaCatalogSection.SERIES -> loadVodSection(session, session.series, "All series", generation)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (generation != loadGeneration) return@launch
                Log.e(TAG, "Unable to load Zina ${section.title} catalog", exception)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = exception.message?.takeIf(String::isNotBlank)
                            ?: "Unable to connect to Zina. Check your network and active MAC."
                    )
                }
            }
        }
    }

    fun selectCategory(category: ZinaCategory) {
        val session = activeSession ?: return
        val url = category.downloadUrl
        if (url == null) {
            _uiState.update { it.copy(error = "This category does not have a download link.") }
            return
        }
        val generation = ++loadGeneration
        _uiState.update {
            it.copy(
                isLoading = true,
                error = null,
                selectedCategoryId = category.id,
                pageTitle = category.name,
                entries = emptyList(),
                canGoBack = true
            )
        }
        viewModelScope.launch {
            try {
                val entries = repository.fetchPage(url, category.name, session)
                if (generation != loadGeneration) return@launch
                liveEntries = entries.sortedBy { it.order ?: Int.MAX_VALUE }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        entries = filterLiveEntries(liveEntries, it.selectedSubCategoryId)
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (generation != loadGeneration) return@launch
                Log.e(TAG, "Unable to fetch Zina category ${category.id}", exception)
                _uiState.update { it.copy(isLoading = false, error = userFacingError(exception)) }
            }
        }
    }

    fun openEntry(entry: ZinaCatalogEntry) {
        val url = entry.nextPageUrl
        if (url == null) {
            _uiState.update { it.copy(error = "Zina returned neither a stream URL nor a content-page URL for this item.") }
            return
        }
        val session = activeSession ?: return
        val generation = ++loadGeneration
        val current = _uiState.value
        pageStack = pageStack + ZinaCatalogPage(current.pageTitle, current.entries, current.vodCategories)
        _uiState.update {
            it.copy(
                isLoading = true,
                error = null,
                pageTitle = entry.title,
                entries = emptyList(),
                vodCategories = emptyList(),
                canGoBack = true
            )
        }
        viewModelScope.launch {
            try {
                val entries = repository.fetchPage(url, entry.title, session)
                if (generation != loadGeneration) return@launch
                _uiState.update { it.copy(isLoading = false, entries = entries) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (generation != loadGeneration) return@launch
                Log.e(TAG, "Unable to open Zina content page", exception)
                _uiState.update { it.copy(isLoading = false, error = userFacingError(exception)) }
            }
        }
    }

    suspend fun resolveBalancerPlayback(entry: ZinaCatalogEntry): ZinaResolvedPlayback? {
        val session = activeSession
        if (session == null) {
            _uiState.update { it.copy(error = "Zina session is not ready. Refresh and try again.") }
            return null
        }
        if (!entry.isBalancerBacked()) {
            _uiState.update { it.copy(error = "Zina channel does not contain a supported balancer link.") }
            return null
        }
        val generation = ++loadGeneration
        _uiState.update { it.copy(isLoading = true, error = null) }
        return try {
            val url = repository.resolveBalancer(entry, session)
            if (generation != loadGeneration) return null
            ZinaResolvedPlayback(
                url = url,
                headers = session.headers.filterKeys { it.equals("User-Agent", ignoreCase = true) }
            )
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            if (generation == loadGeneration) {
                Log.e(TAG, "Unable to resolve Zina balancer channel", exception)
                _uiState.update { it.copy(error = userFacingError(exception)) }
            }
            null
        } finally {
            if (generation == loadGeneration) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun selectSubCategory(subCategory: ZinaSubCategory?) {
        val selectedId = subCategory?.id
        _uiState.update {
            it.copy(
                selectedSubCategoryId = selectedId,
                entries = filterLiveEntries(liveEntries, selectedId)
            )
        }
    }

    private fun filterLiveEntries(
        entries: List<ZinaCatalogEntry>,
        subCategoryId: String?
    ): List<ZinaCatalogEntry> {
        if (subCategoryId.isNullOrBlank() || subCategoryId == "65535") return entries
        val id = subCategoryId.toIntOrNull() ?: return entries
        return entries.filter { entry -> entry.language == id }
    }

    fun goBack() {
        if (pageStack.isNotEmpty()) {
            loadGeneration++
            val previous = pageStack.last()
            pageStack = pageStack.dropLast(1)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = null,
                    pageTitle = previous.title,
                    entries = previous.entries,
                    vodCategories = previous.vodCategories,
                    canGoBack = pageStack.isNotEmpty() || it.selectedCategoryId != null
                )
            }
        } else if (_uiState.value.selectedCategoryId != null) {
            loadGeneration++
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = null,
                    selectedCategoryId = null,
                    entries = emptyList(),
                    pageTitle = it.section.title,
                    canGoBack = false
                )
            }
        }
    }

    private suspend fun loadLiveCategories(session: ZinaCatalogSession, generation: Int) {
        val firstCategory = initialLiveCategory(session.categories)
        if (firstCategory == null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    account = session.account,
                    categories = session.categories,
                    subCategories = session.subCategories,
                    playbackHeaders = session.headers,
                    error = "Zina did not return any Live TV categories."
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                account = session.account,
                categories = session.categories,
                subCategories = session.subCategories,
                selectedCategoryId = firstCategory.id,
                pageTitle = firstCategory.name,
                canGoBack = true,
                playbackHeaders = session.headers
            )
        }
        val entries = firstCategory.downloadUrl?.let {
            repository.fetchPage(it, firstCategory.name, session)
        }.orEmpty()
        liveEntries = entries.sortedBy { it.order ?: Int.MAX_VALUE }
        if (generation != loadGeneration) return
        _uiState.update {
            it.copy(
                isLoading = false,
                account = session.account,
                categories = session.categories,
                subCategories = session.subCategories,
                selectedCategoryId = firstCategory.id,
                entries = liveEntries,
                pageTitle = firstCategory.name,
                canGoBack = true,
                playbackHeaders = session.headers
            )
        }
    }

    private suspend fun loadVodSection(
        session: ZinaCatalogSession,
        vod: ZinaVodSection,
        allItemsTitle: String,
        generation: Int
    ) {
        val navigationItems = vodHomeNavigationItems(vod, allItemsTitle)
        _uiState.update {
            it.copy(
                account = session.account,
                vodCategories = navigationItems,
                playbackHeaders = session.headers
            )
        }
        val initialEntries = vod.listUrl?.let {
            repository.fetchPage(it, allItemsTitle, session)
        }.orEmpty()
        if (generation != loadGeneration) return
        pageStack = emptyList()
        _uiState.update {
            it.copy(
                isLoading = false,
                account = session.account,
                vodCategories = navigationItems,
                entries = initialEntries,
                pageTitle = it.section.title,
                canGoBack = false,
                playbackHeaders = session.headers
            )
        }
    }

    private fun userFacingError(exception: Exception): String = when (exception) {
        is ZinaInactiveAccountException -> exception.message.orEmpty()
        is IOException -> exception.message?.takeIf(String::isNotBlank)
            ?: "Zina content could not be loaded. Please try again."
        else -> "Zina content could not be loaded. Please try again."
    }

    companion object {
        private const val TAG = "ZinaCatalog"
    }
}
