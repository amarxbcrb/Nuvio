package com.nuvio.app.features.settings

import nuvio.composeapp.generated.resources.stream_profile_all
import nuvio.composeapp.generated.resources.settings_default_profile_desc
import nuvio.composeapp.generated.resources.settings_default_profile
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import nuvio.composeapp.generated.resources.settings_link_profile_new_titles_section
import nuvio.composeapp.generated.resources.settings_link_profile_edit_section
import nuvio.composeapp.generated.resources.settings_link_profile_edit_title
import nuvio.composeapp.generated.resources.settings_link_profile_edit_desc
import nuvio.composeapp.generated.resources.settings_link_profile_languages_section
import nuvio.composeapp.generated.resources.settings_link_profile_favorites_section
import nuvio.composeapp.generated.resources.streams_favorites_only_search
import nuvio.composeapp.generated.resources.streams_favorites_only_search_hint
import nuvio.composeapp.generated.resources.streams_favorites_none_available
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.Chip
import com.nuvio.app.core.ui.NuvioDropdownField
import com.nuvio.app.core.ui.NuvioSelectOption
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.streams.StreamDubMode
import com.nuvio.app.features.streams.StreamLanguageChoices
import com.nuvio.app.features.streams.StreamLanguagePreferencesRepository
import com.nuvio.app.features.streams.streamLanguageDisplayName
import com.nuvio.app.features.streams.languageFlag
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.favorites_search_hint
import nuvio.composeapp.generated.resources.favorites_group_addons
import nuvio.composeapp.generated.resources.favorites_group_plugins
import nuvio.composeapp.generated.resources.favorites_group_extensions
import nuvio.composeapp.generated.resources.favorites_group_other
import nuvio.composeapp.generated.resources.favorites_search_empty
import com.nuvio.app.core.ui.NuvioInputField
import nuvio.composeapp.generated.resources.settings_cloudstream_language_description
import nuvio.composeapp.generated.resources.settings_cloudstream_language_section
import nuvio.composeapp.generated.resources.settings_cloudstream_language_title
import nuvio.composeapp.generated.resources.settings_language_any
import nuvio.composeapp.generated.resources.settings_stream_dub_any
import nuvio.composeapp.generated.resources.settings_stream_dub_description
import nuvio.composeapp.generated.resources.settings_stream_dub_only
import nuvio.composeapp.generated.resources.settings_stream_dub_subtitled_first
import nuvio.composeapp.generated.resources.settings_stream_dub_prefer
import nuvio.composeapp.generated.resources.settings_stream_dub_title
import nuvio.composeapp.generated.resources.settings_stream_language_description
import nuvio.composeapp.generated.resources.settings_stream_language_section
import nuvio.composeapp.generated.resources.settings_stream_language_subtitled_description
import nuvio.composeapp.generated.resources.settings_stream_language_subtitled_title
import nuvio.composeapp.generated.resources.settings_stream_language_title
import nuvio.composeapp.generated.resources.settings_stream_language_unknown_description
import nuvio.composeapp.generated.resources.settings_stream_language_unknown_title
import org.jetbrains.compose.resources.stringResource

/** Profile edited by the settings page: the default profile, else the first one the user made. */
private fun settingsProfile(): com.nuvio.app.features.streams.StreamProfile {
    val repository = com.nuvio.app.features.streams.StreamProfileRepository
    repository.ensureLoaded()
    return repository.defaultProfile.value.takeIf { it.hasPreferences }
        ?: repository.profiles.value.firstOrNull()
        ?: com.nuvio.app.features.streams.StreamProfile.ALL
}

@Composable
internal fun StreamLinkLanguageSettings(isTablet: Boolean) {
    val profileRepository = com.nuvio.app.features.streams.StreamProfileRepository
    val profiles by profileRepository.profiles.collectAsStateWithLifecycle()
    val defaultProfile by profileRepository.defaultProfile.collectAsStateWithLifecycle()
    // The profile set up below: the default one at first, then the one picked in « Profil à régler ».
    var editedId by rememberSaveable { mutableStateOf(settingsProfile().id) }
    val edited = profiles.firstOrNull { it.id == editedId } ?: settingsProfile()
    val preferences by remember(edited.id) {
        // Languages and favorites below follow the profile being set up.
        profileRepository.activateTemporarily(edited)
        StreamLanguagePreferencesRepository.ensureLoaded()
        StreamLanguagePreferencesRepository.preferences
    }.collectAsStateWithLifecycle()

    SettingsSection(
        title = stringResource(Res.string.settings_link_profile_new_titles_section),
        isTablet = isTablet,
    ) {
        SettingsGroup(isTablet = isTablet) {
            // The profile of every movie and series; a title can take another one from its sources screen.
            SettingsChipRow(
                title = stringResource(Res.string.settings_default_profile),
                description = stringResource(Res.string.settings_default_profile_desc),
                isTablet = isTablet,
            ) {
                (profiles + com.nuvio.app.features.streams.StreamProfile.ALL).forEach { option ->
                    Chip(
                        label = if (option.hasPreferences) option.name else stringResource(Res.string.stream_profile_all),
                        selected = option == defaultProfile,
                        onClick = {
                            profileRepository.selectDefault(option)
                            // The sections below then set up that profile.
                            if (option.hasPreferences) editedId = option.id
                        },
                    )
                }
            }
        }
    }

    if (profiles.size > 1) {
        SettingsSection(
            title = stringResource(Res.string.settings_link_profile_edit_section),
            isTablet = isTablet,
        ) {
            SettingsGroup(isTablet = isTablet) {
                SettingsChipRow(
                    title = stringResource(Res.string.settings_link_profile_edit_title),
                    description = stringResource(Res.string.settings_link_profile_edit_desc),
                    isTablet = isTablet,
                ) {
                    profiles.forEach { option ->
                        Chip(
                            label = option.name,
                            selected = option == edited,
                            onClick = { editedId = option.id },
                        )
                    }
                }
            }
        }
    }

    val editedName = if (edited.hasPreferences) edited.name else stringResource(Res.string.stream_profile_all)
    SettingsSection(
        title = stringResource(Res.string.settings_link_profile_languages_section, editedName),
        isTablet = isTablet,
    ) {
        SettingsGroup(isTablet = isTablet) {
            LanguageChipRow(
                title = stringResource(Res.string.settings_stream_language_title),
                description = stringResource(Res.string.settings_stream_language_description),
                isTablet = isTablet,
                languages = StreamLanguageChoices.map { it.first },
                selected = preferences.linkLanguages,
                onClearSelection = {
                    StreamLanguagePreferencesRepository.update { it.copy(linkLanguages = emptySet()) }
                },
                onToggle = StreamLanguagePreferencesRepository::toggleLinkLanguage,
            )
            SettingsGroupDivider(isTablet = isTablet)
            SettingsChipRow(
                title = stringResource(Res.string.settings_stream_dub_title),
                description = stringResource(Res.string.settings_stream_dub_description),
                isTablet = isTablet,
            ) {
                StreamDubMode.entries.forEach { mode ->
                    Chip(
                        label = stringResource(
                            when (mode) {
                                StreamDubMode.Any -> Res.string.settings_stream_dub_any
                                StreamDubMode.PreferDubbed -> Res.string.settings_stream_dub_prefer
                                StreamDubMode.DubbedOnly -> Res.string.settings_stream_dub_only
                                StreamDubMode.SubtitledFirst -> Res.string.settings_stream_dub_subtitled_first
                            },
                        ),
                        selected = preferences.dubMode == mode,
                        onClick = { StreamLanguagePreferencesRepository.update { it.copy(dubMode = mode) } },
                    )
                }
            }
            if (preferences.linkLanguages.isNotEmpty()) {
                SettingsGroupDivider(isTablet = isTablet)
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_stream_language_subtitled_title),
                    description = stringResource(Res.string.settings_stream_language_subtitled_description),
                    checked = preferences.includeSubtitled,
                    isTablet = isTablet,
                    onCheckedChange = { enabled ->
                        StreamLanguagePreferencesRepository.update { it.copy(includeSubtitled = enabled) }
                    },
                )
                SettingsGroupDivider(isTablet = isTablet)
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_stream_language_unknown_title),
                    description = stringResource(Res.string.settings_stream_language_unknown_description),
                    checked = preferences.hideUnknown,
                    isTablet = isTablet,
                    onCheckedChange = { enabled ->
                        StreamLanguagePreferencesRepository.update { it.copy(hideUnknown = enabled) }
                    },
                )
            }
        }
    }

    if (edited.hasPreferences) {
        ProfileFavoriteSourcesSection(
            isTablet = isTablet,
            profile = edited,
            extensionLanguages = preferences.extensionLanguages,
        )
    }
}


/**
 * Favorite sources of the profile being set up: searched and picked first for every movie and
 * series that uses this profile, and the only ones searched with « Seulement les favoris ».
 */
@Composable
private fun ProfileFavoriteSourcesSection(
    isTablet: Boolean,
    profile: com.nuvio.app.features.streams.StreamProfile,
    extensionLanguages: Set<String>,
) {
    val pinned by com.nuvio.app.features.streams.PinnedStreamSourcesRepository.pinnedSourceIds.collectAsStateWithLifecycle()
    val favoritesOnly by com.nuvio.app.features.streams.StreamSearchScopeRepository.favoritesOnly.collectAsStateWithLifecycle()
    val installed = remember(profile.id, extensionLanguages) {
        com.nuvio.app.features.streams.installedFavoriteSourceOptions()
    }
    val kinds = remember(installed) { com.nuvio.app.features.streams.installedFavoriteSourceKinds() }
    var query by remember(profile.id) { mutableStateOf("") }
    fun isFavorite(key: String, favorites: List<String> = pinned): Boolean =
        if ('|' in key) key in favorites else favorites.any { it == key || it.startsWith("$key|") }
    // Favorites first, then the other sources by name. Built once per profile so the rows stay put
    // while ticking (an unticked favorite that is no longer installed stays, to tick it again).
    val ordered = remember(installed, profile.id) {
        val favorites = pinned
        com.nuvio.app.features.streams.favoriteSheetSources(installed, emptyList(), favorites)
            .sortedWith(compareBy({ if (isFavorite(it.key, favorites)) 0 else 1 }, { it.label.lowercase() }))
    }
    SettingsSection(
        title = stringResource(Res.string.settings_link_profile_favorites_section, profile.name),
        isTablet = isTablet,
    ) {
        SettingsGroup(isTablet = isTablet) {
            SettingsSwitchRow(
                title = stringResource(Res.string.streams_favorites_only_search),
                description = stringResource(Res.string.streams_favorites_only_search_hint),
                checked = favoritesOnly,
                enabled = pinned.isNotEmpty(),
                isTablet = isTablet,
                onCheckedChange = com.nuvio.app.features.streams.StreamSearchScopeRepository::setFavoritesOnly,
            )
            if (ordered.isEmpty()) {
                SettingsGroupDivider(isTablet = isTablet)
                Text(
                    text = stringResource(Res.string.streams_favorites_none_available),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.nuvio.colors.textMuted,
                    modifier = Modifier.padding(horizontal = if (isTablet) 20.dp else 16.dp, vertical = 14.dp),
                )
            }
        }
        if (ordered.isNotEmpty()) {
            NuvioInputField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(Res.string.favorites_search_hint),
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        val needle = query.trim().lowercase()
        val visible = if (needle.isEmpty()) ordered else ordered.filter { needle in it.label.lowercase() }
        if (ordered.isNotEmpty() && visible.isEmpty()) {
            Text(
                text = stringResource(Res.string.favorites_search_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.nuvio.colors.textMuted,
                modifier = Modifier.padding(horizontal = if (isTablet) 20.dp else 16.dp, vertical = 8.dp),
            )
        }
        // One block per kind of source: addons, plugins, CloudStream extensions.
        visible.groupBy { kinds[it.key.substringBefore('|')] ?: com.nuvio.app.features.streams.FavoriteSourceKind.OTHER }
            .toSortedMap(compareBy { it.ordinal })
            .forEach { (kind, entries) ->
                Text(
                    text = when (kind) {
                        com.nuvio.app.features.streams.FavoriteSourceKind.ADDON -> stringResource(Res.string.favorites_group_addons)
                        com.nuvio.app.features.streams.FavoriteSourceKind.PLUGIN -> stringResource(Res.string.favorites_group_plugins)
                        com.nuvio.app.features.streams.FavoriteSourceKind.EXTENSION -> stringResource(Res.string.favorites_group_extensions)
                        com.nuvio.app.features.streams.FavoriteSourceKind.OTHER -> stringResource(Res.string.favorites_group_other)
                    } + " · ${entries.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.nuvio.colors.textMuted,
                    modifier = Modifier.padding(start = if (isTablet) 20.dp else 16.dp, top = 12.dp, bottom = 6.dp),
                )
                SettingsGroup(isTablet = isTablet) {
            entries.forEachIndexed { index, entry ->
                if (index > 0) SettingsGroupDivider(isTablet = isTablet)
                SettingsSwitchRow(
                    title = entry.label,
                    checked = isFavorite(entry.key),
                    isTablet = isTablet,
                    onCheckedChange = { favorite ->
                        val repository = com.nuvio.app.features.streams.PinnedStreamSourcesRepository
                        if ('|' in entry.key) {
                            repository.setPinned(entry.key, favorite)
                        } else {
                            repository.setGroupFavorite(entry.key, favorite)
                        }
                        if (!favorite && repository.pinnedSourceIds.value.isEmpty()) {
                            com.nuvio.app.features.streams.StreamSearchScopeRepository.setFavoritesOnly(false)
                        }
                    },
                )
            }
                }
            }
    }
}

/** Language filter for CloudStream extensions; [availableLanguages] are the languages of the known extensions. */
@Composable
internal fun CloudStreamExtensionLanguageSettings(
    isTablet: Boolean,
    availableLanguages: List<String>,
) {
    val preferences by remember {
        // Settings edit the profile of new titles (else the first one); the others are edited
        // from the links screen.
        com.nuvio.app.features.streams.StreamProfileRepository.activateTemporarily(settingsProfile())
        StreamLanguagePreferencesRepository.ensureLoaded()
        StreamLanguagePreferencesRepository.preferences
    }.collectAsStateWithLifecycle()
    val languages = (availableLanguages + preferences.extensionLanguages).distinct()
    if (languages.isEmpty()) return

    SettingsSection(
        title = stringResource(Res.string.settings_cloudstream_language_section),
        isTablet = isTablet,
    ) {
        SettingsGroup(isTablet = isTablet) {
            LanguageChipRow(
                title = stringResource(Res.string.settings_cloudstream_language_title),
                description = stringResource(Res.string.settings_cloudstream_language_description),
                isTablet = isTablet,
                languages = languages,
                selected = preferences.extensionLanguages,
                onClearSelection = {
                    StreamLanguagePreferencesRepository.update { it.copy(extensionLanguages = emptySet()) }
                },
                onToggle = StreamLanguagePreferencesRepository::toggleExtensionLanguage,
            )
        }
    }
}

/** Multi-choice language list in a dropdown, with flags (« 🇫🇷 Français »); « Toutes » clears the choice. */
@Composable
private fun LanguageChipRow(
    title: String,
    description: String,
    isTablet: Boolean,
    languages: List<String>,
    selected: Set<String>,
    onClearSelection: () -> Unit,
    onToggle: (String) -> Unit,
) {
    val anyLabel = stringResource(Res.string.settings_language_any)
    fun label(code: String) = listOfNotNull(languageFlag(code), streamLanguageDisplayName(code)).joinToString(" ")
    val options = remember(languages, anyLabel) {
        listOf(NuvioSelectOption(key = "", label = anyLabel)) +
            languages
                .sortedBy { streamLanguageDisplayName(it).lowercase() }
                .map { code -> NuvioSelectOption(key = code, label = label(code)) }
    }
    SettingsDropdownRow(title = title, description = description, isTablet = isTablet) {
        NuvioDropdownField(
            valueLabel = if (selected.isEmpty()) {
                anyLabel
            } else {
                selected.sortedBy { streamLanguageDisplayName(it).lowercase() }.joinToString(", ") { label(it) }
            },
            options = options,
            selectedKeys = if (selected.isEmpty()) setOf("") else selected,
            multiSelect = true,
            onSelect = { option -> if (option.key.isEmpty()) onClearSelection() else onToggle(option.key) },
        )
    }
}

/** A settings row with a title, a description and a dropdown field below them. */
@Composable
internal fun SettingsDropdownRow(
    title: String,
    description: String,
    isTablet: Boolean,
    field: @Composable () -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isTablet) 20.dp else 16.dp,
                vertical = if (isTablet) 16.dp else 14.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.colors.textPrimary,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textMuted,
            )
        }
        field()
    }
}
