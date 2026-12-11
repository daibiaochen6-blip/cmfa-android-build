package com.example.cmfamochi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiBarButton
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.MochiSheetContent
import ui.feice.mochi.basic.MochiSheetHeader
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.mochiSheetBackdrop
import ui.feice.mochi.basic.rememberMochiSheetState
import ui.feice.mochi.list.MochiListPickerRow
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.ThemeController

/**
 * Settings page: compact title plus grouped single-layer lists. No extra "设置" hero,
 * no card inside a card. Editing a port or the accent colour happens in a sheet, not in
 * a stacked page.
 */
@Composable
fun SettingsPage(state: AppState, controller: ThemeController, nav: MochiNavigator) {
    val portSheet = rememberMochiSheetState()
    var portKey by remember { mutableStateOf<String?>(null) }
    var portValue by remember { mutableStateOf("") }
    var colorDialog by remember { mutableStateOf(false) }
    val customColor = state.colorSource == ColorSource.Custom

    fun openPort(key: String, value: String) {
        portKey = key
        portValue = value
        portSheet.show()
    }

    Box(Modifier.mochiSheetBackdrop(portSheet)) {
        LiteLazyScaffold(title = "设置", compact = true) {
            item {
                MochiListSection(header = "外观") {
                    MochiListPickerRow(
                        title = "主题",
                        leading = { AegisIcon(AegisIcons.Contrast) },
                        options = persistentListOf("跟随系统", "浅色", "深色"),
                        selectedIndex = state.appearance.ordinal,
                        onSelect = { state.appearance = Appearance.entries[it] },
                    )
                    MochiListPickerRow(
                        title = "颜色",
                        leading = { AegisIcon(AegisIcons.Palette) },
                        options = persistentListOf("跟随壁纸取色", "自定义"),
                        selectedIndex = state.colorSource.ordinal,
                        onSelect = { state.colorSource = ColorSource.entries[it] },
                    )
                    MochiListRow(
                        title = "强调色",
                        leading = { AegisIcon(AegisIcons.Brush) },
                        subtitle = if (customColor) "点按色块调整" else "选择「自定义」后可调整",
                        enabled = customColor,
                        onClick = { if (customColor) colorDialog = true },
                        trailing = {
                            AccentColorSwatch(
                                color = state.customColor,
                                enabled = customColor,
                                onClick = { colorDialog = true },
                            )
                        },
                    )
                }
            }

            item {
                MochiListSection(
                    header = "连接",
                    footer = "Android 需要 TUN 才能接管其他应用的流量；关闭后仅本机代理端口可用。",
                ) {
                    MochiListPickerRow(
                        title = "运行模式",
                        leading = { AegisIcon(AegisIcons.Gauge) },
                        options = persistentListOf("直连", "全局", "规则", "脚本"),
                        selectedIndex = state.modeIndex,
                        onSelect = { state.setMode(it) },
                    )
                    MochiListRow(
                        title = "TUN 模式",
                        leading = { AegisIcon(AegisIcons.Bolt) },
                        trailing = {
                            MochiSwitch(
                                checked = state.tunMode,
                                onCheckedChange = { state.setToggle("tunMode", it) },
                            )
                        },
                    )
                    MochiListRow(
                        title = "自动启动",
                        leading = { AegisIcon(AegisIcons.Power) },
                        subtitle = "设备开机后自动开启代理",
                        trailing = {
                            MochiSwitch(
                                checked = state.autoStart,
                                onCheckedChange = { state.setToggle("autoStart", it) },
                            )
                        },
                    )
                    MochiListRow(
                        title = "允许局域网连接",
                        leading = { AegisIcon(AegisIcons.Wifi) },
                        trailing = {
                            MochiSwitch(
                                checked = state.allowLan,
                                onCheckedChange = { state.setToggle("allowLan", it) },
                            )
                        },
                    )
                    MochiListRow(
                        title = "HTTP 代理",
                        leading = { AegisIcon(AegisIcons.Server) },
                        trailing = {
                            MochiSwitch(
                                checked = state.httpProxy,
                                onCheckedChange = { state.setToggle("httpProxy", it) },
                            )
                        },
                    )
                    MochiListRow(
                        title = "DNS 劫持",
                        leading = { AegisIcon(AegisIcons.Link) },
                        trailing = {
                            MochiSwitch(
                                checked = state.dnsHijack,
                                onCheckedChange = { state.setToggle("dnsHijack", it) },
                            )
                        },
                    )
                    MochiListRow(
                        title = "IPv6",
                        leading = { AegisIcon(AegisIcons.Globe) },
                        trailing = {
                            MochiSwitch(
                                checked = state.ipv6,
                                onCheckedChange = { state.setToggle("ipv6", it) },
                            )
                        },
                    )
                }
            }

            item {
                MochiListSection(header = "访问控制") {
                    MochiListRow(
                        title = "访问控制",
                        leading = { AegisIcon(AegisIcons.Shield) },
                        subtitle = accessControlSummary(state),
                        chevron = true,
                        onClick = { nav.push(Routes.AccessControl) },
                    )
                }
            }

            item {
                MochiListSection(
                    header = "端口",
                    footer = "DNS 端口由配置决定，暂不支持修改。",
                ) {
                    // All three rows share one trailing layout so the numbers line up on
                    // the same edge, including the row that has no chevron.
                    MochiListRow(
                        title = "混合端口",
                        leading = { AegisIcon(AegisIcons.Branch) },
                        trailing = { PortTrailing(state.mixedPort, chevron = true) },
                        onClick = { openPort("mixed", state.mixedPort) },
                    )
                    MochiListRow(
                        title = "SOCKS 端口",
                        leading = { AegisIcon(AegisIcons.Transfer) },
                        trailing = { PortTrailing(state.socksPort, chevron = true) },
                        onClick = { openPort("socks", state.socksPort) },
                    )
                    MochiListRow(
                        title = "DNS 端口",
                        leading = { AegisIcon(AegisIcons.Server) },
                        trailing = { PortTrailing(state.dnsPort, chevron = false) },
                    )
                }
            }

            item {
                MochiListSection(header = "信息与支持") {
                    MochiListRow(
                        title = "日志",
                        leading = { AegisIcon(AegisIcons.File) },
                        subtitle = "查看最近的运行记录",
                        chevron = true,
                        onClick = { nav.push(Routes.Logs) },
                    )
                    MochiListRow(
                        title = "帮助",
                        leading = { AegisIcon(AegisIcons.Help) },
                        subtitle = "常见问题与使用说明",
                        chevron = true,
                        onClick = { nav.push(Routes.Help) },
                    )
                    MochiListRow(
                        title = "关于",
                        leading = { AegisIcon(AegisIcons.Info) },
                        subtitle = "版本与组件信息",
                        chevron = true,
                        onClick = { nav.push(Routes.About) },
                    )
                }
            }
        }
    }

    MochiSheet(state = portSheet, onDismiss = { portKey = null }) {
        MochiSheetHeader(
            title = if (portKey == "mixed") "混合端口" else "SOCKS 端口",
            navigationIcon = {
                MochiBarIconButton(onClick = { portSheet.hide() }) {
                    AegisIcon(AegisIcons.Close, contentDescription = "关闭")
                }
            },
            actions = {
                MochiBarButton(
                    text = "保存",
                    onClick = {
                        val port = portValue.toIntOrNull()
                        if (port != null && port in 1..65535) {
                            portKey?.let { state.setPort(it, portValue) }
                            portSheet.hide()
                        }
                    },
                    navId = "port.save",
                )
            },
        )
        MochiSheetContent {
            MochiTextField(
                value = portValue,
                onValueChange = { input -> portValue = input.filter { it.isDigit() }.take(5) },
                placeholder = "1 至 65535",
                supportingText = "修改端口后重新开启代理才会生效。",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }
    }

    if (colorDialog) {
        AccentColorDialog(
            initial = state.customColor,
            onDismiss = { colorDialog = false },
            onConfirm = { color ->
                state.customColor = color
                state.saveAppearance()
                colorDialog = false
            },
        )
    }
}

/** Mode and enabled count read as one sentence instead of two values glued by a dot. */
private fun accessControlSummary(state: AppState): String = when (state.accessMode) {
    0 -> "已关闭，所有应用直连"
    1 -> "白名单模式，已启用 ${state.enabledAppCount} 个应用"
    else -> "黑名单模式，已排除 ${state.enabledAppCount} 个应用"
}

/**
 * Shared trailing layout for the port rows: a fixed-width monospaced number followed by
 * either a chevron or an equal-width gap, so every number ends on the same vertical line.
 */
@Composable
private fun PortTrailing(value: String, chevron: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
    ) {
        NumericValue(value)
        if (chevron) {
            Spacer(Modifier.width(6.dp))
            AegisIcon(
                icon = AegisIcons.Chevron,
                size = 14.dp,
                tint = MochiTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Spacer(Modifier.width(20.dp))
        }
    }
}
