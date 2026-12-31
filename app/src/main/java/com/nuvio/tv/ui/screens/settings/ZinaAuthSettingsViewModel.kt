package com.nuvio.tv.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.data.zina.ZinaAccountDetails
import com.nuvio.tv.data.zina.ZinaAccountDetailsParser
import com.nuvio.tv.data.zina.ZinaAuthConfigurationException
import com.nuvio.tv.data.zina.ZinaAuthService
import com.squareup.moshi.Moshi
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
    val serverMessage: String? = null,
    val accountDetails: ZinaAccountDetails? = null,
    val failed: Boolean = false
)

@HiltViewModel
class ZinaAuthSettingsViewModel @Inject constructor(
    private val zinaAuthService: ZinaAuthService,
    private val moshi: Moshi
) : ViewModel() {
    private val _uiState = MutableStateFlow(ZinaAuthUiState())
    internal val uiState = _uiState.asStateFlow()

    fun sendAuthenticationRequest() {
        if (_uiState.value.isConnecting) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isConnecting = true,
                    responseSuccessful = false,
                    responseCode = null,
                    serverMessage = null,
                    accountDetails = null,
                    failed = false
                )
            }
            try {
                val response = zinaAuthService.authenticate()
                val accountDetails = ZinaAccountDetailsParser.parse(response.body, moshi)
                val authenticated = response.httpSuccessful && accountDetails?.isAuthenticated == true
                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        responseSuccessful = authenticated,
                        responseCode = response.httpCode,
                        serverMessage = accountDetails?.message,
                        accountDetails = accountDetails,
                        failed = !authenticated
                    )
                }
            } catch (exception: ZinaAuthConfigurationException) {
                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        serverMessage = exception.message,
                        failed = true
                    )
                }
            } catch (_: IOException) {
                _uiState.update { it.copy(isConnecting = false, failed = true) }
            }
        }
    }
}
