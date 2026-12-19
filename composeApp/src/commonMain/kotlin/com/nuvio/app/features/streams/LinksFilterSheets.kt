package com.nuvio.app.features.streams

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.GlassCheckRow
import com.nuvio.app.core.ui.nuvio
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.links_all
import nuvio.composeapp.generated.resources.links_favorite_sources
import nuvio.composeapp.generated.resources.links_favorites_first
import nuvio.composeapp.generated.resources.links_filters
import nuvio.composeapp.generated.resources.links_hide_sources
import nuvio.composeapp.generated.resources.links_profile_settings
import nuvio.composeapp.generated.resources.links_profiles_title
import nuvio.composeapp.generated.resources.links_source
import nuvio.composeapp.generated.resources.links_version
import nuvio.composeapp.generated.resources.stream_search_all_profile_info
import org.jetbrains.compose.resources.stringResource

/*
 * The three Liquid glass menus of the links screen: the profiles (« Français »), the sources found
 * for the title with their favorite heart, and the filters (favorites only or first, dubbed or
 * subtitled first). Each tells, when it closes, whether the links must be searched again.
 */

/** Only the existing profiles: one tap chooses the profile of this title. */
@Composable
internal fun LinksProfilePickerSheet(onDismiss: (changed: Boolean) -> Unit) {
    val titleKey = StreamProfileRepository.currentTitleKey
    remember(titleKey) { StreamProfileRepository.activateForTitle(titleKey) }
    val initialSignature = remember { searchSignature(titleKey) }
    val profiles by StreamProfileRepository.profiles.collectAsStateWithLifecycle()
    val active by StreamProfileRepository.active.collectAsStateWithLifecycle()
    GlassStreamSheet(
        title = stringResource(Res.string.links_profiles_title),
        onDismiss = { onDismiss(searchSignature(titleKey) != initialSignature) },
    ) { close ->
        (profiles + StreamProfile.ALL).forEach { profile ->
            GlassCheckRow(
                title = profile.displayName(),
                checked = profile == active,
                onCheckedChange = {
                    StreamProfileRepository.select(profile)
                    close()
                },
            )
        }
    }
}

/**
 * Every source found for the title: a tap shows only its links, the heart adds it to the
 * favorites of the chosen profile or takes it out.
 */
@Composable
internal fun LinksSourcesSheet(
    sources: List<Triple<String, String, Int>>,
    selected: String?,
    onSelect: (String?) -> Unit,
    onDismiss: (changed: Boolean) -> Unit,
) {
    val titleKey = StreamProfileRepository.currentTitleKey
    val initialSignature = remember { searchSignature(titleKey) }
    GlassStreamSheet(
        title = stringResource(Res.string.links_source),
        onDismiss = { onDismiss(searchSignature(titleKey) != initialSignature) },
    ) { close ->
        GlassCheckRow(
            title = stringResource(Res.string.links_all),
            checked = selected == null,
            onCheckedChange = {
                onSelect(null)
                close()
            },
        )
        sources.forEach { (id, name, count) ->
            GlassCheckRow(
                title = "$name ($count)",
                checked = selected == id,
                onCheckedChange = {
                    onSelect(id)
                    close()
                },
                trailing = { FavoriteHeartButton(addonId = id, size = 40.dp) },
            )
        }
    }
}

/** Favorites only or first, and the version that comes first (dubbed, subtitled…). */
@Composable
internal fun LinksFiltersSheet(
    onOpenProfileSettings: () -> Unit,
    onDismiss: (changed: Boolean) -> Unit,
) {
    val titleKey = StreamProfileRepository.currentTitleKey
    remember(titleKey) { StreamProfileRepository.activateForTitle(titleKey) }
    val initialSignature = remember { searchSignature(titleKey) }
    val active by StreamProfileRepository.active.collectAsStateWithLifecycle()
    val favoritesOnly by StreamSearchScopeRepository.favoritesOnly.collectAsStateWithLifecycle()
    val preferences by StreamLanguagePreferencesRepository.preferences.collectAsStateWithLifecycle()
    val finish: () -> Unit = {
        // « Favorites only » without any favorite would show nothing.
        if (StreamSearchScopeRepository.favoritesOnly.value && PinnedStreamSourcesRepository.pinnedSourceIds.value.isEmpty()) {
            StreamSearchScopeRepository.setFavoritesOnly(false)
        }
        onDismiss(searchSignature(titleKey) != initialSignature)
    }
    GlassStreamSheet(
        title = stringResource(Res.string.links_filters),
        subtitle = active.displayName(),
        onDismiss = finish,
    ) { close ->
        if (!active.hasPreferences) {
            Text(
                text = stringResource(Res.string.stream_search_all_profile_info),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.nuvio.colors.textMuted,
            )
            return@GlassStreamSheet
        }
        SheetSectionLabel(stringResource(Res.string.links_favorite_sources))
        GlassCheckRow(
            title = stringResource(Res.string.links_favorites_first),
            checked = !favoritesOnly,
            onCheckedChange = { StreamSearchScopeRepository.setFavoritesOnly(false) },
        )
        GlassCheckRow(
            title = stringResource(Res.string.links_hide_sources),
            checked = favoritesOnly,
            onCheckedChange = { StreamSearchScopeRepository.setFavoritesOnly(true) },
        )
        SheetSectionLabel(stringResource(Res.string.links_version))
        StreamDubMode.entries.forEach { mode ->
            GlassCheckRow(
                title = stringResource(mode.labelRes),
                checked = preferences.dubMode == mode,
                onCheckedChange = { StreamLanguagePreferencesRepository.update { it.copy(dubMode = mode) } },
            )
        }
        // Languages, subtitles and new profiles stay in the full profile settings.
        GlassCheckRow(
            title = stringResource(Res.string.links_profile_settings, active.name),
            checked = false,
            onCheckedChange = {
                close()
                onOpenProfileSettings()
            },
        )
    }
}

@Composable
private fun SheetSectionLabel(text: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.nuvio.colors.textMuted,
        )
    }
}
