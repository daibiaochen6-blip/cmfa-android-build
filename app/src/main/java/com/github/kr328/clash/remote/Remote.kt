package com.github.kr328.clash.remote

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.github.kr328.clash.ApkBrokenActivity
import com.github.kr328.clash.AppCrashedActivity
import com.github.kr328.clash.common.Global
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.common.util.intent
import com.github.kr328.clash.store.AppStore
import com.github.kr328.clash.util.ApplicationObserver
import com.github.kr328.clash.util.verifyApk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

object Remote {
    val broadcasts: Broadcasts = Broadcasts(Global.application)
    val service: Service = Service(Global.application) {
        ApplicationObserver.createdActivities.forEach { it.finish() }

        val intent = AppCrashedActivity::class.intent
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        Global.application.startActivity(intent)
    }

    private val visible = Channel<Boolean>(Channel.CONFLATED)

    fun launch() {
        ApplicationObserver.attach(Global.application)

        val handler = Handler(Looper.getMainLooper())
        var pendingBind: Runnable? = null

        ApplicationObserver.onVisibleChanged {
            if(it) {
                Log.d("App becomes visible")
                // Bind shortly after the first frame instead of during activity start:
                // binding forks/attaches the :background process, and having that happen
                // on top of the initial Compose measure/layout is a visible stall.
                val bind = Runnable {
                    pendingBind = null
                    service.bind()
                    broadcasts.register()
                }
                pendingBind?.let(handler::removeCallbacks)
                pendingBind = bind
                handler.postDelayed(bind, 400)
            }
            else {
                Log.d("App becomes invisible")
                pendingBind?.let(handler::removeCallbacks)
                pendingBind = null
                service.unbind()
                broadcasts.unregister()
            }
        }

        // Mochi rebuild uses a different signature; skip upstream APK integrity check.
        // Global.launch(Dispatchers.IO) { verifyApp() }
    }

    private suspend fun verifyApp() {
        val context = Global.application
        val store = AppStore(context)
        val updatedAt = getLastUpdated(context)

        if (store.updatedAt != updatedAt) {
            if (!context.verifyApk()) {
                ApplicationObserver.createdActivities.forEach { it.finish() }

                val intent = ApkBrokenActivity::class.intent
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

                return context.startActivity(intent)
            } else {
                store.updatedAt = updatedAt
            }
        }
    }

    private fun getLastUpdated(context: Context): Long {
        return context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
    }
}