package com.nuvio.app.features.trakt

internal expect object TraktCredentialsStorage {
    fun loadClientId(): String?
    fun loadClientSecret(): String?
    fun save(clientId: String, clientSecret: String)
}
