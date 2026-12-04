package com.nuvio.app.core.ui

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences

internal actual object LightModeStorage {
    private const val preferencesName = "nuvio_light_mode"
    private const val modeKey = "mode"
    private const val weakDeviceMemoryBytes = 3L * 1024L * 1024L * 1024L

    private var preferences: SharedPreferences? = null

    /** À appeler au démarrage de l'appli, avant le premier affichage. */
    fun initialize(context: Context) {
        preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val totalMemory = activityManager?.let { manager ->
            ActivityManager.MemoryInfo().also(manager::getMemoryInfo).totalMem
        } ?: 0L
        LightMode.hardwareIsWeak = activityManager?.isLowRamDevice == true ||
            (totalMemory in 1 until weakDeviceMemoryBytes)
    }

    actual fun load(): String? = preferences?.getString(modeKey, null)

    actual fun save(value: String) {
        preferences?.edit()?.putString(modeKey, value)?.apply()
    }
}
