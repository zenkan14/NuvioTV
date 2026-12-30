package com.nuvio.tv.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.data.zina.ZinaAuthService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class ZinaAuthUiState(
    val isConnecting: Boolean = false,
    val responseSuccessful: Boolean = false,
    val responseCode: Int? = null,
    val failed: Boolean = false
)

@HiltViewModel
class ZinaAuthSettingsViewModel @Inject constructor(
    private val zinaAuthService: ZinaAuthService
) : ViewModel() {
    private val _uiState = MutableStateFlow(ZinaAuthUiState())
    internal val uiState = _uiState.asStateFlow()

    fun sendAuthenticationRequest() {
        if (_uiState.value.isConnecting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isConnecting = true, responseSuccessful = false, responseCode = null, failed = false) }
            try {
                val response = zinaAuthService.login()
                response.body()?.close()
                response.errorBody()?.close()
                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        responseSuccessful = response.isSuccessful,
                        responseCode = response.code(),
                        failed = !response.isSuccessful
                    )
                }
            } catch (_: IOException) {
                _uiState.update { it.copy(isConnecting = false, failed = true) }
            }
        }
    }
}
