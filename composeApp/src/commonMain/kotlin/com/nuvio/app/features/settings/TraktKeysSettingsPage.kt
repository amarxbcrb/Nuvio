package com.nuvio.app.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvio.app.features.trakt.TraktCredentials
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.action_save
import nuvio.composeapp.generated.resources.compose_settings_page_trakt_keys
import nuvio.composeapp.generated.resources.settings_trakt_client_id_label
import nuvio.composeapp.generated.resources.settings_trakt_client_secret_label
import nuvio.composeapp.generated.resources.settings_trakt_keys_help
import nuvio.composeapp.generated.resources.settings_trakt_keys_missing
import nuvio.composeapp.generated.resources.settings_trakt_keys_ready
import nuvio.composeapp.generated.resources.settings_trakt_keys_section_title
import org.jetbrains.compose.resources.stringResource

internal fun LazyListScope.traktKeysSettingsContent(isTablet: Boolean) {
    item {
        SettingsSection(
            title = stringResource(Res.string.settings_trakt_keys_section_title),
            isTablet = isTablet,
        ) {
            SettingsGroup(isTablet = isTablet) {
                TraktKeysRow(isTablet = isTablet)
            }
        }
    }
}

@Composable
private fun TraktKeysRow(isTablet: Boolean) {
    val clientIdFlow = remember {
        TraktCredentials.ensureLoaded()
        TraktCredentials.userClientId
    }
    val savedClientId by clientIdFlow.collectAsState()
    val savedClientSecret by TraktCredentials.userClientSecret.collectAsState()

    var clientIdDraft by rememberSaveable(savedClientId) { mutableStateOf(savedClientId) }
    var clientSecretDraft by rememberSaveable(savedClientSecret) { mutableStateOf(savedClientSecret) }
    val changed = clientIdDraft.trim() != savedClientId || clientSecretDraft.trim() != savedClientSecret
    val ready = TraktCredentials.clientId.isNotBlank() && TraktCredentials.clientSecret.isNotBlank()

    val horizontalPadding = if (isTablet) 20.dp else 16.dp
    val verticalPadding = if (isTablet) 16.dp else 14.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.compose_settings_page_trakt_keys),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = stringResource(Res.string.settings_trakt_keys_help),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = stringResource(
                if (ready) Res.string.settings_trakt_keys_ready else Res.string.settings_trakt_keys_missing,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SettingsSecretTextField(
            value = clientIdDraft,
            onValueChange = { clientIdDraft = it },
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(Res.string.settings_trakt_client_id_label),
        )
        SettingsSecretTextField(
            value = clientSecretDraft,
            onValueChange = { clientSecretDraft = it },
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(Res.string.settings_trakt_client_secret_label),
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    clientIdDraft = clientIdDraft.trim()
                    clientSecretDraft = clientSecretDraft.trim()
                    TraktCredentials.save(clientIdDraft, clientSecretDraft)
                },
                enabled = changed,
            ) {
                Text(stringResource(Res.string.action_save))
            }
        }
    }
}
