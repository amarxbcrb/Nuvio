package com.nuvio.app.core.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Mode léger, pour les appareils peu puissants (projecteurs, box TV, vieux téléphones) :
 * pas de Liquid glass ni de copie de l'écran pour le flou, images plus légères en mémoire.
 * Par défaut il suit la détection de l'appareil ; l'utilisateur peut le forcer dans les réglages.
 */
object LightMode {
    private const val AUTO = "auto"
    private const val ON = "on"
    private const val OFF = "off"

    /** Détecté par la plateforme au démarrage (peu de mémoire). */
    var hardwareIsWeak: Boolean by mutableStateOf(false)

    private var preference: String by mutableStateOf(AUTO)
    private var hasLoaded = false

    fun ensureLoaded() {
        if (hasLoaded) return
        hasLoaded = true
        preference = LightModeStorage.load()?.takeIf { it == ON || it == OFF } ?: AUTO
    }

    val isActive: Boolean
        get() {
            ensureLoaded()
            return when (preference) {
                ON -> true
                OFF -> false
                else -> hardwareIsWeak
            }
        }

    fun setEnabled(enabled: Boolean) {
        ensureLoaded()
        preference = if (enabled) ON else OFF
        LightModeStorage.save(preference)
    }
}

internal expect object LightModeStorage {
    fun load(): String?
    fun save(value: String)
}
