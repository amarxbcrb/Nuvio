package com.nuvio.app.features.streams

import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.addons.enabledAddons
import com.nuvio.app.features.plugins.PluginRepository

/**
 * Every installed source that can be a favorite, for the settings page (no title is open there):
 * the stream addons, the plugin providers and the CloudStream extensions, for films and series.
 * The ids are the same as on the links screen, so a favorite chosen here is the same favorite.
 */
/** Kind of an installed source, to group the favorite list in the settings. */
internal enum class FavoriteSourceKind { ADDON, PLUGIN, EXTENSION, OTHER }

/** Installed sources with their kind (addon, plugin, CloudStream extension), by source id. */
internal fun installedFavoriteSourceKinds(): Map<String, FavoriteSourceKind> {
    val kinds = linkedMapOf<String, FavoriteSourceKind>()
    collectFavoriteSourceOptions { option, kind -> kinds.putIfAbsent(option.id, kind) }
    return kinds
}

internal fun installedFavoriteSourceOptions(): List<StreamSourceOption> {
    val options = mutableListOf<StreamSourceOption>()
    collectFavoriteSourceOptions { option, _ -> options += option }
    return options.distinctBy { it.id }
}

private fun collectFavoriteSourceOptions(add: (StreamSourceOption, FavoriteSourceKind) -> Unit) {
    val types = listOf("movie", "series")
    val addons = AddonRepository.uiState.value.addons.enabledAddons().mapNotNull { addon ->
        val manifest = addon.manifest ?: return@mapNotNull null
        val hasStreams = manifest.resources.any { resource ->
            resource.name == "stream" && resource.types.any { it in types }
        }
        if (!hasStreams) return@mapNotNull null
        StreamSourceOption(
            id = addon.streamAddonInstanceId(manifest.id),
            name = addon.displayTitle.ifBlank { manifest.name },
        )
    }
    addons.forEach { add(it, FavoriteSourceKind.ADDON) }
    if (!AppFeaturePolicy.pluginsEnabled) return
    PluginRepository.initialize()
    val pluginState = PluginRepository.uiState.value
    val plugins = types
        .flatMap { PluginRepository.getEnabledScrapersForType(it) }
        .distinctBy { it.id }
        .toPluginProviderGroups(
            repositories = pluginState.repositories,
            groupByRepository = pluginState.groupStreamsByRepository,
        )
        .map { StreamSourceOption(it.addonId, it.addonName) }
    val extensions = types
        .flatMap { cloudStreamProviderGroupsForRequest(it, request = null) }
        .map { StreamSourceOption(it.addonId, it.addonName) }
    plugins.forEach { add(it, FavoriteSourceKind.PLUGIN) }
    extensions.forEach { add(it, FavoriteSourceKind.EXTENSION) }
}
