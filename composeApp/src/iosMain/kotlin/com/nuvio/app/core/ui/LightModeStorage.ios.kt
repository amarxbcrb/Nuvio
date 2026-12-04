package com.nuvio.app.core.ui

import platform.Foundation.NSUserDefaults

internal actual object LightModeStorage {
    private const val modeKey = "nuvio_light_mode"

    actual fun load(): String? = NSUserDefaults.standardUserDefaults.stringForKey(modeKey)

    actual fun save(value: String) {
        NSUserDefaults.standardUserDefaults.setObject(value, forKey = modeKey)
    }
}
