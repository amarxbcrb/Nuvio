package com.nuvio.app.features.plugins

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.nuvio.app.core.ui.DialogButton
import com.nuvio.app.core.ui.DialogButtonStyle
import com.nuvio.app.core.ui.DialogButtons
import com.nuvio.app.core.ui.DialogSurface
import com.nuvio.app.core.ui.SourceActionTile
import com.nuvio.app.core.ui.SourceDangerColor
import com.nuvio.app.core.ui.SourceItemRow
import com.nuvio.app.core.ui.SourceRepositoryCard
import com.nuvio.app.core.ui.SourceRepositoryStatus
import com.nuvio.app.core.ui.SourceRowAction
import com.nuvio.app.core.ui.SourceRowDivider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.NuvioIconActionButton
import com.nuvio.app.core.ui.NuvioInfoBadge
import com.nuvio.app.core.ui.NuvioInputField
import com.nuvio.app.core.ui.NuvioPrimaryButton
import com.nuvio.app.core.ui.NuvioSectionLabel
import com.nuvio.app.core.ui.NuvioSurfaceCard
import com.nuvio.app.features.plugins.runtime.PluginRuntime
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.plugins_cancel
import nuvio.composeapp.generated.resources.plugins_remove_repo_message
import nuvio.composeapp.generated.resources.plugins_remove_repo_title
import nuvio.composeapp.generated.resources.plugins_action_test
import nuvio.composeapp.generated.resources.plugins_action_settings
import nuvio.composeapp.generated.resources.plugins_tile_remove
import nuvio.composeapp.generated.resources.plugins_tile_copy
import nuvio.composeapp.generated.resources.plugins_tile_refresh
import nuvio.composeapp.generated.resources.plugins_repo_counts
import nuvio.composeapp.generated.resources.plugins_repo_link_copied
import nuvio.composeapp.generated.resources.plugins_badge_disabled
import nuvio.composeapp.generated.resources.plugins_badge_enabled
import nuvio.composeapp.generated.resources.plugins_badge_providers
import nuvio.composeapp.generated.resources.plugins_badge_refreshing
import nuvio.composeapp.generated.resources.plugins_badge_repos
import nuvio.composeapp.generated.resources.plugins_button_install_repo
import nuvio.composeapp.generated.resources.plugins_button_installing
import nuvio.composeapp.generated.resources.plugins_button_test_provider
import nuvio.composeapp.generated.resources.plugins_button_testing
import nuvio.composeapp.generated.resources.plugins_cd_delete_repo
import nuvio.composeapp.generated.resources.plugins_cd_refresh_repo
import nuvio.composeapp.generated.resources.plugins_empty_providers
import nuvio.composeapp.generated.resources.plugins_empty_repos_subtitle
import nuvio.composeapp.generated.resources.plugins_empty_repos_title
import nuvio.composeapp.generated.resources.plugins_enable_globally_desc
import nuvio.composeapp.generated.resources.plugins_enable_globally_title
import nuvio.composeapp.generated.resources.plugins_error_enter_repo_url
import nuvio.composeapp.generated.resources.plugins_group_by_repo_desc
import nuvio.composeapp.generated.resources.plugins_group_by_repo_title
import nuvio.composeapp.generated.resources.plugins_input_manifest_placeholder
import nuvio.composeapp.generated.resources.plugins_message_installed
import nuvio.composeapp.generated.resources.plugins_provider_disabled_by_repo
import nuvio.composeapp.generated.resources.plugins_provider_no_description
import nuvio.composeapp.generated.resources.plugins_provider_version
import nuvio.composeapp.generated.resources.plugins_repo_fallback_label
import nuvio.composeapp.generated.resources.plugins_repo_version
import nuvio.composeapp.generated.resources.plugins_section_add_repo
import nuvio.composeapp.generated.resources.plugins_section_installed_repos
import nuvio.composeapp.generated.resources.plugins_section_overview
import nuvio.composeapp.generated.resources.plugins_section_providers
import nuvio.composeapp.generated.resources.plugins_test_error_title
import nuvio.composeapp.generated.resources.plugins_test_failed
import nuvio.composeapp.generated.resources.plugins_test_results_count
import org.jetbrains.compose.resources.stringResource

@Composable
fun PluginsSettingsPageContent(
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) {
        PluginRepository.initialize()
    }

    val uiState by PluginRepository.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    var repositoryUrl by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var isAdding by remember { mutableStateOf(false) }

    var testingScraperId by remember { mutableStateOf<String?>(null) }
    val testResults = remember { mutableStateMapOf<String, List<PluginRuntimeResult>>() }

    var configuringScraper by remember { mutableStateOf<PluginScraper?>(null) }
    var configuringLayout by remember { mutableStateOf<String?>(null) }

    val sortedRepos = remember(uiState.repositories) {
        uiState.repositories.sortedBy { it.name.lowercase() }
    }
    val repositoryNameByUrl = remember(sortedRepos) {
        sortedRepos.associate { it.manifestUrl to it.name }
    }
    val sortedScrapers = remember(uiState.scrapers, repositoryNameByUrl) {
        uiState.scrapers.sortedWith(
            compareBy<PluginScraper>(
                { repositoryNameByUrl[it.repositoryUrl]?.lowercase() ?: it.repositoryUrl.lowercase() },
                { it.name.lowercase() },
            ),
        )
    }

    val repoFallbackLabel = stringResource(Res.string.plugins_repo_fallback_label)
    val testFailedDefault = stringResource(Res.string.plugins_test_failed)
    val testErrorTitle = stringResource(Res.string.plugins_test_error_title)
    val installedTemplate = stringResource(Res.string.plugins_message_installed)
    val enterRepoUrlError = stringResource(Res.string.plugins_error_enter_repo_url)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NuvioSectionLabel(stringResource(Res.string.plugins_section_overview))
        NuvioSurfaceCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                NuvioInfoBadge(text = stringResource(Res.string.plugins_badge_repos, sortedRepos.size))
                NuvioInfoBadge(text = stringResource(Res.string.plugins_badge_providers, sortedScrapers.size))
                NuvioInfoBadge(
                    text = if (uiState.pluginsEnabled) {
                        stringResource(Res.string.plugins_badge_enabled)
                    } else {
                        stringResource(Res.string.plugins_badge_disabled)
                    },
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.plugins_enable_globally_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(Res.string.plugins_enable_globally_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = uiState.pluginsEnabled,
                    onCheckedChange = { PluginRepository.setPluginsEnabled(it) },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.plugins_group_by_repo_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(Res.string.plugins_group_by_repo_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = uiState.groupStreamsByRepository,
                    onCheckedChange = { PluginRepository.setGroupStreamsByRepository(it) },
                )
            }
        }

        NuvioSectionLabel(stringResource(Res.string.plugins_section_add_repo))
        NuvioSurfaceCard {
            NuvioInputField(
                value = repositoryUrl,
                onValueChange = {
                    repositoryUrl = it
                    message = null
                },
                placeholder = stringResource(Res.string.plugins_input_manifest_placeholder),
            )
            Spacer(modifier = Modifier.height(16.dp))
            NuvioPrimaryButton(
                text = if (isAdding) {
                    stringResource(Res.string.plugins_button_installing)
                } else {
                    stringResource(Res.string.plugins_button_install_repo)
                },
                enabled = repositoryUrl.isNotBlank() && !isAdding,
                onClick = {
                    val requested = repositoryUrl.trim()
                    if (requested.isBlank()) {
                        message = enterRepoUrlError
                        return@NuvioPrimaryButton
                    }
                    isAdding = true
                    message = null
                    coroutineScope.launch {
                        when (val result = PluginRepository.addRepository(requested)) {
                            is AddPluginRepositoryResult.Success -> {
                                repositoryUrl = ""
                                message = installedTemplate.replace("%1\$s", result.repository.name)
                            }
                            is AddPluginRepositoryResult.Error -> {
                                message = result.message
                            }
                        }
                        isAdding = false
                    }
                },
            )
            message?.let { text ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // One card per repository, with its providers inside, like the CloudStream repositories.
        NuvioSectionLabel(stringResource(Res.string.plugins_section_installed_repos))
        if (sortedRepos.isEmpty() && sortedScrapers.isEmpty()) {
            NuvioSurfaceCard {
                Text(
                    text = stringResource(Res.string.plugins_empty_repos_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.plugins_empty_repos_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val scrapersByRepo = sortedScrapers.groupBy { it.repositoryUrl }
            // Repositories first, then providers whose repository is no longer listed.
            val orphanUrls = scrapersByRepo.keys.filter { url -> sortedRepos.none { it.manifestUrl == url } }
            val cards: List<Pair<PluginRepositoryItem?, String>> =
                sortedRepos.map { it to it.manifestUrl } + orphanUrls.map { null to it }
            cards.forEach { (repo, url) ->
                val scrapers = scrapersByRepo[url].orEmpty()
                PluginRepositoryCard(
                    repo = repo,
                    repositoryUrl = url,
                    title = repo?.name ?: url.fallbackRepositoryLabel(repoFallbackLabel),
                    scrapers = scrapers,
                    testingScraperId = testingScraperId,
                    testResults = testResults,
                    onConfigure = { scraper ->
                        coroutineScope.launch {
                            val layout = PluginRuntime.getPluginSettingsLayout(scraper.code, scraper.id)
                            if (layout != null) {
                                configuringScraper = scraper
                                configuringLayout = layout
                            }
                        }
                    },
                    onTest = { scraper ->
                        testingScraperId = scraper.id
                        coroutineScope.launch {
                            PluginRepository.testScraper(scraper.id)
                                .onSuccess { results -> testResults[scraper.id] = results }
                                .onFailure { error ->
                                    testResults[scraper.id] = listOf(
                                        PluginRuntimeResult(
                                            title = testErrorTitle,
                                            name = error.message ?: testFailedDefault,
                                            url = "about:error",
                                        ),
                                    )
                                }
                            testingScraperId = null
                        }
                    },
                )
            }
        }
    }

    if (configuringScraper != null && configuringLayout != null) {
        PluginSettingsDialog(
            scraperId = configuringScraper!!.id,
            scraperName = configuringScraper!!.name,
            layoutJson = configuringLayout!!,
            onDismiss = {
                configuringScraper = null
                configuringLayout = null
            }
        )
    }
}

@Composable
private fun PluginRepositoryCard(
    repo: PluginRepositoryItem?,
    repositoryUrl: String,
    title: String,
    scrapers: List<PluginScraper>,
    testingScraperId: String?,
    testResults: Map<String, List<PluginRuntimeResult>>,
    onConfigure: (PluginScraper) -> Unit,
    onTest: (PluginScraper) -> Unit,
) {
    var expanded by rememberSaveable(repositoryUrl) { mutableStateOf(false) }
    var message by remember(repositoryUrl) { mutableStateOf<String?>(null) }
    var confirmRemove by remember(repositoryUrl) { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    val linkCopied = stringResource(Res.string.plugins_repo_link_copied)
    val active = scrapers.count { it.enabled }
    SourceRepositoryCard(
        title = title,
        summary = stringResource(Res.string.plugins_repo_counts, scrapers.size, active),
        expanded = expanded,
        onToggleExpanded = { expanded = !expanded },
        status = when {
            repo?.errorMessage != null -> SourceRepositoryStatus.Error
            repo?.isRefreshing == true -> SourceRepositoryStatus.Refreshing
            else -> SourceRepositoryStatus.Ok
        },
        error = repo?.errorMessage,
        message = message,
        tiles = if (repo == null) {
            null
        } else {
            {
                SourceActionTile(
                    icon = Icons.Rounded.Refresh,
                    label = stringResource(Res.string.plugins_tile_refresh),
                    enabled = !repo.isRefreshing,
                ) { PluginRepository.refreshRepository(repo.manifestUrl, pushAfterRefresh = true) }
                SourceActionTile(
                    icon = Icons.Rounded.ContentCopy,
                    label = stringResource(Res.string.plugins_tile_copy),
                ) {
                    clipboardManager.setText(AnnotatedString(repo.manifestUrl))
                    message = linkCopied
                }
                SourceActionTile(
                    icon = Icons.Rounded.Delete,
                    label = stringResource(Res.string.plugins_tile_remove),
                    tint = SourceDangerColor,
                ) { confirmRemove = true }
            }
        },
    ) {
        if (scrapers.isEmpty()) {
            SourceRowDivider()
            Text(
                text = stringResource(Res.string.plugins_empty_providers),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            )
        }
        scrapers.forEach { scraper ->
            SourceRowDivider()
            val isTesting = testingScraperId == scraper.id
            val results = testResults[scraper.id]
            SourceItemRow(
                title = scraper.name,
                subtitle = listOfNotNull(
                    scraper.supportedTypes.joinToString(" · ").takeIf { it.isNotBlank() },
                    stringResource(Res.string.plugins_provider_version, scraper.version),
                    if (!scraper.manifestEnabled) stringResource(Res.string.plugins_provider_disabled_by_repo) else null,
                ).joinToString(" · "),
                checked = scraper.enabled,
                switchEnabled = scraper.manifestEnabled,
                onCheckedChange = { PluginRepository.toggleScraper(scraper.id, it) },
                actions = {
                    if (scraper.hasSettings) {
                        SourceRowAction(
                            icon = Icons.Rounded.Settings,
                            label = stringResource(Res.string.plugins_action_settings),
                        ) { onConfigure(scraper) }
                    }
                    SourceRowAction(
                        icon = Icons.Rounded.Bolt,
                        label = if (isTesting) {
                            stringResource(Res.string.plugins_button_testing)
                        } else {
                            stringResource(Res.string.plugins_action_test)
                        },
                        enabled = !isTesting,
                    ) { onTest(scraper) }
                },
                footer = if (results.isNullOrEmpty()) {
                    null
                } else {
                    {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(Res.string.plugins_test_results_count, results.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        results.take(8).forEach { result ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = result.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = result.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
            )
        }
    }
    if (confirmRemove && repo != null) {
        DialogSurface(
            onDismissRequest = { confirmRemove = false },
            title = stringResource(Res.string.plugins_remove_repo_title, repo.name),
            message = stringResource(Res.string.plugins_remove_repo_message, scrapers.size),
        ) {
            DialogButtons {
                DialogButton(text = stringResource(Res.string.plugins_cancel), onClick = { confirmRemove = false })
                DialogButton(
                    text = stringResource(Res.string.plugins_tile_remove),
                    style = DialogButtonStyle.Destructive,
                    onClick = {
                        confirmRemove = false
                        PluginRepository.removeRepository(repo.manifestUrl)
                    },
                )
            }
        }
    }
}

private fun String.fallbackRepositoryLabel(fallback: String): String {
    val withoutQuery = substringBefore("?")
    val withoutManifest = withoutQuery.removeSuffix("/manifest.json")
    val host = withoutManifest.substringAfter("://", withoutManifest).substringBefore('/')
    return host.ifBlank {
        withoutManifest.substringAfterLast('/').ifBlank { fallback }
    }
}
