package com.example.cmfamochi

import androidx.compose.foundation.isSystemInDarkTheme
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
                        options = persistentListOf("跟随壁纸取色", "自定义", "iOS 配色"),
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
                            // Show the accent the interface actually uses, not the raw seed:
                            // the palette shifts tone, so the seed alone would mislead.
                            AccentColorSwatch(
                                color = if (customColor) MochiTheme.colorScheme.primary else state.customColor,
                                enabled = customColor,
                                onClick = { colorDialog = true },
                            )
                        },
                    )
                    // Solid Mochi surfaces are the default; the switch swaps the whole
                    // material table for the liquid glass one.
                    MochiListRow(
                        title = "液态玻璃",
                        leading = { AegisIcon(AegisIcons.Droplet) },
                        subtitle = if (state.liquidGlass) {
                            "栏、面板与弹窗实时模糊折射，耗电更高"
                        } else {
                            "当前为 Mochi 纯色材质"
                        },
                        trailing = {
                            MochiSwitch(
                                checked = state.liquidGlass,
                                onCheckedChange = { state.liquidGlass = it },
                            )
                        },
                    )
                }
            }

            item {
                MochiListSection(
                    header = "界面",
                    footer = "仅图标底栏更矮，选中项会在图标右侧展开文字。",
                ) {
                    MochiListPickerRow(
                        title = "底栏样式",
                        options = persistentListOf("图标与文字", "仅图标"),
                        selectedIndex = if (state.tabBarLabels) 0 else 1,
                        onSelect = {
                            state.tabBarLabels = it == 0
                            state.saveLayoutPrefs()
                        },
                    )
                    MochiListRow(
                        title = "预测性返回",
                        subtitle = "返回时页面跟手缩小并露出上一页",
                        trailing = {
                            MochiSwitch(
                                checked = state.predictiveBack,
                                onCheckedChange = {
                                    state.predictiveBack = it
                                    state.saveLayoutPrefs()
                                },
                            )
                        },
                    )
                    MochiListRow(
                        title = "上滑收起底栏",
                        subtitle = if (state.collapseBarOnScroll) {
                            "上滑页面时底栏收缩为圆形胶囊，下滑还原"
                        } else {
                            "底栏保持展开，不随页面滚动变化"
                        },
                        trailing = {
                            MochiSwitch(
                                checked = state.collapseBarOnScroll,
                                onCheckedChange = {
                                    state.collapseBarOnScroll = it
                                    state.saveLayoutPrefs()
                                },
                            )
                        },
                    )
                    MochiListRow(
                        title = "节点按延迟排序",
                        subtitle = if (state.sortNodesByDelay) {
                            "节点页按延迟从低到高排列，未测速的排在最后"
                        } else {
                            "节点页保持配置里的原始顺序"
                        },
                        trailing = {
                            MochiSwitch(
                                checked = state.sortNodesByDelay,
                                onCheckedChange = {
                                    state.sortNodesByDelay = it
                                    state.saveLayoutPrefs()
                                },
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
                        options = persistentListOf("直连", "全局", "规则", "脚本"),
                        selectedIndex = state.modeIndex,
                        onSelect = { state.setMode(it) },
                    )
                    MochiListRow(
                        title = "TUN 模式",
                        subtitle = "接管全部应用流量，默认开启",
                        trailing = {
                            MochiSwitch(
                                checked = state.tunMode,
                                onCheckedChange = { state.setToggle("tunMode", it) },
                            )
                        },
                    )
                    MochiListRow(
                        title = "自动启动",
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
                        trailing = {
                            MochiSwitch(
                                checked = state.allowLan,
                                onCheckedChange = { state.setToggle("allowLan", it) },
                            )
                        },
                    )
                    MochiListRow(
                        title = "HTTP 代理",
                        trailing = {
                            MochiSwitch(
                                checked = state.httpProxy,
                                onCheckedChange = { state.setToggle("httpProxy", it) },
                            )
                        },
                    )
                    MochiListRow(
                        title = "DNS 劫持",
                        trailing = {
                            MochiSwitch(
                                checked = state.dnsHijack,
                                onCheckedChange = { state.setToggle("dnsHijack", it) },
                            )
                        },
                    )
                    MochiListRow(
                        title = "IPv6",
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
                        trailing = { PortTrailing(state.mixedPort, chevron = true) },
                        onClick = { openPort("mixed", state.mixedPort) },
                    )
                    MochiListRow(
                        title = "SOCKS 端口",
                        trailing = { PortTrailing(state.socksPort, chevron = true) },
                        onClick = { openPort("socks", state.socksPort) },
                    )
                    MochiListRow(
                        title = "DNS 端口",
                        trailing = { PortTrailing(state.dnsPort, chevron = false) },
                    )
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
            mode = state.colorSchemeMode(),
            isDark = when (state.appearance) {
                Appearance.System -> isSystemInDarkTheme()
                Appearance.Light -> false
                Appearance.Dark -> true
            },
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
