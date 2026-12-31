@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.TouchButton as Button
import com.nuvio.tv.ui.theme.NuvioTheme

@Composable
internal fun ZinaAccountSettingsContent(
    initialFocusRequester: FocusRequester?,
    viewModel: ZinaAuthSettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val loginFocusRequester = remember { initialFocusRequester ?: FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NuvioTheme.spacing.md, vertical = NuvioTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
    ) {
        Text(
            text = stringResource(R.string.zen_account_auth_description),
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTheme.colors.TextSecondary
        )
        Text(
            text = stringResource(R.string.zen_account_mac_hint),
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextTertiary
        )
        ZinaApiCredentialsSettingsCard()
        Button(
            onClick = viewModel::sendAuthenticationRequest,
            enabled = !state.isConnecting,
            modifier = Modifier.focusRequester(loginFocusRequester),
            colors = ButtonDefaults.colors(
                containerColor = NuvioTheme.colors.Secondary,
                focusedContainerColor = NuvioTheme.colors.SecondaryVariant,
                contentColor = NuvioTheme.colors.OnSecondary,
                focusedContentColor = NuvioTheme.colors.OnSecondaryVariant
            )
        ) {
            Text(
                text = stringResource(
                    if (state.isConnecting) R.string.zen_account_connecting
                    else R.string.zen_account_connect
                ),
                fontWeight = FontWeight.Medium
            )
        }
        val responseCode = state.responseCode
        when {
            state.responseSuccessful -> Text(
                text = state.serverMessage?.takeIf(String::isNotBlank)
                    ?: stringResource(R.string.zen_account_connect_success),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.Success
            )
            responseCode != null -> Text(
                text = state.serverMessage?.takeIf(String::isNotBlank)
                    ?: stringResource(R.string.zen_account_connect_http_error, responseCode),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.Error
            )
            state.failed -> Text(
                text = state.serverMessage?.takeIf(String::isNotBlank)
                    ?: stringResource(R.string.zen_account_connect_network_error),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.Error
            )
        }
        if (state.responseSuccessful) {
            val accountDetails = state.accountDetails
            if (accountDetails == null) {
                Text(
                    text = stringResource(R.string.zen_account_details_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextTertiary
                )
            } else {
                Text(
                    text = stringResource(
                        R.string.zen_account_active_code,
                        accountDetails.activeCode ?: stringResource(R.string.zen_account_detail_missing)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextPrimary
                )
                Text(
                    text = stringResource(
                        R.string.zen_account_start_date,
                        accountDetails.startDate ?: stringResource(R.string.zen_account_detail_missing)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextPrimary
                )
                Text(
                    text = stringResource(
                        R.string.zen_account_expire_date,
                        accountDetails.expireDate ?: stringResource(R.string.zen_account_detail_missing)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextPrimary
                )
            }
        }
    }
}
