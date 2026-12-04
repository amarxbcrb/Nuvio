package com.nuvio.app.features.trakt

import android.content.Context
import android.content.SharedPreferences

internal actual object TraktCredentialsStorage {
    private const val preferencesName = "nuvio_trakt_credentials"
    private const val clientIdKey = "client_id"
    private const val clientSecretKey = "client_secret"

    private var preferences: SharedPreferences? = null

    fun initialize(context: Context) {
        preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
    }

    actual fun loadClientId(): String? = preferences?.getString(clientIdKey, null)

    actual fun loadClientSecret(): String? = preferences?.getString(clientSecretKey, null)

    actual fun save(clientId: String, clientSecret: String) {
        preferences?.edit()
            ?.putString(clientIdKey, clientId)
            ?.putString(clientSecretKey, clientSecret)
            ?.apply()
    }
}
