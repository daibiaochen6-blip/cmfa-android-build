package com.github.kr328.clash

import android.app.Application
import android.content.Context
import com.github.kr328.clash.common.Global
import com.github.kr328.clash.common.compat.currentProcessName
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.remote.Remote
import com.github.kr328.clash.service.util.sendServiceRecreated
import com.github.kr328.clash.util.clashDir
import java.io.File
import java.io.FileOutputStream

@Suppress("unused")
class MainApplication : Application() {

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)

        Global.init(this)
    }

    override fun onCreate() {
        super.onCreate()

        val processName = currentProcessName

        // Geo databases are only read by the Clash core, which lives in the background
        // process. Copying ~30 MB of assets from the UI process was pure cold-start IO,
        // so it is skipped here and handled (and cached) by the background process.
        if (processName != packageName) {
            extractGeoFiles()
        }

        Log.d("Process $processName started")

        if (processName == packageName) {
            Remote.launch()
        } else {
            sendServiceRecreated()
        }
    }

    /**
     * Copy the geo assets into the Clash dir when missing or stale.
     *
     * The previous implementation re-copied all four files (~30 MB) whenever the package
     * update timestamp changed, synchronously during Application.onCreate. A stamp check
     * plus atomic temp-file rename turns the common (already extracted) case into a few
     * stat() calls instead of tens of megabytes of IO.
     */
    private fun extractGeoFiles() {
        clashDir.mkdirs()

        val prefs = getSharedPreferences("geo_assets", MODE_PRIVATE)
        val info = packageManager.getPackageInfo(packageName, 0)
        val stamp = "${info.lastUpdateTime}:${info.longVersionCode}"

        val names = listOf("geoip.metadb", "geosite.dat", "ASN.mmdb", "BundleMRS.7z")
        val files = names.map { File(clashDir, it) }
        val allPresent = files.all { it.exists() && it.length() > 0L }

        if (prefs.getString("stamp", null) == stamp && allPresent) return

        for ((name, file) in names.zip(files)) {
            val tmp = File(clashDir, "$name.tmp")
            try {
                assets.open(name).use { input ->
                    FileOutputStream(tmp).use { output -> input.copyTo(output) }
                }
                if (file.exists()) file.delete()
                if (!tmp.renameTo(file)) {
                    tmp.copyTo(file, overwrite = true)
                    tmp.delete()
                }
            } catch (e: Exception) {
                tmp.delete()
                Log.w("Extract geo asset $name failed: $e", e)
            }
        }

        prefs.edit().putString("stamp", stamp).apply()
    }

    fun finalize() {
        Global.destroy()
    }
}
