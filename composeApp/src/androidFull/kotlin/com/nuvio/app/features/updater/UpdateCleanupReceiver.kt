package com.nuvio.app.features.updater

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.io.File

/**
 * Juste après l'installation d'une mise à jour, Android envoie MY_PACKAGE_REPLACED :
 * on supprime alors l'APK téléchargé, qui ne sert plus à rien.
 */
class UpdateCleanupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        Thread {
            try {
                deleteDownloadedUpdates(context)
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        fun deleteDownloadedUpdates(context: Context) {
            runCatching { File(context.cacheDir, "updates").deleteRecursively() }
        }
    }
}
