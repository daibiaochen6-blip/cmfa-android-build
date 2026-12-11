package com.example.cmfamochi

import android.os.SystemClock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.Text
import ui.feice.mochi.list.MochiListPickerRow
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.picker.MochiColorWell
import ui.feice.mochi.theme.ThemeController

@Composable
fun SettingsPage(state: AppState, controller: ThemeController, nav: MochiNavigator) {
    var portDialog by remember { mutableStateOf<String?>(null) }
    var portValue by remember { mutableStateOf("") }

    // The colour picker emits a value on every drag frame. Regenerating the whole palette
    // (and re-theming every composable) that often is what made the sheet stutter and its
    // close animation disappear, so coalesce updates to ~11 per second with a trailing flush.
    val colorScope = rememberCoroutineScope()
    var lastColorApply by remember { mutableLongStateOf(0L) }
    var queuedColor by remember { mutableStateOf<Color?>(null) }
    var colorJob by remember { mutableStateOf<Job?>(null) }

    fun applyCustomColor(color: Color) {
        val now = SystemClock.uptimeMillis()
        if (now - lastColorApply >= 90) {
            lastColorApply = now
            state.customColor = color
            return
        }
        queuedColor = color
        if (colorJob?.isActive != true) {
            colorJob = colorScope.launch {
                delay(90)
                queuedColor?.let { state.customColor = it }
                lastColorApply = SystemClock.uptimeMillis()
                queuedColor = null
            }
        }
    }

    LiteLazyScaffold(title = "设置", compact = true) {
        item {
            MochiListSection(header = "外观") {
                MochiListPickerRow(
                    title = "主题",
                    options = persistentListOf("跟随系统", "浅色", "深色"),
                    selectedIndex = state.appearance.ordinal,
                    onSelect = { state.appearance = Appearance.entries[it] },
                )
                MochiListPickerRow(
                    title = "颜色",
                    options = persistentListOf("跟随壁纸取色", "自定义"),
                    selectedIndex = state.colorSource.ordinal,
                    onSelect = { state.colorSource = ColorSource.entries[it] },
                )
                MochiListRow(
                    title = "自定义强调色",
                    subtitle = "点击色块打开取色器",
                    enabled = state.colorSource == ColorSource.Custom,
                    trailing = {
                        MochiColorWell(
                            color = state.customColor,
                            onColorChange = { applyCustomColor(it) },
                            title = "强调色",
                            supportsAlpha = false,
                        )
                    },
                )
            }
        }

        item {
            MochiListSection(header = "访问控制") {
                // Single entry: mode switch and app list live on the same page.
                MochiListRow(
                    title = "访问控制",
                    subtitle = "${state.accessModeLabel} · ${state.enabledAppCount} 个应用已启用",
                    chevron = true,
                    onClick = { nav.push(Routes.AccessControl) },
                )
            }
        }

        item {
            MochiListSection(header = "代理设置") {
                MochiListRow(
                    title = "自动启动",
                    subtitle = "设备开机后自动开启代理",
                    trailing = { MochiSwitch(checked = state.autoStart, onCheckedChange = { state.setToggle("autoStart", it) }) },
                )
                MochiListRow(
                    title = "TUN 模式",
                    subtitle = if (state.tunMode) "接管全局流量（推荐）" else "已关闭 · Android 需 TUN 才能全局代理",
                    trailing = { MochiSwitch(checked = state.tunMode, onCheckedChange = { state.setToggle("tunMode", it) }) },
                )
                MochiListRow(
                    title = "允许局域网连接",
                    trailing = { MochiSwitch(checked = state.allowLan, onCheckedChange = { state.setToggle("allowLan", it) }) },
                )
                MochiListRow(
                    title = "HTTP 代理",
                    trailing = { MochiSwitch(checked = state.httpProxy, onCheckedChange = { state.setToggle("httpProxy", it) }) },
                )
                MochiListRow(
                    title = "DNS 劫持",
                    trailing = { MochiSwitch(checked = state.dnsHijack, onCheckedChange = { state.setToggle("dnsHijack", it) }) },
                )
                MochiListRow(
                    title = "IPv6",
                    trailing = { MochiSwitch(checked = state.ipv6, onCheckedChange = { state.setToggle("ipv6", it) }) },
                )
                MochiListPickerRow(
                    title = "运行模式",
                    options = persistentListOf("直连", "全局", "规则", "脚本"),
                    selectedIndex = state.modeIndex,
                    onSelect = { state.setMode(it) },
                )
            }
        }

        item {
            MochiListSection(header = "端口") {
                MochiListRow(title = "混合端口", value = state.mixedPort, chevron = true, onClick = {
                    portDialog = "mixed"; portValue = state.mixedPort
                })
                MochiListRow(title = "SOCKS 端口", value = state.socksPort, chevron = true, onClick = {
                    portDialog = "socks"; portValue = state.socksPort
                })
                MochiListRow(title = "DNS 端口", value = state.dnsPort)
            }
        }

        item {
            MochiListSection(header = "信息与支持") {
                MochiListRow(
                    title = "日志",
                    subtitle = "查看最近的运行记录",
                    chevron = true,
                    onClick = { nav.push(Routes.Logs) },
                )
                MochiListRow(
                    title = "帮助",
                    subtitle = "常见问题与使用说明",
                    chevron = true,
                    onClick = { nav.push(Routes.Help) },
                )
                MochiListRow(
                    title = "关于",
                    subtitle = "版本与组件信息",
                    chevron = true,
                    onClick = { nav.push(Routes.About) },
                )
            }
        }
    }

    if (portDialog != null) {
        AlertDialog(
            onDismissRequest = { portDialog = null },
            title = { Text(text = if (portDialog == "mixed") "混合端口" else "SOCKS 端口") },
            text = {
                OutlinedTextField(
                    value = portValue,
                    onValueChange = { portValue = it },
                    label = { Text("端口号") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    portDialog?.let { state.setPort(it, portValue) }
                    portDialog = null
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { portDialog = null }) { Text("取消") }
            },
        )
    }
}
