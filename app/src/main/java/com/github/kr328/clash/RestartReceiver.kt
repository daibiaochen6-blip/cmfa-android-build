package com.github.kr328.clash

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.github.kr328.clash.util.startClashService

class RestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                // Read the user's persisted preference instead of the service running-lock.
                // The lock is cleared whenever the service stops, which silently disabled
                // auto-start even when the user had switched it on.
                val enabled = context
                    .getSharedPreferences("mochi_ui", Context.MODE_PRIVATE)
                    .getBoolean("auto_start", false)
                if (enabled) context.startClashService()
            }
        }
    }
}
