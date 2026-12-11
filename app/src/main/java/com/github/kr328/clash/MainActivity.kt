package com.github.kr328.clash

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import com.example.cmfamochi.AppState
import com.example.cmfamochi.CmfaMochiApp
import ui.feice.mochi.utils.mochiEnableEdgeToEdge

/** Entry point hosting the Mochi Compose UI, backed by the real Clash Meta core/service. */
class MainActivity : ComponentActivity() {
    private var state: AppState? = null

    private val vpnLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            state?.startAfterVpnPermission()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Edge-to-edge must be requested before the activity's own onCreate so the first
        // frame already has the Mochi system-bar treatment (no coloured bar flash).
        mochiEnableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Ask for notification permission after the first frame: requesting it inside
        // onCreate pops a system dialog on top of a not-yet-drawn window and adds a
        // visible stall to cold start.
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            window.decorView.postDelayed({
                if (Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
                }
            }, 1200)
        }

        val appState = AppState(this, onVpnRequest = { vpnLauncher.launch(it) })
        state = appState
        setContent { CmfaMochiApp(appState) }
    }

    override fun onDestroy() {
        state?.dispose()
        super.onDestroy()
    }
}
