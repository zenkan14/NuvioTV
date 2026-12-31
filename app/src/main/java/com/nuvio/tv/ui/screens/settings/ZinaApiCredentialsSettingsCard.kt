@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.TouchButton as Button
import com.nuvio.tv.ui.components.TouchCard as Card
import com.nuvio.tv.ui.theme.NuvioTheme

@Composable
internal fun ZinaApiCredentialsSettingsCard(
    viewModel: ZinaApiCredentialsSettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val fieldFocusRequesters = remember { List(3) { FocusRequester() } }
    val saveFocusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = NuvioTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
    ) {
        Text(
            text = stringResource(R.string.zina_api_credentials_title),
            style = MaterialTheme.typography.titleMedium,
            color = NuvioTheme.colors.TextPrimary
        )
        Text(
            text = stringResource(R.string.zina_api_credentials_description),
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextSecondary
        )
        CredentialField(
            label = stringResource(R.string.zina_api_hash_label),
            value = state.apiHash,
            onValueChange = viewModel::updateApiHash,
            focusRequester = fieldFocusRequesters[0],
            nextFocusRequester = fieldFocusRequesters[1],
            enabled = !state.isLoading && !state.isSaving
        )
        CredentialField(
            label = stringResource(R.string.zina_api_key_label),
            value = state.apiKey,
            onValueChange = viewModel::updateApiKey,
            focusRequester = fieldFocusRequesters[1],
            nextFocusRequester = fieldFocusRequesters[2],
            enabled = !state.isLoading && !state.isSaving
        )
        CredentialField(
            label = stringResource(R.string.zina_app_auth_token_label),
            value = state.appAuthToken,
            onValueChange = viewModel::updateAppAuthToken,
            focusRequester = fieldFocusRequesters[2],
            nextFocusRequester = saveFocusRequester,
            enabled = !state.isLoading && !state.isSaving
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = viewModel::save,
                enabled = !state.isLoading && !state.isSaving,
                modifier = Modifier.focusRequester(saveFocusRequester),
                colors = ButtonDefaults.colors(
                    containerColor = NuvioTheme.colors.Secondary,
                    focusedContainerColor = NuvioTheme.colors.SecondaryVariant,
                    contentColor = NuvioTheme.colors.OnSecondary,
                    focusedContentColor = NuvioTheme.colors.OnSecondaryVariant
                )
            ) {
                Text(
                    text = stringResource(
                        if (state.isSaving) R.string.action_saving else R.string.zina_api_credentials_save
                    )
                )
            }
        }
        when (state.feedback) {
            ZinaApiCredentialsFeedback.SAVED -> Text(
                text = stringResource(R.string.zina_api_credentials_saved),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.Success
            )
            ZinaApiCredentialsFeedback.FAILED -> Text(
                text = stringResource(R.string.zina_api_credentials_save_failed),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.Error
            )
            ZinaApiCredentialsFeedback.NONE -> Unit
        }
    }
}

@Composable
private fun CredentialField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    nextFocusRequester: FocusRequester,
    enabled: Boolean
) {
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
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
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 16.dp)
                    .focusRequester(focusRequester),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = NuvioTheme.colors.TextPrimary
                ),
                cursorBrush = SolidColor(NuvioTheme.colors.Primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { nextFocusRequester.requestFocus() },
                    onDone = { focusManager.clearFocus() }
                )
            )
        }
    }
}
