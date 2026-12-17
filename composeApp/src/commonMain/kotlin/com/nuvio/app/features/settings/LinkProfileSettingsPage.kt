package com.nuvio.app.features.settings

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.features.player.PlayerSettingsRepository
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.settings_link_profile_direct_more
import nuvio.composeapp.generated.resources.settings_link_profile_direct_more_description
import nuvio.composeapp.generated.resources.settings_link_profile_direct_section
import nuvio.composeapp.generated.resources.settings_playback_reuse_last_link
import nuvio.composeapp.generated.resources.settings_playback_reuse_last_link_description
import nuvio.composeapp.generated.resources.settings_playback_stream_selection_mode
import org.jetbrains.compose.resources.stringResource

/**
 * « Profil par défaut »: the link profile of new titles with its languages, then how « Lire »
 * starts a link directly (last link again, or the first link that fits the profile).
 */
internal fun LazyListScope.linkProfileSettingsContent(
    isTablet: Boolean,
    onPlaybackClick: () -> Unit,
) {
    item {
        StreamLinkLanguageSettings(isTablet = isTablet)
    }
    item {
        val playerSettings by remember {
            PlayerSettingsRepository.ensureLoaded()
            PlayerSettingsRepository.uiState
        }.collectAsStateWithLifecycle()
        var showModeDialog by rememberSaveable { mutableStateOf(false) }
        SettingsSection(
            title = stringResource(Res.string.settings_link_profile_direct_section),
            isTablet = isTablet,
        ) {
            SettingsGroup(isTablet = isTablet) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_playback_stream_selection_mode),
                    description = stringResource(playerSettings.streamAutoPlayMode.labelRes),
                    isTablet = isTablet,
                    onClick = { showModeDialog = true },
                )
                SettingsGroupDivider(isTablet = isTablet)
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_playback_reuse_last_link),
                    description = stringResource(Res.string.settings_playback_reuse_last_link_description),
                    checked = playerSettings.streamReuseLastLinkEnabled,
                    isTablet = isTablet,
                    onCheckedChange = PlayerSettingsRepository::setStreamReuseLastLinkEnabled,
                )
                SettingsGroupDivider(isTablet = isTablet)
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_link_profile_direct_more),
                    description = stringResource(Res.string.settings_link_profile_direct_more_description),
                    isTablet = isTablet,
                    onClick = onPlaybackClick,
                )
            }
        }
        if (showModeDialog) {
            StreamAutoPlayModeDialog(
                selectedMode = playerSettings.streamAutoPlayMode,
                onModeSelected = {
                    PlayerSettingsRepository.setStreamAutoPlayMode(it)
                    showModeDialog = false
                },
                onDismiss = { showModeDialog = false },
            )
        }
    }
}
