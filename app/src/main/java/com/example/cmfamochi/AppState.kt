package com.example.cmfamochi

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.core.model.LogMessage
import com.github.kr328.clash.core.model.ProxySort
import com.github.kr328.clash.core.model.TunnelState
import com.github.kr328.clash.design.store.UiStore
import com.github.kr328.clash.remote.Broadcasts
import com.github.kr328.clash.remote.Remote
import com.github.kr328.clash.remote.StatusClient
import com.github.kr328.clash.service.model.AccessControlMode
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.service.remote.ILogObserver
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.util.startClashService
import com.github.kr328.clash.util.stopClashService
import com.github.kr328.clash.util.withClash
import com.github.kr328.clash.util.withProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ui.feice.mochi.theme.ColorSchemeMode
import android.security.NetworkSecurityPolicy
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.UUID
import java.util.Date
import java.util.Locale
import java.util.UUID

object Routes {
    const val Main = "main"
    const val Configs = "configs"
    const val Proxies = "proxies"
    const val Logs = "logs"
    const val Help = "help"
    const val About = "about"
    const val AccessControl = "access-control"
}

/** Proxy node info exposed by the Clash core. */
data class NodeInfo(val name: String, val type: String, val delay: Int, val isGroup: Boolean)
data class ProxyGroupInfo(val name: String, val type: String, val now: String, val nodes: List<NodeInfo>)
data class LogEntry(val id: Long, val time: String, val level: String, val message: String)

data class AppInfo(val label: String, val packageName: String, var enabled: Boolean = false)

/** Editable fields of an existing subscription, read back from the profile manager. */
data class ProfileDetail(
    val name: String,
    val source: String,
    val ageKey: String,
    val isUrl: Boolean,
)

enum class Appearance { System, Light, Dark }

/**
 * Where the accent palette comes from. [Ios] takes the iOS system semantic colours from
 * the mochi-ios module instead of generating a Material palette from a seed.
 */
enum class ColorSource { Wallpaper, Custom, Ios }


/**
 * UI state backed by the real Clash Meta service (core + service modules from upstream v2.11.37).
 * All settings are persisted via the same SharedPreferences the service process reads.
 */
class AppState(
    context: Context,
    private val onVpnRequest: (Intent) -> Unit = {},
) {
    private val app = context.applicationContext
    private val statusClient = StatusClient(app)
    private val serviceStore = ServiceStore(app)
    private val uiStore = UiStore(app)
    private val uiPrefs = app.getSharedPreferences("mochi_ui", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var running by mutableStateOf(false)
        private set
    var configName by mutableStateOf("未选择配置")
        private set
    var profileNames by mutableStateOf<List<String>>(emptyList())
        private set
    var modeIndex by mutableIntStateOf(2) // 默认规则
    var trafficTotal by mutableLongStateOf(0L)
        private set
    var totalUpload by mutableLongStateOf(0L)
        private set
    var totalDownload by mutableLongStateOf(0L)
        private set
    /** Bytes per second, derived from the growth of the packed traffic counter. */
    var uploadSpeed by mutableLongStateOf(0L)
        private set
    var downloadSpeed by mutableLongStateOf(0L)
        private set

    /** Groups whose delay test is running right now, so the list can show progress. */
    var testingGroups by mutableStateOf<Set<String>>(emptySet())
        private set

    /** Groups that finished at least one test; lets "0 ms" be reported as a timeout. */
    var testedGroups by mutableStateOf<Set<String>>(emptySet())
        private set

    var autoStart by mutableStateOf(false)
    var tunMode by mutableStateOf(true)
    var allowLan by mutableStateOf(false)
    var httpProxy by mutableStateOf(true)
    var dnsHijack by mutableStateOf(true)
    var ipv6 by mutableStateOf(false)

    var mixedPort by mutableStateOf("7890")
    var socksPort by mutableStateOf("7891")
    var dnsPort by mutableStateOf("1053")

    var appearance by mutableStateOf(Appearance.System)
    var colorSource by mutableStateOf(ColorSource.Wallpaper)
    var customColor by mutableStateOf(Color(0xFF4A7DFF))
    /** Liquid glass materials (real-time blur/refraction) instead of plain Mochi surfaces. */
    var liquidGlass by mutableStateOf(false)
    /** Show the tab labels under the bar icons; false keeps the bar icon-only. */
    var tabBarLabels by mutableStateOf(true)
    /** Let the navigation host render the predictive back animation. */
    var predictiveBack by mutableStateOf(true)
    /** Collapse the tab bar into its compact round capsule while the page scrolls; opt-in. */
    var collapseBarOnScroll by mutableStateOf(false)
    /** Sort the node list by measured delay, fastest first; untested nodes sink to the end. */
    var sortNodesByDelay by mutableStateOf(false)
    /** Live filter typed into the node page search field. */
    var nodeQuery by mutableStateOf("")
    /** Non-null while the last import attempt could not reach the subscription URL. */
    var importError by mutableStateOf<String?>(null)


    var accessMode by mutableIntStateOf(1)
    var accessApps by mutableStateOf<List<AppInfo>>(emptyList())
    var accessLoading by mutableStateOf(false)
        private set
    var accessError by mutableStateOf<String?>(null)
        private set
    var accessQuery by mutableStateOf("")

    var proxyGroups by mutableStateOf<List<ProxyGroupInfo>>(emptyList())
    var logs by mutableStateOf<List<LogEntry>>(emptyList())
    private var logSeq = 0L
    private val mainHandler = Handler(Looper.getMainLooper())

    val accessModeLabel: String
        get() = accessModes[accessMode]

    val enabledAppCount: Int
        get() = accessApps.count { it.enabled }

    /** Node the first selector currently resolves to, empty when nothing is selected. */
    val currentNodeName: String
        get() = proxyGroups.firstOrNull { it.now.isNotBlank() }?.now.orEmpty()

    /** Delay of that node in milliseconds, or -1 when the core has not measured it yet. */
    val currentNodeDelay: Int
        get() = proxyGroups.asSequence()
            .firstOrNull { it.now.isNotBlank() }
            ?.let { group -> group.nodes.firstOrNull { it.name == group.now }?.delay }
            ?: -1

    private var profiles by
        mutableStateOf<List<Profile>>(emptyList())
    /** Last import that failed the reachability probe, kept for the "import anyway" path. */
    private var pendingImportName: String? = null
    private var pendingImportUrl: String? = null
    private var pendingImportAge: String = ""
    private var pollJob: Job? = null
    private var restartJob: Job? = null
    private var broadcastObserver: Broadcasts.Observer? = null
    private var logObserverAttached = false

    init {
        appearance = Appearance.entries.getOrNull(uiPrefs.getInt("appearance", 0)) ?: Appearance.System
        colorSource = ColorSource.entries.getOrNull(uiPrefs.getInt("color_source", 0)) ?: ColorSource.Wallpaper
        customColor = Color(uiPrefs.getInt("custom_color", 0xFF4A7DFF.toInt()))
        liquidGlass = uiPrefs.getBoolean("liquid_glass", false)
        tabBarLabels = uiPrefs.getBoolean("tab_bar_labels", true)
        predictiveBack = uiPrefs.getBoolean("predictive_back", true)
        collapseBarOnScroll = uiPrefs.getBoolean("collapse_bar_on_scroll", false)
        sortNodesByDelay = uiPrefs.getBoolean("sort_nodes_by_delay", false)
        // One-time migration: builds before this one shipped TUN off, and the v2 reset
        // forced it off for everyone. Flip existing installs to on once so the default
        // actually reaches devices that already have a stored value.
        if (!uiPrefs.getBoolean("tun_reset_v3", false)) {
            uiPrefs.edit().putBoolean("tun_reset_v3", true).apply()
            uiStore.enableVpn = true
            tunMode = true
        }
        // Default run mode is Rule (2) on a fresh install.
        if (!uiPrefs.contains("run_mode")) {
            uiPrefs.edit().putInt("run_mode", 2).apply()
        }
        // Seed from the last known state instead of querying the background service
        // synchronously in onCreate: that content-provider call could fork/attach the
        // :background process (and block on its Application.onCreate) before the first frame.
        running = uiPrefs.getBoolean("was_running", false)
        registerBroadcasts()
        // Cold-start ordering matters: the package scan, log subscription and first
        // service refresh are all expensive. Staggering them keeps the first seconds
        // of scrolling smooth instead of three CPU-heavy jobs competing with the UI.
        scope.launch(Dispatchers.IO) {
            delay(1200)
            ensureAppsLoaded()
        }
        scope.launch(Dispatchers.IO) {
            delay(700)
            // Cheap status probe on a worker thread, then the first full refresh.
            val now = runCatching { statusClient.currentProfile() != null }.getOrDefault(false)
            withContext(Dispatchers.Main) { if (now != running) updateRunning(now) }
            refresh()
        }
        if (running) startLogObserver()
        pollJob = scope.launch(Dispatchers.IO) {
            var tick = 0
            var lastUpload = 0L
            var lastDownload = 0L
            var lastSampleAt = 0L
            while (isActive) {
                // While the tunnel is up the panel shows live rates, so sample the counters
                // once a second. When it is down only the state matters, so idle longer.
                delay(if (running) 1000L else 4000L)
                try {
                    // Prefer the broadcast-backed flag; fall back to status provider.
                    val now = Remote.broadcasts.clashRunning || statusClient.currentProfile() != null
                    if (now != running) {
                        lastSampleAt = 0L
                        withContext(Dispatchers.Main) {
                            updateRunning(now)
                            appendLog(if (now) "代理服务已启动" else "代理服务已停止")
                        }
                        if (now) startLogObserver()
                    }
                    tick++
                    if (now) {
                        val traffic = withClash { queryTrafficTotal() }
                        val sampledAt = SystemClock.uptimeMillis()
                        val upload = decodeTrafficHalf((traffic ushr 32) and 0xFFFFFFFFL)
                        val download = decodeTrafficHalf(traffic and 0xFFFFFFFFL)
                        val elapsed = if (lastSampleAt == 0L) 0L else sampledAt - lastSampleAt
                        // A counter that went backwards means the core restarted; report 0
                        // instead of a meaningless spike.
                        val uploadRate = if (elapsed > 0 && upload >= lastUpload) {
                            (upload - lastUpload) * 1000L / elapsed
                        } else 0L
                        val downloadRate = if (elapsed > 0 && download >= lastDownload) {
                            (download - lastDownload) * 1000L / elapsed
                        } else 0L
                        lastUpload = upload
                        lastDownload = download
                        lastSampleAt = sampledAt
                        withContext(Dispatchers.Main) {
                            trafficTotal = traffic
                            totalUpload = upload
                            totalDownload = download
                            uploadSpeed = uploadRate
                            downloadSpeed = downloadRate
                        }
                        // The full proxy-group snapshot is the expensive call, so it is
                        // refreshed roughly every 12 seconds rather than every sample.
                        if (tick % 12 == 0) loadProxies()
                    }
                } catch (_: Exception) {
                    // Service may be starting or stopping; next tick will retry.
                }
            }
        }
    }

    fun colorSchemeMode(): ColorSchemeMode = when (colorSource) {
        ColorSource.Wallpaper -> when (appearance) {
            Appearance.System -> ColorSchemeMode.MonetSystem
            Appearance.Light -> ColorSchemeMode.MonetLight
            Appearance.Dark -> ColorSchemeMode.MonetDark
        }
        // The iOS palette ignores the controller entirely; keeping plain light/dark modes
        // here only avoids asking for a wallpaper seed we will not use.
        ColorSource.Custom, ColorSource.Ios -> when (appearance) {
            Appearance.System -> ColorSchemeMode.System
            Appearance.Light -> ColorSchemeMode.Light
            Appearance.Dark -> ColorSchemeMode.Dark
        }
    }

    /** Refresh all values from the service and persisted preferences. */
    /**
     * Re-read the profile store and publish it to the UI.
     *
     * Suspending on purpose: pull-to-refresh needs a completion signal to hide its spinner,
     * and callers that just imported a profile want the list updated before anything else
     * (notably before the service restart, which tears down the remote the list comes from).
     */
    suspend fun refreshProfiles() {
        try {
            val all = withProfile { queryAll() }
            val active = withProfile { queryActive() }
            withContext(Dispatchers.Main) {
                profiles = all
                profileNames = all.map { it.name }
                configName = active?.name ?: "未选择配置"
            }
        } catch (e: Exception) {
            appendLog("读取配置失败：${e.message}", "ERROR")
        }
    }

    /**
     * Look a profile up by name, falling back to a fresh query.
     *
     * The cached snapshot can lag behind the store (an import or rename happening in another
     * coroutine), and the old code simply returned when the name was missing — which the user
     * experienced as "delete/toggle does nothing".
     */
    private suspend fun findProfileByName(name: String): Profile? =
        profiles.firstOrNull { it.name == name }
            ?: runCatching { withProfile { queryAll() } }.getOrNull()?.firstOrNull { it.name == name }

    fun refresh() {
        scope.launch(Dispatchers.IO) {
            refreshProfiles()

            // With the service stopped there is nothing to ask the core; every value the
            // UI needs (ports, LAN, IPv6, mode, access control) is cached locally. This
            // avoids loading libclash in the background process during a cold start.
            if (!running) {
                withContext(Dispatchers.Main) { applyLocalSettings() }
                return@launch
            }

            try {
                val mode = withClash {
                    val session = queryOverride(Clash.OverrideSlot.Session)
                    session.mode ?: queryTunnelState().mode
                }
                val idx = when (mode) {
                    TunnelState.Mode.Direct -> 0
                    TunnelState.Mode.Global -> 1
                    TunnelState.Mode.Rule -> 2
                    TunnelState.Mode.Script -> 3
                }
                val persist = withClash { queryOverride(Clash.OverrideSlot.Persist) }
                val traffic = withClash { queryTrafficTotal() }
                withContext(Dispatchers.Main) {
                    modeIndex = idx
                    trafficTotal = traffic
                    mixedPort = (persist.mixedPort ?: 7890).toString()
                    socksPort = (persist.socksPort ?: 7891).toString()
                    dnsPort = persist.dns.listen?.substringAfterLast(':') ?: "1053"
                    allowLan = persist.allowLan ?: false
                    ipv6 = persist.ipv6 ?: false
                    // Real persisted preference (was previously read from the service
                    // running-lock file, which made the switch mirror "is running now").
                    autoStart = uiPrefs.getBoolean("auto_start", false)
                    tunMode = uiStore.enableVpn
                    httpProxy = serviceStore.systemProxy
                    dnsHijack = serviceStore.dnsHijacking
                    accessMode = when (serviceStore.accessControlMode) {
                        AccessControlMode.AcceptAll -> 0
                        AccessControlMode.AcceptSelected -> 1
                        AccessControlMode.DenySelected -> 2
                    }
                    val selected = serviceStore.accessControlPackages
                    accessApps = accessApps.map { it.copy(enabled = it.packageName in selected) }
                    cacheSettings()
                }
            } catch (e: Exception) {
                appendLog("读取代理设置失败：${e.message}", "ERROR")
            }

            // Only pull the (relatively expensive) proxy snapshot when a service is actually
            // running. On a cold start with the service stopped this used to run during the
            // first scroll and caused visible jank.
            if (running) loadProxies()
        }
    }

    /** Single place that keeps the persisted "was running" flag in sync with the state. */
    private fun updateRunning(value: Boolean) {
        running = value
        uiPrefs.edit().putBoolean("was_running", value).apply()
        if (!value) {
            // Nothing is flowing once the tunnel drops; leaving the last rates on screen
            // would read as a live connection.
            uploadSpeed = 0L
            downloadSpeed = 0L
        }
    }

    /**
     * Settings that live in local stores/preferences only. Reading them never touches the
     * Clash core, so the UI renders correctly while the service is stopped.
     */
    private fun applyLocalSettings() {
        autoStart = uiPrefs.getBoolean("auto_start", false)
        tunMode = uiStore.enableVpn
        httpProxy = serviceStore.systemProxy
        dnsHijack = serviceStore.dnsHijacking
        uiPrefs.getInt("run_mode", -1).takeIf { it in modes.indices }?.let { modeIndex = it }
        mixedPort = uiPrefs.getString("mixed_port", mixedPort) ?: mixedPort
        socksPort = uiPrefs.getString("socks_port", socksPort) ?: socksPort
        dnsPort = uiPrefs.getString("dns_port", dnsPort) ?: dnsPort
        allowLan = uiPrefs.getBoolean("allow_lan", allowLan)
        ipv6 = uiPrefs.getBoolean("ipv6", ipv6)
        accessMode = when (serviceStore.accessControlMode) {
            AccessControlMode.AcceptAll -> 0
            AccessControlMode.AcceptSelected -> 1
            AccessControlMode.DenySelected -> 2
        }
        val selected = serviceStore.accessControlPackages
        accessApps = accessApps.map { it.copy(enabled = it.packageName in selected) }
    }

    /** Cache core values so the next cold start can render settings without the core. */
    private fun cacheSettings() {
        uiPrefs.edit()
            .putInt("run_mode", modeIndex)
            .putString("mixed_port", mixedPort)
            .putString("socks_port", socksPort)
            .putString("dns_port", dnsPort)
            .putBoolean("allow_lan", allowLan)
            .putBoolean("ipv6", ipv6)
            .apply()
    }

    fun toggleRunning() {        if (running) {
            app.stopClashService()
            appendLog("正在停止代理服务…")
            return
        }
        scope.launch(Dispatchers.IO) {
            // Ask the service directly instead of trusting the cached list: right after an
            // import the cache may still be empty and would wrongly block the start.
            val active = try { withProfile { queryActive() } } catch (_: Exception) { null }
            if (active == null || !active.imported) {
                withContext(Dispatchers.Main) {
                    appendLog("请先导入并启用一个订阅配置", "WARN")
                }
                return@launch
            }

            // Android cannot apply a device-wide HTTP proxy from a normal app, so a non-TUN
            // start leaves traffic unproxied. Auto-enable TUN here so "start" always works;
            // the setting stays off by default until the user actually starts the service.
            if (!uiStore.enableVpn) {
                uiStore.enableVpn = true
                withContext(Dispatchers.Main) {
                    tunMode = true
                    appendLog("已自动开启 TUN 模式（Android 全局代理必需）", "WARN")
                }
            }

            val vpnIntent = app.startClashService()
            withContext(Dispatchers.Main) {
                if (vpnIntent != null) {
                    onVpnRequest(vpnIntent)
                    appendLog("需要授权 VPN 连接后才能启动", "WARN")
                } else {
                    appendLog("正在启动代理服务…")
                }
            }
        }
    }

    fun startAfterVpnPermission() {
        val intent = app.startClashService()
        if (intent != null) {
            onVpnRequest(intent)
        } else {
            appendLog("VPN 授权完成，正在启动代理服务…")
        }
    }

    fun selectProfile(name: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val profile = findProfileByName(name)
                if (profile == null) {
                    appendLog("切换配置失败：未找到 $name", "ERROR")
                    return@launch
                }
                // A pending profile has not been fetched yet; commit it before activation.
                val active = if (profile.imported) profile else {
                    withProfile { commit(profile.uuid, null); queryByUUID(profile.uuid) } ?: profile
                }
                withProfile { setActive(active) }
                withContext(Dispatchers.Main) {
                    configName = active.name
                    appendLog("已切换配置：${active.name}")
                }
                scheduleRestart()
            } catch (e: Exception) {
                appendLog("切换配置失败：${e.message}", "ERROR")
            }
        }
    }

    fun createProfileFromUrl(
        name: String,
        url: String,
        ageKey: String = "",
        skipProbe: Boolean = false,
    ) {
        val age = ageKey.trim().ifBlank { null }
        scope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) { importError = null }
            // Probe before touching the profile store: when the subscription host is
            // unreachable, commit() used to fail silently and leave a pending profile
            // behind, so the user saw "nothing happened" instead of a reason.
            if (!skipProbe && !probeSubscription(url)) {
                pendingImportName = name
                pendingImportUrl = url
                pendingImportAge = ageKey
                appendLog("订阅链接无法访问：$url", "ERROR")
                withContext(Dispatchers.Main) { importError = "订阅链接无法访问请检查更新" }
                return@launch
            }
            pendingImportName = null
            pendingImportUrl = null
            pendingImportAge = ""
            // Tracks a profile this call created, so a failed fetch can be rolled back instead
            // of leaving a pending entry that never shows up in the list.
            var createdId: UUID? = null
            try {
                appendLog("正在下载订阅：$name")
                // Reuse an existing profile with the same URL to avoid duplicate names,
                // which previously produced duplicate LazyColumn keys and crashed the UI.
                val existing = withProfile { queryAll() }.firstOrNull { it.source == url }
                val id = if (existing != null) {
                    appendLog("订阅已存在，正在更新：$name")
                    withProfile {
                        patch(existing.uuid, name, url, 0L, age)
                        commit(existing.uuid, null)
                    }
                    existing.uuid
                } else {
                    val newId = withProfile { create(Profile.Type.Url, name) }
                    createdId = newId
                    withProfile {
                        patch(newId, name, url, 0L, age)
                        // commit() actually fetches & validates the subscription and marks it imported.
                        // Without it the profile stays pending and the service has no config to load.
                        commit(newId, null)
                    }
                    newId
                }
                val imported = withProfile { queryByUUID(id) }
                if (imported?.imported == true) {
                    // Activate so the service can load the config on next start.
                    withProfile { setActive(imported) }
                    appendLog("订阅已导入并启用：$name")
                    // Publish the new entry before the restart below: the restart tears down the
                    // remote this list is read through, so a refresh racing it left the list stale
                    // until the whole app was restarted.
                    withContext(Dispatchers.Main) {
                        if (profileNames.none { it == imported.name }) {
                            profileNames = profileNames + imported.name
                        }
                        profiles = profiles.filterNot { it.uuid == imported.uuid } + imported
                        configName = imported.name
                    }
                    refreshProfiles()
                    // If the service is already running it still holds the previous config;
                    // restart it so the freshly imported profile actually takes effect.
                    scheduleRestart()
                } else {
                    appendLog("订阅下载失败，请检查链接是否可访问", "ERROR")
                    createdId?.let { pending -> runCatching { withProfile { delete(pending) } } }
                    pendingImportName = name
                    pendingImportUrl = url
                    pendingImportAge = ageKey
                    withContext(Dispatchers.Main) {
                        importError = "订阅内容无效，请检查链接是否已过期"
                    }
                }
            } catch (e: Exception) {
                appendLog("导入订阅失败：${e.message}", "ERROR")
                // Roll back the half-created entry: a pending profile is invisible to the list
                // but still occupies its name, which made retries fail and deletions look dead.
                createdId?.let { pending -> runCatching { withProfile { delete(pending) } } }
                pendingImportName = name
                pendingImportUrl = url
                pendingImportAge = ageKey
                withContext(Dispatchers.Main) { importError = importFailureMessage(e) }
            }
        }
    }

    /**
     * Turn a core-side fetch/parse failure into something the user can act on.
     *
     * The core reports a YAML decode error verbatim, which is how an HTML error page from an
     * expired subscription surfaces — accurate but unreadable, and previously log-only.
     */
    private fun importFailureMessage(e: Exception): String {
        val raw = e.message.orEmpty()
        val status = Regex("""\b(4\d{2}|5\d{2})\b""").find(raw)?.value
        return when {
            raw.contains("cannot unmarshal", true) || raw.contains("yaml", true) ->
                "订阅返回的不是配置内容。\n链接可能已过期，或填的不是订阅地址。"
            status != null -> "订阅服务器返回 $status。\n链接可能已失效，请更新后重试。"
            raw.isBlank() -> "订阅导入失败，请检查链接后重试。"
            else -> "订阅导入失败：${raw.take(80)}"
        }
    }

    /**
     * Cheap reachability probe for a subscription URL.
     *
     * Asks for a single byte so a working host answers fast without streaming the whole
     * subscription, and tolerates 416 (server ignores Range) as "reachable". Only http(s)
     * is probed; anything else is handed to the core untouched.
     */
    private fun probeSubscription(source: String): Boolean {
        val parsed = runCatching { URL(source) }.getOrNull() ?: return true
        val scheme = parsed.protocol.orEmpty().lowercase()
        if (scheme != "http" && scheme != "https") return true
        // network_security_config only trusts TLS, so a plain-http subscription cannot be
        // reached from this process even though the core downloads it fine through its own
        // Go stack. Probing it would be a guaranteed false negative.
        if (scheme == "http" &&
            !NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted(parsed.host)
        ) {
            return true
        }
        return try {
            val connection = (parsed.openConnection() as HttpURLConnection).apply {
                connectTimeout = PROBE_TIMEOUT_MS
                readTimeout = PROBE_TIMEOUT_MS
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("Range", "bytes=0-0")
                setRequestProperty("User-Agent", "AegisX")
            }
            try {
                // Any status code proves the host answered. Providers routinely answer 403,
                // 404 or 429 to a bare request while still serving the subscription, so only
                // transport-level failures (DNS, connect, TLS, timeout) count as unreachable.
                connection.responseCode
                true
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            appendLog("订阅连通性测试失败：${e.message}", "WARN")
            false
        }
    }

    /**
     * Retry the import that just failed the reachability probe. The probe only sees what
     * this process can reach; the core may still fetch a URL the probe could not.
     */
    fun importPendingProfileAnyway() {
        val name = pendingImportName ?: return
        val url = pendingImportUrl ?: return
        val age = pendingImportAge
        importError = null
        createProfileFromUrl(name, url, age, skipProbe = true)
    }

    /** Current editable fields of a subscription, or null when it disappeared meanwhile. */
    fun profileDetail(name: String): ProfileDetail? =
        profiles.firstOrNull { it.name == name }?.let { profile ->
            ProfileDetail(
                name = profile.name,
                source = profile.source,
                ageKey = profile.ageSecretKey.orEmpty(),
                isUrl = profile.type == Profile.Type.Url,
            )
        }

    /**
     * Rewrite name, source and age key of an existing subscription.
     *
     * `patch` clones the imported files into a pending profile, so `commit` has to run
     * afterwards to fetch and validate the new source. When the edited profile is the
     * active one the service is restarted so the change actually reaches the core.
     */
    fun updateProfile(oldName: String, newName: String, source: String, ageKey: String) {
        val age = ageKey.trim().ifBlank { null }
        scope.launch(Dispatchers.IO) {
            try {
                val profile = findProfileByName(oldName)
                if (profile == null) {
                    appendLog("保存配置失败：未找到 $oldName", "ERROR")
                    return@launch
                }
                appendLog("正在保存配置：$newName")
                withProfile {
                    patch(profile.uuid, newName, source, profile.interval, age)
                    commit(profile.uuid, null)
                }
                val updated = withProfile { queryByUUID(profile.uuid) }
                if (updated?.imported == true) {
                    if (updated.active || updated.name == configName) {
                        withProfile { setActive(updated) }
                        scheduleRestart()
                    }
                    appendLog("配置已保存：$newName")
                } else {
                    appendLog("保存失败，订阅地址可能无法访问", "ERROR")
                }
                refresh()
            } catch (e: Exception) {
                appendLog("保存配置失败：${e.message}", "ERROR")
            }
        }
    }

    fun deleteProfile(name: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val profile = findProfileByName(name)
                if (profile == null) {
                    appendLog("删除配置失败：未找到 $name", "ERROR")
                    return@launch
                }
                withProfile { delete(profile.uuid) }
                refresh()
                appendLog("已删除配置：$name")
            } catch (e: Exception) {
                appendLog("删除配置失败：${e.message}", "ERROR")
            }
        }
    }

    fun setMode(index: Int) {
        if (index !in modes.indices) return
        modeIndex = index
        // Session overrides are memory-only and vanish when the runtime reloads, so remember
        // the choice and re-apply it every time the service starts.
        uiPrefs.edit().putInt("run_mode", index).apply()
        scope.launch(Dispatchers.IO) {
            try {
                withClash {
                    val o = queryOverride(Clash.OverrideSlot.Session)
                    o.mode = modeAt(index)
                    patchOverride(Clash.OverrideSlot.Session, o)
                }
                appendLog("运行模式切换为 ${modes[index]}")
            } catch (e: Exception) {
                appendLog("切换模式失败：${e.message}", "ERROR")
            }
        }
    }

    /** Re-apply the mode the user picked; survives service restarts and config reloads. */
    private fun applyPersistedMode() {
        val saved = uiPrefs.getInt("run_mode", -1)
        if (saved !in modes.indices) return
        scope.launch(Dispatchers.IO) {
            try {
                withClash {
                    val o = queryOverride(Clash.OverrideSlot.Session)
                    if (o.mode != modeAt(saved)) {
                        o.mode = modeAt(saved)
                        patchOverride(Clash.OverrideSlot.Session, o)
                    }
                }
            } catch (_: Exception) {
                // Service may still be initialising; the next reload calls this again.
            }
        }
    }

    private fun modeAt(index: Int): TunnelState.Mode = when (index) {
        0 -> TunnelState.Mode.Direct
        1 -> TunnelState.Mode.Global
        2 -> TunnelState.Mode.Rule
        else -> TunnelState.Mode.Script
    }

    /** Load proxy groups and their nodes from the running Clash core. */
    fun loadProxies() {
        scope.launch(Dispatchers.IO) { loadProxiesNow() }
    }

    /** Suspending so pull-to-refresh can hide its indicator once the list is fresh. */
    suspend fun loadProxiesNow() {
        try {
            // Only selectable groups (direct/reject excluded) — these are the
            // tabs like "🔍GOOGLE" shown at the top of the proxy page.
            val names = withClash { queryProxyGroupNames(true) }
            val groups = names.map { name ->
                val g = withClash { queryProxyGroup(name, ProxySort.Default) }
                ProxyGroupInfo(
                    name = name,
                    type = g.type,
                    now = g.now,
                    nodes = g.proxies.map { p ->
                        NodeInfo(p.name, p.type, p.delay, p.isGroup)
                    }
                )
            }
            withContext(Dispatchers.Main) { proxyGroups = groups }
        } catch (_: Exception) {
            // Service not ready; the poll loop will retry.
        }
    }

    /** Select a node inside a proxy group: optimistic UI update, then verify with the core. */
    fun selectProxy(group: String, node: String) {
        val snapshotBefore = proxyGroups
        // Paint the selection immediately so the tap never feels ignored.
        proxyGroups = proxyGroups.map { if (it.name == group) it.copy(now = node) else it }
        scope.launch(Dispatchers.IO) {
            try {
                val ok = withClash { patchSelector(group, node) }
                if (ok) {
                    appendLog("已切换节点：$group → $node")
                    delay(250)
                    loadProxies()
                } else {
                    withContext(Dispatchers.Main) {
                        proxyGroups = snapshotBefore
                        appendLog("该代理组不支持手动选择：$group", "ERROR")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    proxyGroups = snapshotBefore
                    appendLog("节点切换失败：${e.message}", "ERROR")
                }
            }
        }
    }

    /** Trigger a manual delay (URL) test for a proxy group. */
    fun testDelay(group: String) {
        if (group in testingGroups) return
        testingGroups = testingGroups + group
        scope.launch(Dispatchers.IO) {
            try {
                appendLog("正在测试延迟：$group")
                // Suspends until the core has probed every node of the group, so the
                // "testing" flag really covers the whole run.
                withClash { healthCheck(group) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { appendLog("延迟测试失败：${e.message}", "ERROR") }
            } finally {
                withContext(Dispatchers.Main) {
                    testingGroups = testingGroups - group
                    testedGroups = testedGroups + group
                }
                // Re-read the group so the freshly measured delays reach the list.
                loadProxies()
            }
        }
    }

    fun setToggle(key: String, value: Boolean) {
        when (key) {
            "autoStart" -> {
                autoStart = value
                // Persist independently of the service running-lock so the switch survives
                // stopping the service and app restarts.
                uiPrefs.edit().putBoolean("auto_start", value).apply()
            }
            "tunMode" -> {
                tunMode = value
                uiStore.enableVpn = value
                if (statusClient.currentProfile() != null) {
                    scheduleRestart()
                }
            }
            "allowLan" -> {
                allowLan = value
                uiPrefs.edit().putBoolean("allow_lan", value).apply()
                scope.launch(Dispatchers.IO) {
                    withClash {
                        val o = queryOverride(Clash.OverrideSlot.Persist)
                        o.allowLan = value
                        patchOverride(Clash.OverrideSlot.Persist, o)
                    }
                    scheduleRestart()
                }
            }
            "httpProxy" -> {
                httpProxy = value
                serviceStore.systemProxy = value
                if (statusClient.currentProfile() != null) {
                    scheduleRestart()
                }
            }
            "dnsHijack" -> {
                dnsHijack = value
                serviceStore.dnsHijacking = value
                if (statusClient.currentProfile() != null) {
                    scheduleRestart()
                }
            }
            "ipv6" -> {
                ipv6 = value
                uiPrefs.edit().putBoolean("ipv6", value).apply()
                serviceStore.allowIpv6 = value
                scope.launch(Dispatchers.IO) {
                    withClash {
                        val o = queryOverride(Clash.OverrideSlot.Persist)
                        o.ipv6 = value
                        patchOverride(Clash.OverrideSlot.Persist, o)
                    }
                    scheduleRestart()
                }
            }
        }
        appendLog("${toggleLabels[key] ?: key}：${if (value) "开启" else "关闭"}")
    }

    fun setPort(key: String, value: String) {
        val port = value.toIntOrNull() ?: return
        if (port !in 1..65535) return
        uiPrefs.edit().putString("${key}_port", port.toString()).apply()
        scope.launch(Dispatchers.IO) {
            try {
                withClash {
                    val o = queryOverride(Clash.OverrideSlot.Persist)
                    if (key == "mixed") o.mixedPort = port else o.socksPort = port
                    patchOverride(Clash.OverrideSlot.Persist, o)
                }
                withContext(Dispatchers.Main) {
                    if (key == "mixed") mixedPort = port.toString() else socksPort = port.toString()
                    appendLog("端口已保存，重启服务后生效")
                }
                scheduleRestart()
            } catch (e: Exception) {
                appendLog("保存端口失败：${e.message}", "ERROR")
            }
        }
    }

    fun changeAccessMode(index: Int) {
        if (index !in accessModes.indices) return
        accessMode = index
        serviceStore.accessControlMode = when (index) {
            0 -> AccessControlMode.AcceptAll
            1 -> AccessControlMode.AcceptSelected
            else -> AccessControlMode.DenySelected
        }
        appendLog("访问控制模式：${accessModes[index]}")
        if (statusClient.currentProfile() != null) {
            scheduleRestart()
        }
    }

    fun toggleApp(packageName: String) {
        accessApps = accessApps.map {
            if (it.packageName == packageName) it.copy(enabled = !it.enabled) else it
        }
        serviceStore.accessControlPackages = accessApps.filter { it.enabled }.map { it.packageName }.toSet()
        if (statusClient.currentProfile() != null) {
            scheduleRestart()
        }
    }

    fun selectAllApps(select: Boolean) {
        accessApps = accessApps.map { it.copy(enabled = select) }
        serviceStore.accessControlPackages = accessApps.filter { it.enabled }.map { it.packageName }.toSet()
        if (statusClient.currentProfile() != null) {
            scheduleRestart()
        }
    }

    /**
     * Load installed packages so the access-control list reflects the device.
     * Called lazily (cold start + first time the access-control page opens) and can be
     * retried from the UI — the previous version ran exactly once during init, so any
     * slow/failed scan left the page permanently empty.
     */
    fun ensureAppsLoaded(force: Boolean = false) {
        if (accessLoading) return
        if (!force && accessApps.isNotEmpty()) return

        runOnMain {
            accessLoading = true
            accessError = null
        }
        scope.launch(Dispatchers.IO) {
            val pm = app.packageManager
            val selected = runCatching { serviceStore.accessControlPackages }.getOrDefault(emptySet())

            // Launcher list is the cheapest way to keep only user-facing apps, but on
            // Android 11+ it is also the query most likely to be filtered by package
            // visibility. Fall back to "all non-system apps" when it comes back empty.
            val launcherPackages = runCatching {
                pm.queryIntentActivities(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                    0,
                ).mapNotNull { it.activityInfo?.packageName }.toSet()
            }.getOrDefault(emptySet())

            val installed = runCatching { pm.getInstalledApplications(0) }.getOrDefault(emptyList())
            val visibleCount = installed.size

            val apps = installed
                .asSequence()
                .filter { it.packageName != app.packageName }
                .filter { info ->
                    info.packageName in selected ||
                        info.packageName in launcherPackages ||
                        // No launcher activity at all (e.g. visibility filtered): keep
                        // plain user apps so the list is never empty on such devices.
                        (info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) == 0
                }
                .map { info ->
                    AppInfo(
                        label = runCatching { info.loadLabel(pm).toString() }
                            .getOrDefault(info.packageName),
                        packageName = info.packageName,
                        enabled = info.packageName in selected,
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
                .toList()

            val error = when {
                apps.isNotEmpty() -> null
                visibleCount <= 1 -> "系统未授予应用列表可见性，仅显示本应用"
                else -> "未找到可显示的应用"
            }

            withContext(Dispatchers.Main) {
                accessApps = apps
                accessError = error
                accessLoading = false
                appendLog("应用列表已加载：${apps.size} 个（可见 $visibleCount，启动器 ${launcherPackages.size}）")
                if (error != null) appendLog(error, "WARN")
            }
        }
    }

    /** Backwards-compatible entry point used by older call sites. */
    fun syncInstalledApps(context: Context) = ensureAppsLoaded(force = true)

    fun saveAppearance() {
        uiPrefs.edit()
            .putInt("appearance", appearance.ordinal)
            .putInt("color_source", colorSource.ordinal)
            .putInt("custom_color", customColor.toArgb())
            .putBoolean("liquid_glass", liquidGlass)
            .apply()
    }

    /** Persisted separately so toggling the bar or back gesture skips the theme write. */
    fun saveLayoutPrefs() {
        uiPrefs.edit()
            .putBoolean("tab_bar_labels", tabBarLabels)
            .putBoolean("predictive_back", predictiveBack)
            .putBoolean("collapse_bar_on_scroll", collapseBarOnScroll)
            .putBoolean("sort_nodes_by_delay", sortNodesByDelay)
            .apply()
    }

    fun clearLogs() {
        runOnMain { logs = emptyList() }
    }

    /** Append a UI log entry. Always mutates state on the main thread. */
    fun appendLog(message: String, level: String = "INFO") {
        runOnMain {
            val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val entry = LogEntry(++logSeq, time, level, message)
            logs = (listOf(entry) + logs).take(200)
        }
    }

    private inline fun runOnMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block()
        else mainHandler.post { block() }
    }

    private fun registerBroadcasts() {
        val observer = object : Broadcasts.Observer {
            override fun onServiceRecreated() {
                logObserverAttached = false
                appendLog("服务进程已重建")
                refresh()
            }
            override fun onStarted() {
                updateRunning(true)
                appendLog("代理服务已启动")
                startLogObserver()
                applyPersistedMode()
                refresh()
                loadProxies()
            }
            override fun onStopped(cause: String?) {
                updateRunning(false)
                logObserverAttached = false
                appendLog("代理服务已停止${if (cause.isNullOrBlank()) "" else "：$cause"}", "WARN")
            }
            override fun onProfileChanged() { refresh() }
            override fun onProfileUpdateCompleted(uuid: UUID?) { refresh() }
            override fun onProfileUpdateFailed(uuid: UUID?, reason: String?) {
                appendLog("配置更新失败${if (reason.isNullOrBlank()) "" else "：$reason"}", "ERROR")
            }
            override fun onProfileLoaded() {
                // Clash.load resets session overrides, so restore the user's mode right after.
                applyPersistedMode()
                startLogObserver()
                refresh()
                loadProxies()
                appendLog("配置已加载：${statusClient.currentProfile() ?: "未知"}")
            }
        }
        broadcastObserver = observer
        Remote.broadcasts.addObserver(observer)
    }

    private fun startLogObserver() {
        // Attaching the log stream makes the background process touch the native core.
        // Only do it once and only while a service is actually running; otherwise a cold
        // start would fault in libclash for nothing.
        if (logObserverAttached || !running) return
        logObserverAttached = true

        val observer = object : ILogObserver {
            override fun newItem(log: LogMessage) {
                runOnMain {
                    val level = when (log.level) {
                        LogMessage.Level.Debug -> "DEBUG"
                        LogMessage.Level.Info -> "INFO"
                        LogMessage.Level.Warning -> "WARN"
                        LogMessage.Level.Error -> "ERROR"
                        else -> log.level.name.uppercase(Locale.getDefault())
                    }
                    val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(log.time)
                    val entry = LogEntry(++logSeq, time, level, log.message)
                    // Keep newest first, consistent with appendLog.
                    logs = (listOf(entry) + logs).take(200)
                }
            }
        }
        scope.launch(Dispatchers.IO) {
            // Let the first frame settle before attaching the log stream.
            delay(800)
            try {
                withClash { setLogObserver(observer) }
            } catch (e: Exception) {
                logObserverAttached = false
                withContext(Dispatchers.Main) { appendLog("日志订阅失败：${e.message}", "WARN") }
            }
        }
    }

    /**
     * Debounced service restart. Toggling access-control apps or settings in quick
     * succession previously spawned one full stop/start cycle per tap, each firing
     * broadcasts that refreshed the whole UI — a major source of jank and crashes.
     */
    private fun scheduleRestart() {
        restartJob?.cancel()
        restartJob = scope.launch(Dispatchers.IO) {
            delay(600)
            if (statusClient.currentProfile() == null && !Remote.broadcasts.clashRunning) return@launch
            restartService()
        }
    }

    private suspend fun restartService() {
        app.stopClashService()
        var attempts = 0
        while (statusClient.currentProfile() != null && attempts < 50) {
            delay(100)
            attempts++
        }
        val vpnIntent = app.startClashService()
        if (vpnIntent != null) withContext(Dispatchers.Main) { onVpnRequest(vpnIntent) }
    }

    fun dispose() {
        pollJob?.cancel()
        broadcastObserver?.let { Remote.broadcasts.removeObserver(it) }
        scope.launch(Dispatchers.IO) {
            try { withClash { setLogObserver(null) } } catch (_: Exception) {}
        }.invokeOnCompletion { scope.cancel() }
    }

    companion object {
        /** Connect/read timeout for the pre-import subscription reachability probe. */
        private const val PROBE_TIMEOUT_MS = 8000

        val modes = listOf("直连", "全局", "规则", "脚本")
        val accessModes = listOf("关闭", "白名单", "黑名单")
        val toggleLabels = mapOf(
            "autoStart" to "开机自启",
            "tunMode" to "TUN 模式",
            "allowLan" to "允许局域网",
            "httpProxy" to "系统代理",
            "dnsHijack" to "DNS 劫持",
            "ipv6" to "IPv6",
        )
    }
}
