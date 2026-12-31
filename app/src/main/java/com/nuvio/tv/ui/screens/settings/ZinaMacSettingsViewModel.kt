package com.nuvio.tv.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.data.local.ZinaDevicePreferences
import com.nuvio.tv.data.zina.MacAddress
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class ZinaMacFeedback {
    NONE,
    INVALID,
    SAVED,
    FAILED
}

internal data class ZinaMacSettingsUiState(
    val savedMacAddress: String = MacAddress.FALLBACK,
    val draft: String = "",
    val savedMacAddresses: List<String> = emptyList(),
    val selectedMacAddress: String = MacAddress.FALLBACK,
    val isSaving: Boolean = false,
    val feedback: ZinaMacFeedback = ZinaMacFeedback.NONE
)

@HiltViewModel
class ZinaMacSettingsViewModel @Inject constructor(
    private val preferences: ZinaDevicePreferences
) : ViewModel() {
    private val _uiState = MutableStateFlow(ZinaMacSettingsUiState())
    internal val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(preferences.savedMacAddresses, preferences.resolvedMacAddress) { addresses, selected ->
                addresses to selected
            }.collect { (addresses, selectedAddress) ->
                _uiState.update { state ->
                    if (state.draft == state.savedMacAddress) {
                        state.copy(
                            savedMacAddress = selectedAddress,
                            draft = selectedAddress,
                            savedMacAddresses = addresses,
                            selectedMacAddress = selectedAddress
                        )
                    } else {
                        state.copy(
                            savedMacAddress = selectedAddress,
                            savedMacAddresses = addresses,
                            selectedMacAddress = selectedAddress
                        )
                    }
                }
            }
        }
    }

    fun updateDraft(value: String) {
        _uiState.update {
            it.copy(
                draft = value.uppercase(Locale.ROOT).take(17),
                feedback = ZinaMacFeedback.NONE
            )
        }
    }

    fun save() {
        val normalized = MacAddress.normalize(_uiState.value.draft)
        if (normalized == null) {
            _uiState.update { it.copy(feedback = ZinaMacFeedback.INVALID) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, feedback = ZinaMacFeedback.NONE) }
            try {
                preferences.saveCustomMacAddress(normalized)
                _uiState.update {
                    it.copy(
                        savedMacAddress = normalized,
                        draft = "",
                        isSaving = false,
                        feedback = ZinaMacFeedback.SAVED
                    )
                }
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(isSaving = false, feedback = ZinaMacFeedback.FAILED)
                }
            }
        }
    }

    fun select(address: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, feedback = ZinaMacFeedback.NONE) }
            try {
                preferences.selectMacAddress(address)
                _uiState.update { it.copy(isSaving = false) }
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(isSaving = false, feedback = ZinaMacFeedback.FAILED)
                }
            } catch (_: IllegalArgumentException) {
                _uiState.update {
                    it.copy(isSaving = false, feedback = ZinaMacFeedback.FAILED)
                }
            }
        }
    }

    fun remove(address: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, feedback = ZinaMacFeedback.NONE) }
            try {
                preferences.removeMacAddress(address)
                _uiState.update { it.copy(isSaving = false) }
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(isSaving = false, feedback = ZinaMacFeedback.FAILED)
                }
            } catch (_: IllegalArgumentException) {
                _uiState.update {
                    it.copy(isSaving = false, feedback = ZinaMacFeedback.FAILED)
                }
            }
        }
    }
}
