@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.data.zina.MacAddress
import com.nuvio.tv.ui.components.TouchButton as Button
import com.nuvio.tv.ui.components.TouchCard as Card
import com.nuvio.tv.ui.theme.NuvioTheme

@Composable
internal fun ZinaMacAddressSettingsCard(
    viewModel: ZinaMacSettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val fieldLabel = stringResource(R.string.zina_mac_address_field_label)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.zina_mac_address_title),
            style = MaterialTheme.typography.titleMedium,
            color = NuvioTheme.colors.TextPrimary
        )
        Text(
            text = stringResource(R.string.zina_mac_address_description),
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextSecondary
        )
        Text(
            text = stringResource(R.string.zina_mac_address_fallback, MacAddress.FALLBACK),
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextTertiary
        )
        Text(
            text = stringResource(R.string.zina_mac_addresses_title),
            style = MaterialTheme.typography.labelMedium,
            color = NuvioTheme.colors.TextSecondary
        )
        if (state.savedMacAddresses.isEmpty()) {
            Text(
                text = stringResource(R.string.zina_mac_address_none_saved),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.TextTertiary
            )
        }
        state.savedMacAddresses.forEach { address ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = MacAddress.display(address),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (address == state.selectedMacAddress) {
                        NuvioTheme.colors.Primary
                    } else {
                        NuvioTheme.colors.TextPrimary
                    }
                )
                Button(
                    onClick = { viewModel.select(address) },
                    enabled = !state.isSaving && address != state.selectedMacAddress
                ) {
                    Text(
                        text = stringResource(
                            if (address == state.selectedMacAddress) {
                                R.string.zina_mac_address_active
                            } else {
                                R.string.zina_mac_address_use
                            }
                        )
                    )
                }
                Button(
                    onClick = { viewModel.remove(address) },
                    enabled = !state.isSaving && state.savedMacAddresses.size > 1
                ) {
                    Text(text = stringResource(R.string.zina_mac_address_remove))
                }
            }
        }
        Text(
            text = fieldLabel,
            style = MaterialTheme.typography.labelMedium,
            color = NuvioTheme.colors.TextSecondary
        )
        Card(
            onClick = { focusRequester.requestFocus() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp),
            colors = CardDefaults.colors(
                containerColor = NuvioTheme.colors.Background,
                focusedContainerColor = NuvioTheme.colors.BackgroundElevated
            ),
            shape = CardDefaults.shape(RoundedCornerShape(8.dp)),
            scale = CardDefaults.scale(focusedScale = 1f)
        ) {
            BasicTextField(
                value = state.draft,
                onValueChange = viewModel::updateDraft,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 16.dp)
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) {
                            false
                        } else {
                            when (event.key) {
                                Key.DirectionUp -> focusManager.moveFocus(FocusDirection.Up)
                                Key.DirectionDown -> focusManager.moveFocus(FocusDirection.Down)
                                else -> false
                            }
                        }
                    },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = NuvioTheme.colors.TextPrimary
                ),
                cursorBrush = SolidColor(NuvioTheme.colors.Primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = viewModel::save,
                enabled = !state.isSaving
            ) {
                Text(
                    text = stringResource(
                        if (state.isSaving) R.string.action_saving else R.string.zina_mac_address_add
                    )
                )
            }
        }
        when (state.feedback) {
            ZinaMacFeedback.INVALID -> Text(
                text = stringResource(R.string.zina_mac_address_invalid),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.Error
            )
            ZinaMacFeedback.SAVED -> Text(
                text = stringResource(R.string.zina_mac_address_saved),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.Success
            )
            ZinaMacFeedback.FAILED -> Text(
                text = stringResource(R.string.zina_mac_address_save_failed),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.Error
            )
            ZinaMacFeedback.NONE -> Unit
        }
    }
}
