package com.nuvio.app.features.trakt

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Clés de l'application Trakt. Celles saisies dans Réglages > Intégrations > Trakt
 * passent avant celles de local.properties (TraktConfig).
 */
object TraktCredentials {
    private val _userClientId = MutableStateFlow("")
    val userClientId: StateFlow<String> = _userClientId.asStateFlow()

    private val _userClientSecret = MutableStateFlow("")
    val userClientSecret: StateFlow<String> = _userClientSecret.asStateFlow()

    private var hasLoaded = false

    fun ensureLoaded() {
        if (hasLoaded) return
        hasLoaded = true
        _userClientId.value = TraktCredentialsStorage.loadClientId().orEmpty().trim()
        _userClientSecret.value = TraktCredentialsStorage.loadClientSecret().orEmpty().trim()
    }

    val clientId: String
        get() {
            ensureLoaded()
            return _userClientId.value.ifBlank { TraktConfig.CLIENT_ID.trim() }
        }

    val clientSecret: String
        get() {
            ensureLoaded()
            return _userClientSecret.value.ifBlank { TraktConfig.CLIENT_SECRET.trim() }
        }

    fun save(clientId: String, clientSecret: String) {
        ensureLoaded()
        val id = clientId.trim()
        val secret = clientSecret.trim()
        if (id == _userClientId.value && secret == _userClientSecret.value) return
        _userClientId.value = id
        _userClientSecret.value = secret
        TraktCredentialsStorage.save(id, secret)
        TraktAuthRepository.onCredentialsChanged()
    }
}
