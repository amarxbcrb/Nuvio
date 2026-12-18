package com.nuvio.app.features.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import com.nuvio.app.core.ui.glass.GlassSurface
import com.nuvio.app.core.ui.glass.LiquidGlassMaterial
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.nuvio.app.core.ui.glass.GlassSurfaceSettings
import com.nuvio.app.core.ui.glass.forNavigationBar
import com.nuvio.app.core.ui.glass.liquidGlassSurface
import com.nuvio.app.core.ui.glass.nuvioBackdropSource
import com.nuvio.app.core.ui.glass.rememberNuvioBackdrop
import com.nuvio.app.core.ui.glass.LiquidGlassStyle
import com.nuvio.app.core.ui.glass.isLiquidGlassSupported
import com.nuvio.app.core.ui.glass.isLiquidRefractionSupported
import org.jetbrains.compose.resources.StringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.NuvioBottomSheetActionRow
import com.nuvio.app.core.ui.NuvioBottomSheetDivider
import com.nuvio.app.core.ui.NuvioInputField
import com.nuvio.app.core.ui.formatHexColor
import com.nuvio.app.core.ui.parseHexColor
import com.nuvio.app.core.ui.NuvioModalBottomSheet
import com.nuvio.app.core.ui.LocalNuvioSheetBackdrop
import com.nuvio.app.core.ui.nuvioSheetSurface
import com.nuvio.app.core.ui.NuvioPrimaryButton
import com.nuvio.app.core.ui.dismissNuvioBottomSheet
import com.nuvio.app.core.ui.floatingNavigationGlowSupported
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.glass.LiquidGlassEffectDefaults
import com.nuvio.app.core.ui.glass.LiquidGlassEffectLimits
import com.nuvio.app.core.ui.glass.LiquidGlassEffectSettings
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * Keep high-frequency slider draft subscriptions inside the open settings-sheet subtree.
 * Updating a glass effect should not recompose the Appearance settings item behind the modal.
 */
@Composable
internal fun NavigationBarLiquidGlassEffectDrafts(
    content: @Composable (LiquidGlassEffectSettings, LiquidGlassEffectSettings) -> Unit,
) {
    val floatingBarEffects by ThemeSettingsRepository.navBarLiquidGlassBarEffects.collectAsStateWithLifecycle()
    val selectionLensEffects by ThemeSettingsRepository.navBarLiquidGlassSelectionEffects.collectAsStateWithLifecycle()
    content(floatingBarEffects, selectionLensEffects)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun NavigationBarSettingsSheet(
    isTablet: Boolean,
    tabletLayout: Boolean = false,
    selectedStyle: NavBarStyle,
    onStyleSelected: (NavBarStyle) -> Unit,
    glowEnabled: Boolean,
    onGlowChanged: (Boolean) -> Unit,
    defaultIconColorEnabled: Boolean,
    onDefaultIconColorEnabledChanged: (Boolean) -> Unit,
    defaultIconColor: Int,
    onDefaultIconColorChanged: (Int) -> Unit,
    onSaveDefaultIconColor: () -> Unit,
    floatingBarEffects: LiquidGlassEffectSettings,
    onFloatingBarEffectsChanged: (LiquidGlassEffectSettings) -> Unit,
    selectionLensEffects: LiquidGlassEffectSettings,
    onSelectionLensEffectsChanged: (LiquidGlassEffectSettings) -> Unit,
    onSaveLiquidGlassEffectSettings: () -> Unit,
    glassStyle: LiquidGlassStyle = LiquidGlassStyle.Default,
    onGlassStyleChanged: (LiquidGlassStyle) -> Unit = {},
    selectedPosition: NavBarPosition,
    onPositionSelected: (NavBarPosition) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismiss: () -> Unit = {
        // Persist synchronously before beginning any suspend/animation work. This covers both
        // explicit Done and platform dismissal callbacks that may immediately dispose the sheet.
        onSaveLiquidGlassEffectSettings()
        onSaveDefaultIconColor()
        scope.launch {
            dismissNuvioBottomSheet(sheetState, onDismiss)
        }
    }
    var defaultIconColorExpanded by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    NuvioModalBottomSheet(onDismissRequest = dismiss, sheetState = sheetState) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            state = listState,
        ) {
            stickyHeader(key = "navigation-bar-preview") {
                NavigationBarPreviewStickyHeader(
                    listState = listState,
                    selectedStyle = selectedStyle,
                    isTablet = isTablet,
                    glowEnabled = glowEnabled,
                    selectedPosition = selectedPosition,
                    tabletLayout = tabletLayout,
                    floatingBarEffects = floatingBarEffects,
                    selectionLensEffects = selectionLensEffects,
                    defaultIconColorEnabled = defaultIconColorEnabled,
                    defaultIconColor = defaultIconColor,
                    glassStyle = glassStyle,
                )
            }
            if (!isTablet) {
                NavBarStyle.entries.forEach { style ->
                    item(key = style.key) {
                        NuvioBottomSheetActionRow(
                            title = stringResource(style.labelRes),
                            onClick = { onStyleSelected(style) },
                            selected = style == selectedStyle,
                            modifier = Modifier.semantics {
                                role = Role.RadioButton
                                selected = style == selectedStyle
                            },
                            trailingContent = {
                                if (style == selectedStyle) {
                                    Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
                                }
                            },
                        )
                    }
                }
            }
            item {
                // Only the floating pill can move; CLASSIC keeps its fixed place.
                AnimatedVisibility(selectedStyle != NavBarStyle.CLASSIC) {
                    Column {
                        NuvioBottomSheetDivider()
                        Text(
                            text = stringResource(Res.string.settings_nav_bar_position),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
                        )
                        NavBarPosition.entries.forEach { position ->
                            NuvioBottomSheetActionRow(
                                title = stringResource(position.labelRes),
                                onClick = { onPositionSelected(position) },
                                modifier = Modifier.semantics {
                                    role = Role.RadioButton
                                    selected = position == selectedPosition
                                },
                                trailingContent = {
                                    if (position == selectedPosition) {
                                        Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                            )
                        }
                    }
                }
            }
            item {
                AnimatedVisibility(selectedStyle != NavBarStyle.CLASSIC) {
                    Column {
                        NuvioBottomSheetDivider()
                        SettingsSwitchRow(
                            title = stringResource(Res.string.settings_nav_bar_default_icon_color),
                            description = stringResource(Res.string.settings_nav_bar_default_icon_color_description),
                            checked = defaultIconColorEnabled,
                            isTablet = isTablet,
                            onCheckedChange = { enabled ->
                                if (!enabled) defaultIconColorExpanded = false
                                onDefaultIconColorEnabledChanged(enabled)
                            },
                        )
                    }
                }
            }
            item {
                AnimatedVisibility(
                    visible = selectedStyle != NavBarStyle.CLASSIC && defaultIconColorEnabled,
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    defaultIconColorExpanded = !defaultIconColorExpanded
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.settings_nav_bar_default_icon_color_change),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(
                                        if (defaultIconColorExpanded) {
                                            Res.string.settings_nav_bar_default_icon_color_collapse
                                        } else {
                                            Res.string.settings_nav_bar_default_icon_color_expand
                                        },
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        AnimatedVisibility(visible = defaultIconColorExpanded) {
                            NavigationBarIconColorEditor(
                                color = defaultIconColor,
                                isTablet = isTablet,
                                onColorChanged = onDefaultIconColorChanged,
                            )
                        }
                        NuvioBottomSheetDivider()
                    }
                }
            }
            // The glass options (halo, material, effects) moved to the Liquid glass settings sheet.
            item {
                NuvioPrimaryButton(
                    text = stringResource(Res.string.action_done),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    onClick = dismiss,
                )
            }
        }
    }
}


private val LiquidGlassMaterial.labelRes: StringResource
    get() = when (this) {
        LiquidGlassMaterial.LIQUID -> Res.string.settings_nav_bar_glass_material_liquid
        LiquidGlassMaterial.FROSTED -> Res.string.settings_nav_bar_glass_material_frosted
        LiquidGlassMaterial.CLEAR -> Res.string.settings_nav_bar_glass_material_clear
        LiquidGlassMaterial.SOLID -> Res.string.settings_nav_bar_glass_material_solid
        LiquidGlassMaterial.AMOLED -> Res.string.settings_liquid_glass_material_amoled
    }

internal fun navBarGlassShowsLensControls(style: LiquidGlassStyle, refractionSupported: Boolean): Boolean =
    style.usesLens && refractionSupported

@Composable
private fun NavigationBarGlassSettings(
    style: LiquidGlassStyle,
    onStyleChanged: (LiquidGlassStyle) -> Unit,
    floatingBarEffects: LiquidGlassEffectSettings,
    onFloatingBarEffectsChanged: (LiquidGlassEffectSettings) -> Unit,
    selectionLensEffects: LiquidGlassEffectSettings,
    onSelectionLensEffectsChanged: (LiquidGlassEffectSettings) -> Unit,
    isTablet: Boolean,
    /** Title of the effects group; the floating bar's by default. */
    effectsTitle: String? = null,
    /** The selection lens only exists on the navigation bar. */
    showSelectionLens: Boolean = true,
) {
    val refractionSupported = isLiquidRefractionSupported()
    val materials = LiquidGlassMaterial.entries.filter {
        refractionSupported || it != LiquidGlassMaterial.CLEAR
    }
    Column {
        NuvioBottomSheetDivider()
        Text(
            text = stringResource(Res.string.settings_nav_bar_glass),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
        )
        materials.forEach { material ->
            NuvioBottomSheetActionRow(
                title = stringResource(material.labelRes),
                onClick = { onStyleChanged(style.copy(material = material)) },
                modifier = Modifier.semantics {
                    role = Role.RadioButton
                    selected = material == style.material
                },
                trailingContent = {
                    if (material == style.material) {
                        Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
                    }
                },
            )
        }
        SettingsSwitchRow(
            title = stringResource(Res.string.settings_nav_bar_glass_highlight),
            description = stringResource(Res.string.settings_nav_bar_glass_highlight_description),
            checked = style.edgeHighlight,
            isTablet = isTablet,
            onCheckedChange = { onStyleChanged(style.copy(edgeHighlight = it)) },
        )
        AnimatedVisibility(style.usesBackdrop) {
            Column {
                NuvioBottomSheetDivider()
                LiquidGlassEffectGroupHeader(
                    title = effectsTitle ?: stringResource(Res.string.settings_nav_bar_liquid_glass_floating_bar),
                    resetDescription = stringResource(Res.string.settings_nav_bar_liquid_glass_reset_bar),
                    isTablet = isTablet,
                    onReset = {
                        onFloatingBarEffectsChanged(LiquidGlassEffectDefaults.floatingBar)
                        onStyleChanged(
                            style.copy(
                                vibrancy = LiquidGlassStyle.Default.vibrancy,
                                shadow = LiquidGlassStyle.Default.shadow,
                            ),
                        )
                    },
                )
                LiquidGlassEffectControls(
                    effects = floatingBarEffects,
                    onEffectsChanged = onFloatingBarEffectsChanged,
                    limits = LiquidGlassEffectDefaults.floatingBarLimits,
                    showBlur = style.usesBlur,
                    showLens = navBarGlassShowsLensControls(style, refractionSupported),
                    isTablet = isTablet,
                )
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_nav_bar_glass_vibrancy),
                    description = stringResource(Res.string.settings_nav_bar_glass_vibrancy_description),
                    checked = style.vibrancy,
                    isTablet = isTablet,
                    onCheckedChange = { onStyleChanged(style.copy(vibrancy = it)) },
                )
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_nav_bar_glass_shadow),
                    description = stringResource(Res.string.settings_nav_bar_glass_shadow_description),
                    checked = style.shadow,
                    isTablet = isTablet,
                    onCheckedChange = { onStyleChanged(style.copy(shadow = it)) },
                )
                if (refractionSupported && showSelectionLens) {
                    NuvioBottomSheetDivider()
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_nav_bar_glass_selection_lens),
                        description = stringResource(Res.string.settings_nav_bar_glass_selection_lens_description),
                        checked = style.selectionLens,
                        isTablet = isTablet,
                        onCheckedChange = { onStyleChanged(style.copy(selectionLens = it)) },
                    )
                    AnimatedVisibility(style.selectionLens) {
                        Column {
                            LiquidGlassEffectGroupHeader(
                                title = stringResource(Res.string.settings_nav_bar_liquid_glass_selection_lens),
                                resetDescription = stringResource(Res.string.settings_nav_bar_liquid_glass_reset_lens),
                                isTablet = isTablet,
                                onReset = { onSelectionLensEffectsChanged(LiquidGlassEffectDefaults.selectionLens) },
                            )
                            LiquidGlassEffectControls(
                                effects = selectionLensEffects,
                                onEffectsChanged = onSelectionLensEffectsChanged,
                                limits = LiquidGlassEffectDefaults.selectionLensLimits,
                                showBlur = true,
                                showLens = true,
                                isTablet = isTablet,
                            )
                            SettingsSwitchRow(
                                title = stringResource(Res.string.settings_nav_bar_glass_lens_affect_tab_icons),
                                description = stringResource(Res.string.settings_nav_bar_glass_lens_affect_tab_icons_description),
                                checked = selectionLensEffects.affectTabIcons,
                                isTablet = isTablet,
                                onCheckedChange = {
                                    onSelectionLensEffectsChanged(selectionLensEffects.copy(affectTabIcons = it))
                                },
                            )
                            SettingsSwitchRow(
                                title = stringResource(Res.string.settings_nav_bar_glass_lens_affect_floating_bar),
                                description = stringResource(Res.string.settings_nav_bar_glass_lens_affect_floating_bar_description),
                                checked = selectionLensEffects.affectFloatingBar,
                                isTablet = isTablet,
                                onCheckedChange = {
                                    onSelectionLensEffectsChanged(selectionLensEffects.copy(affectFloatingBar = it))
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassEffectControls(
    effects: LiquidGlassEffectSettings,
    onEffectsChanged: (LiquidGlassEffectSettings) -> Unit,
    limits: LiquidGlassEffectLimits,
    showBlur: Boolean,
    showLens: Boolean,
    isTablet: Boolean,
) {
    Column {
        LiquidGlassEffectSlider(
            title = stringResource(Res.string.settings_nav_bar_glass_corner_radius),
            value = effects.cornerRadiusPercent,
            valueRange = 0f..50f,
            steps = 49,
            valueLabel = "${effects.cornerRadiusPercent.roundToInt()}%",
            isTablet = isTablet,
            onValueChange = { onEffectsChanged(effects.copy(cornerRadiusPercent = it)) },
        )
        if (showBlur) {
            LiquidGlassEffectSlider(
                title = stringResource(Res.string.settings_nav_bar_glass_blur_radius),
                value = effects.blurRadiusDp,
                valueRange = 0f..limits.maxBlurRadiusDp,
                steps = limits.maxBlurRadiusDp.roundToInt() - 1,
                valueLabel = "${effects.blurRadiusDp.roundToInt()} dp",
                isTablet = isTablet,
                onValueChange = { onEffectsChanged(effects.copy(blurRadiusDp = it)) },
            )
        }
        if (showLens) {
            LiquidGlassEffectSlider(
                title = stringResource(Res.string.settings_nav_bar_glass_refraction_height),
                value = effects.refractionHeightDp,
                valueRange = 0f..limits.maxRefractionHeightDp,
                steps = limits.maxRefractionHeightDp.roundToInt() - 1,
                valueLabel = "${effects.refractionHeightDp.roundToInt()} dp",
                isTablet = isTablet,
                onValueChange = { onEffectsChanged(effects.copy(refractionHeightDp = it)) },
            )
            LiquidGlassEffectSlider(
                title = stringResource(Res.string.settings_nav_bar_glass_refraction_amount),
                value = effects.refractionAmountDp,
                valueRange = 0f..limits.maxRefractionAmountDp,
                steps = limits.maxRefractionAmountDp.roundToInt() - 1,
                valueLabel = "${effects.refractionAmountDp.roundToInt()} dp",
                isTablet = isTablet,
                onValueChange = { onEffectsChanged(effects.copy(refractionAmountDp = it)) },
            )
        }
        LiquidGlassEffectSlider(
            title = stringResource(Res.string.settings_nav_bar_glass_tint_opacity),
            value = effects.tintOpacity,
            valueRange = 0f..1f,
            steps = 19,
            valueLabel = "${(effects.tintOpacity * 100f).roundToInt()}%",
            isTablet = isTablet,
            onValueChange = { onEffectsChanged(effects.copy(tintOpacity = it)) },
        )
        if (showLens) {
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_nav_bar_glass_chromatic_aberration),
                description = stringResource(Res.string.settings_nav_bar_glass_chromatic_aberration_description),
                checked = effects.chromaticAberration,
                isTablet = isTablet,
                onCheckedChange = { onEffectsChanged(effects.copy(chromaticAberration = it)) },
            )
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_nav_bar_glass_depth_effect),
                description = stringResource(Res.string.settings_nav_bar_glass_depth_effect_description),
                checked = effects.depthEffect,
                isTablet = isTablet,
                onCheckedChange = { onEffectsChanged(effects.copy(depthEffect = it)) },
            )
        }
    }
}


@Composable
private fun LiquidGlassEffectGroupHeader(
    title: String,
    resetDescription: String,
    isTablet: Boolean,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (isTablet) 20.dp else 16.dp,
                end = 8.dp,
                top = 12.dp,
                bottom = 2.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onReset) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = resetDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}


@Composable
private fun NavigationBarPreviewStickyHeader(
    listState: LazyListState,
    selectedStyle: NavBarStyle,
    isTablet: Boolean,
    glowEnabled: Boolean,
    selectedPosition: NavBarPosition,
    tabletLayout: Boolean,
    floatingBarEffects: LiquidGlassEffectSettings,
    selectionLensEffects: LiquidGlassEffectSettings,
    defaultIconColorEnabled: Boolean,
    defaultIconColor: Int,
    glassStyle: LiquidGlassStyle,
    title: String? = null,
) {
    var bounceTrigger by remember { mutableIntStateOf(0) }
    var bounceDirection by remember { mutableStateOf(0f) }

    LaunchedEffect(listState) {
        val gate = NavigationPreviewScrollBounceGate()
        snapshotFlow { listState.canScrollBackward }
            .distinctUntilChanged()
            .collectLatest { canScrollBackward ->
                val direction = gate.onScrollabilityChanged(canScrollBackward)
                    ?: return@collectLatest
                bounceDirection = direction
                bounceTrigger = if (bounceTrigger == Int.MAX_VALUE) 1 else bounceTrigger + 1
            }
    }

    val sheetBackdrop = LocalNuvioSheetBackdrop.current?.backdrop
    val sheetContainerColor = MaterialTheme.nuvio.colors.surfaceSheet

    // Keep the pinned preview opaque during scrolling while matching the shared sheet blur and tint.
    // The gate emits a one-shot request at each top-boundary crossing for the preview bar's JellyMotion springs.
    // Opaque so the rows that scroll under the pinned preview never show through it (they were
    // read cut in half, « Changer la couleur des icônes » under « Touchez la barre… »).
    Column(
        Modifier
            .fillMaxWidth()
            .background(sheetContainerColor.copy(alpha = 1f))
            .drawBehind {
                drawRect(
                    color = Color.White.copy(alpha = 0.10f),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - 1.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()),
                )
            }
            .padding(bottom = 8.dp),
    ) {
        Text(
            text = title ?: stringResource(Res.string.settings_appearance_nav_bar_style),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        NavigationBarPreview(
            style = selectedStyle,
            isTablet = isTablet,
            glowEnabled = glowEnabled,
            position = selectedPosition,
            tabletLayout = tabletLayout,
            floatingBarEffects = floatingBarEffects,
            selectionLensEffects = selectionLensEffects,
            scrollBounceTrigger = bounceTrigger,
            scrollBounceDirection = bounceDirection,
            glassStyle = glassStyle,
            defaultIconColorOverride = if (defaultIconColorEnabled) {
                Color(defaultIconColor or 0xFF000000.toInt())
            } else {
                null
            },
        )
    }
}

@Composable
private fun NavigationBarIconColorEditor(
    color: Int,
    isTablet: Boolean,
    onColorChanged: (Int) -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    var hexCode by remember(color) { mutableStateOf(formatHexColor(color)) }
    LaunchedEffect(color) {
        hexCode = formatHexColor(color)
    }
    val hexLabel = stringResource(Res.string.custom_theme_hex_title)
    val validHex = parseHexColor(hexCode) != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isTablet) 20.dp else 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Reuse the Custom Theme picker so the color channels and swatches stay consistent.
        ThemeColorPicker(
            color = color,
            colorIndex = 0,
            onColorChanged = { updated ->
                onColorChanged(updated)
                hexCode = formatHexColor(updated)
            },
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = hexLabel,
                style = MaterialTheme.typography.labelLarge,
                color = tokens.colors.textPrimary,
            )
            NuvioInputField(
                value = hexCode,
                onValueChange = { value ->
                    hexCode = value
                    parseHexColor(value)?.let(onColorChanged)
                },
                placeholder = "#969CA3",
                modifier = Modifier.semantics { contentDescription = hexLabel },
            )
            if (!validHex) {
                Text(
                    text = stringResource(Res.string.custom_theme_hex_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.colors.danger,
                )
            }
        }
    }
}

@Composable
internal fun LiquidGlassEffectSlider(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    isTablet: Boolean,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
) {
    val safeValue = value.takeIf { it.isFinite() }?.coerceIn(valueRange) ?: valueRange.start
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isTablet) 20.dp else 16.dp,
                vertical = 2.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = safeValue,
            onValueChange = { onValueChange(it.coerceIn(valueRange)) },
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.semantics { contentDescription = title },
        )
    }
}


/**
 * « Liquid glass »: the one set of glass settings of the app (glass halo, material, edge, blur,
 * refraction, tint, shadow, selection lens) and, at the top, the screens it applies to. A screen
 * left unticked keeps its plain look. The pinned preview shows the navigation bar live.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun LiquidGlassSettingsSheet(
    isTablet: Boolean,
    tabletLayout: Boolean,
    selectedStyle: NavBarStyle,
    selectedPosition: NavBarPosition,
    glowEnabled: Boolean,
    onGlowChanged: (Boolean) -> Unit,
    defaultIconColorEnabled: Boolean,
    defaultIconColor: Int,
    floatingBarEffects: LiquidGlassEffectSettings,
    onFloatingBarEffectsChanged: (LiquidGlassEffectSettings) -> Unit,
    selectionLensEffects: LiquidGlassEffectSettings,
    onSelectionLensEffectsChanged: (LiquidGlassEffectSettings) -> Unit,
    onSaveLiquidGlassEffectSettings: () -> Unit,
    glassStyle: LiquidGlassStyle,
    onGlassStyleChanged: (LiquidGlassStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismiss: () -> Unit = {
        onSaveLiquidGlassEffectSettings()
        scope.launch { dismissNuvioBottomSheet(sheetState, onDismiss) }
    }
    val listState = rememberLazyListState()
    NuvioModalBottomSheet(onDismissRequest = dismiss, sheetState = sheetState) {
        val surfaceSettings by ThemeSettingsRepository.glassSurfaceSettings.collectAsStateWithLifecycle()
        // null: the list of elements; otherwise the settings of that element.
        var tabKey by rememberSaveable { mutableStateOf<String?>(null) }
        val tab = tabKey?.let { GlassSurface.fromKey(it) }
        val tabLabel = tab?.let { stringResource(it.labelRes) }.orEmpty()
        com.nuvio.app.core.ui.PlatformBackHandler(enabled = tab != null) { tabKey = null }
        LaunchedEffect(tabKey) { listState.scrollToItem(0) }
        LazyColumn(modifier = Modifier.fillMaxWidth(), state = listState) {
            // Title (with a way back from an element) and the live preview of that element, pinned on top.
            stickyHeader(key = "liquid-glass-header") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.nuvio.colors.surfaceSheet.copy(alpha = 1f))
                        .padding(bottom = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (tab != null) {
                            IconButton(onClick = { tabKey = null }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = stringResource(Res.string.settings_liquid_glass_title),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        } else {
                            Spacer(Modifier.width(16.dp))
                        }
                        Text(
                            text = if (tab != null) tabLabel else stringResource(Res.string.settings_liquid_glass_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    if (tab == GlassSurface.NAVIGATION_BAR) {
                        NavigationBarPreview(
                            style = selectedStyle,
                            isTablet = isTablet,
                            glowEnabled = glowEnabled,
                            position = selectedPosition,
                            tabletLayout = tabletLayout,
                            floatingBarEffects = floatingBarEffects,
                            selectionLensEffects = selectionLensEffects,
                            glassStyle = glassStyle.forNavigationBar(),
                            defaultIconColorOverride = if (defaultIconColorEnabled) {
                                Color(defaultIconColor or 0xFF000000.toInt())
                            } else {
                                null
                            },
                        )
                    } else if (tab != null) {
                        GlassSurfacePreview(surface = tab, label = tabLabel)
                    }
                }
            }
            if (!isLiquidGlassSupported()) {
                item(key = "inactive") {
                    Text(
                        text = stringResource(Res.string.settings_liquid_glass_inactive),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
            }
            if (tab == null) {
                GlassSurfaceGroups.forEach { (groupTitle, surfaces) ->
                    item(key = "group-${surfaces.first().key}") {
                        GlassSurfaceGroup(
                            title = stringResource(groupTitle),
                            surfaces = surfaces,
                            enabledSurfaces = glassStyle.surfaces,
                            onOpen = { tabKey = it.key },
                        )
                    }
                }
            } else {
            item(key = "enabled-$tabKey") {
                val enabled = tab in glassStyle.surfaces
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_liquid_glass_enable, tabLabel),
                    description = stringResource(Res.string.settings_liquid_glass_apply_to_hint),
                    checked = enabled,
                    isTablet = isTablet,
                    onCheckedChange = { on ->
                        onGlassStyleChanged(
                            glassStyle.copy(surfaces = if (on) glassStyle.surfaces + tab else glassStyle.surfaces - tab),
                        )
                    },
                )
            }
            if (tab == GlassSurface.NAVIGATION_BAR) {
                if (floatingNavigationGlowSupported) {
                    item(key = "glow-nav") {
                        Column {
                            NuvioBottomSheetDivider()
                            SettingsSwitchRow(
                                title = stringResource(Res.string.settings_nav_bar_glow),
                                description = stringResource(Res.string.settings_nav_bar_glow_description),
                                checked = glowEnabled,
                                isTablet = isTablet,
                                onCheckedChange = onGlowChanged,
                            )
                        }
                    }
                }
                item(key = "glass-nav") {
                    NavigationBarGlassSettings(
                        style = glassStyle,
                        onStyleChanged = onGlassStyleChanged,
                        floatingBarEffects = floatingBarEffects,
                        onFloatingBarEffectsChanged = onFloatingBarEffectsChanged,
                        selectionLensEffects = selectionLensEffects,
                        onSelectionLensEffectsChanged = onSelectionLensEffectsChanged,
                        isTablet = isTablet,
                    )
                }
            } else {
                val current = surfaceSettings[tab] ?: GlassSurfaceSettings()
                item(key = "glow-$tabKey") {
                    Column {
                        NuvioBottomSheetDivider()
                        SettingsSwitchRow(
                            title = stringResource(Res.string.settings_nav_bar_glow),
                            description = stringResource(Res.string.settings_liquid_glass_glow_description),
                            checked = current.glow,
                            isTablet = isTablet,
                            onCheckedChange = { on -> ThemeSettingsRepository.updateGlassSurfaceSettings(tab) { it.copy(glow = on) } },
                        )
                    }
                }
                item(key = "glass-$tabKey") {
                    NavigationBarGlassSettings(
                        style = current.asStyle(glassStyle),
                        onStyleChanged = { style ->
                            ThemeSettingsRepository.updateGlassSurfaceSettings(tab) { it.withStyle(style) }
                        },
                        floatingBarEffects = current.effects,
                        onFloatingBarEffectsChanged = { effects ->
                            ThemeSettingsRepository.updateGlassSurfaceSettings(tab) {
                                it.copy(
                                    effects = effects.sanitized(
                                        LiquidGlassEffectDefaults.floatingBar,
                                        LiquidGlassEffectDefaults.floatingBarLimits,
                                    ),
                                )
                            }
                        },
                        selectionLensEffects = LiquidGlassEffectDefaults.selectionLens,
                        onSelectionLensEffectsChanged = {},
                        isTablet = isTablet,
                        effectsTitle = tabLabel,
                        showSelectionLens = false,
                    )
                }
            }
            }
            item(key = "done") {
                NuvioPrimaryButton(
                    text = stringResource(Res.string.action_done),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    onClick = dismiss,
                )
            }
        }
    }
}

private val GlassSurface.labelRes: StringResource
    get() = when (this) {
        GlassSurface.NAVIGATION_BAR -> Res.string.settings_liquid_glass_surface_nav
        GlassSurface.HOME -> Res.string.settings_liquid_glass_surface_home
        GlassSurface.RESUME_CARD -> Res.string.settings_liquid_glass_surface_resume
        GlassSurface.DETAILS -> Res.string.settings_liquid_glass_surface_details
        GlassSurface.SOURCES -> Res.string.settings_liquid_glass_surface_sources
        GlassSurface.PLAYER -> Res.string.settings_liquid_glass_surface_player
        GlassSurface.PLAYER_PANELS -> Res.string.settings_liquid_glass_surface_player_panels
        GlassSurface.PLAYER_EPISODES -> Res.string.settings_liquid_glass_surface_player_episodes
        GlassSurface.PLAYER_CARDS -> Res.string.settings_liquid_glass_surface_player_cards
        GlassSurface.CONTEXT_MENU -> Res.string.settings_liquid_glass_surface_menu
        GlassSurface.PROFILE_MENU -> Res.string.settings_liquid_glass_surface_profile
        GlassSurface.POPUPS -> Res.string.settings_liquid_glass_surface_popups
    }


/** The elements, grouped by where they are, listed one under the other. */
private val GlassSurfaceGroups: List<Pair<StringResource, List<GlassSurface>>> = listOf(
    Res.string.settings_liquid_glass_group_pages to listOf(
        GlassSurface.NAVIGATION_BAR,
        GlassSurface.HOME,
        GlassSurface.RESUME_CARD,
        GlassSurface.DETAILS,
    ),
    Res.string.settings_liquid_glass_group_player to listOf(
        GlassSurface.SOURCES,
        GlassSurface.PLAYER,
        GlassSurface.PLAYER_PANELS,
        GlassSurface.PLAYER_EPISODES,
        GlassSurface.PLAYER_CARDS,
    ),
    Res.string.settings_liquid_glass_group_menus to listOf(
        GlassSurface.CONTEXT_MENU,
        GlassSurface.PROFILE_MENU,
        GlassSurface.POPUPS,
    ),
).let { groups ->
        // An element missing from the groups above still shows, at the end of the last group.
        val listed = groups.flatMap { it.second }.toSet()
        val rest = GlassSurface.entries.filterNot { it in listed }
        if (rest.isEmpty()) groups else groups.dropLast(1) + (groups.last().first to groups.last().second + rest)
    }

/** One group of elements: a title, then a card with one row per element (name, state, arrow). */
@Composable
private fun GlassSurfaceGroup(
    title: String,
    surfaces: List<GlassSurface>,
    enabledSurfaces: Set<GlassSurface>,
    onOpen: (GlassSurface) -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(tokens.shapes.card)
                .background(tokens.colors.surfaceCard),
        ) {
            surfaces.forEachIndexed { index, surface ->
                if (index > 0) {
                    Box(
                        Modifier
                            .padding(start = 16.dp)
                            .fillMaxWidth()
                            .height(0.5.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    )
                }
                val enabled = surface in enabledSurfaces
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(surface) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(surface.labelRes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(
                                if (enabled) Res.string.settings_liquid_glass_state_on else Res.string.settings_liquid_glass_state_off,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** A glass card over coloured tiles, drawn with the settings of [surface]. */
@Composable
private fun GlassSurfacePreview(surface: GlassSurface, label: String) {
    val tokens = MaterialTheme.nuvio
    val backdrop = rememberNuvioBackdrop()
    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(156.dp)
            .clip(tokens.shapes.card),
    ) {
        Column(
            Modifier
                .matchParentSize()
                .nuvioBackdropSource(backdrop)
                .background(tokens.colors.surfaceCard)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(3) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) { column ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(tokens.shapes.compactCard)
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(
                                            tokens.colors.accent.copy(alpha = 0.25f + (row + column) * 0.12f),
                                            Color(0xFF2F4F9E).copy(alpha = 0.6f),
                                        ),
                                    ),
                                ),
                        )
                    }
                }
            }
        }
        // A small model of the element itself, drawn with its glass settings.
        fun Modifier.glass(shape: androidx.compose.ui.graphics.Shape): Modifier = liquidGlassSurface(
            backdrop = backdrop,
            shape = shape,
            tint = Color(0xFF0E0E12).copy(alpha = 0.5f),
            fallback = Color(0xFF16161A),
            blurRadius = 16.dp,
            refractionHeight = 10.dp,
            refractionAmount = 16.dp,
            surface = surface,
        )
        val white = Color.White
        val muted = Color.White.copy(alpha = 0.65f)
        fun line(width: androidx.compose.ui.unit.Dp, alpha: Float = 0.55f) =
            Modifier.width(width).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = alpha))
        when (surface) {
            GlassSurface.RESUME_CARD -> Row(
                Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth()
                    .glass(RoundedCornerShape(20.dp)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.width(34.dp).height(48.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2F4F9E)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(label, style = MaterialTheme.typography.labelLarge, color = white, fontWeight = FontWeight.SemiBold)
                    Box(line(110.dp))
                }
                Box(Modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape).background(MaterialTheme.nuvio.colors.accent))
            }
            GlassSurface.DETAILS -> Row(
                Modifier.align(Alignment.Center).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = white,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.glass(RoundedCornerShape(percent = 50)).padding(horizontal = 26.dp, vertical = 12.dp),
                )
                repeat(2) { Box(Modifier.size(44.dp).glass(androidx.compose.foundation.shape.CircleShape)) }
            }
            GlassSurface.SOURCES -> Row(
                Modifier.align(Alignment.Center).padding(horizontal = 16.dp).fillMaxWidth()
                    .glass(RoundedCornerShape(percent = 50)).padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("Français", "Qualité", "Source").forEachIndexed { index, text ->
                    Text(
                        "$text ⌄",
                        style = MaterialTheme.typography.labelLarge,
                        color = white,
                        modifier = Modifier.weight(1f)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(if (index == 0) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                            .padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
            GlassSurface.PLAYER -> Row(
                Modifier.align(Alignment.BottomCenter).padding(12.dp)
                    .glass(RoundedCornerShape(percent = 50)).padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                listOf(Icons.Default.Refresh, Icons.Default.PlayArrow, Icons.Default.SkipNext).forEach {
                    Icon(it, contentDescription = null, tint = white, modifier = Modifier.size(22.dp))
                }
            }
            GlassSurface.PLAYER_PANELS, GlassSurface.PLAYER_EPISODES -> Column(
                Modifier.align(Alignment.CenterEnd).padding(8.dp).width(150.dp).fillMaxHeight()
                    .glass(RoundedCornerShape(18.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = white, fontWeight = FontWeight.Bold)
                repeat(3) { Box(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.10f))) }
            }
            GlassSurface.PLAYER_CARDS -> Row(
                Modifier.align(Alignment.BottomEnd).padding(14.dp)
                    .glass(RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.SkipNext, contentDescription = null, tint = white, modifier = Modifier.size(18.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = white)
            }
            GlassSurface.CONTEXT_MENU -> Column(
                Modifier.align(Alignment.Center).width(190.dp).glass(RoundedCornerShape(18.dp)),
            ) {
                repeat(3) { index ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.12f)))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp)) {
                        Box(line(if (index == 0) 100.dp else 80.dp, 0.7f))
                    }
                }
            }
            GlassSurface.PROFILE_MENU -> Row(
                Modifier.align(Alignment.Center).glass(RoundedCornerShape(22.dp)).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                listOf(Color(0xFFE57373), Color(0xFF64B5F6), Color(0xFF81C784)).forEach { color ->
                    Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(color))
                }
            }
            GlassSurface.POPUPS -> Column(
                Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp).fillMaxWidth().height(96.dp)
                    .glass(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(muted))
                Text(label, style = MaterialTheme.typography.labelLarge, color = white, fontWeight = FontWeight.SemiBold)
                Box(line(140.dp))
            }
            else -> Row(
                // Home: glass cards over the page.
                Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                repeat(3) {
                    Box(
                        Modifier.width(70.dp).height(100.dp).glass(RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(line(44.dp).padding(bottom = 0.dp))
                    }
                }
            }
        }
    }
}
