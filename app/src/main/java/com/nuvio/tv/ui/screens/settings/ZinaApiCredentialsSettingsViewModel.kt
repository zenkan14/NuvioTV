package com.nuvio.tv.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.data.local.ZinaApiCredentials
import com.nuvio.tv.data.local.ZinaApiCredentialsStore
import com.nuvio.tv.data.zina.ZinaCatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class ZinaApiCredentialsFeedback {
    NONE,
    SAVED,
    FAILED
}

internal data class ZinaApiCredentialsSettingsUiState(
    val apiHash: String = "",
    val apiKey: String = "",
    val appAuthToken: String = "",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val feedback: ZinaApiCredentialsFeedback = ZinaApiCredentialsFeedback.NONE
)

@HiltViewModel
internal class ZinaApiCredentialsSettingsViewModel @Inject constructor(
    private val credentialsStore: ZinaApiCredentialsStore,
    private val catalogRepository: ZinaCatalogRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ZinaApiCredentialsSettingsUiState())
    internal val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val credentials = credentialsStore.load()
                _uiState.update {
                    it.copy(
                        apiHash = credentials.apiHash,
                        apiKey = credentials.apiKey,
                        appAuthToken = credentials.appAuthToken,
                        isLoading = false
                    )
                }
            } catch (_: IOException) {
                _uiState.update { it.copy(isLoading = false, feedback = ZinaApiCredentialsFeedback.FAILED) }
            }
        }
    }

    fun updateApiHash(value: String) = updateCredentials { copy(apiHash = value) }

    fun updateApiKey(value: String) = updateCredentials { copy(apiKey = value) }

    fun updateAppAuthToken(value: String) = updateCredentials { copy(appAuthToken = value) }

    fun save() {
        val state = _uiState.value
        if (state.isLoading || state.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, feedback = ZinaApiCredentialsFeedback.NONE) }
            try {
                credentialsStore.save(
                    ZinaApiCredentials(
                        apiHash = state.apiHash,
                        apiKey = state.apiKey,
                        appAuthToken = state.appAuthToken
                    )
                )
                catalogRepository.invalidateSession()
                _uiState.update { it.copy(isSaving = false, feedback = ZinaApiCredentialsFeedback.SAVED) }
            } catch (_: IOException) {
                _uiState.update { it.copy(isSaving = false, feedback = ZinaApiCredentialsFeedback.FAILED) }
            }
        }
    }

    private fun updateCredentials(update: ZinaApiCredentialsSettingsUiState.() -> ZinaApiCredentialsSettingsUiState) {
        _uiState.update { it.update().copy(feedback = ZinaApiCredentialsFeedback.NONE) }
    }
}
