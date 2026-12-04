package com.nuvio.app.features.trakt

import platform.Foundation.NSUserDefaults

internal actual object TraktCredentialsStorage {
    private const val clientIdKey = "trakt_user_client_id"
    private const val clientSecretKey = "trakt_user_client_secret"

    actual fun loadClientId(): String? =
        NSUserDefaults.standardUserDefaults.stringForKey(clientIdKey)

    actual fun loadClientSecret(): String? =
        NSUserDefaults.standardUserDefaults.stringForKey(clientSecretKey)

    actual fun save(clientId: String, clientSecret: String) {
        NSUserDefaults.standardUserDefaults.setObject(clientId, forKey = clientIdKey)
        NSUserDefaults.standardUserDefaults.setObject(clientSecret, forKey = clientSecretKey)
    }
}
