package com.example.cmfamochi

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiBarButton
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.MochiSheetContent
import ui.feice.mochi.basic.MochiSheetHeader
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.mochiSheetBackdrop
import ui.feice.mochi.basic.rememberMochiSheetState
import ui.feice.mochi.icons.MochiIonicon
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.mochiListSection
import ui.feice.mochi.list.rows
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiCompactTitleScaffold
import ui.feice.mochi.navigation.MochiNavigator

@Composable
fun ConfigsPage(state: AppState, nav: MochiNavigator) {
    val importSheet = rememberMochiSheetState()
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    fun submit() {
        if (name.isBlank() || url.isBlank()) return
        state.createProfileFromUrl(name.trim(), url.trim())
        name = ""
        url = ""
        importSheet.hide()
    }

    Box(Modifier.mochiSheetBackdrop(importSheet)) {
        LiteLazyScaffold(
            title = "配置",
            subtitle = "订阅与配置文件",
            navigationIcon = { MochiBackButton() },
            actions = {
                MochiBarButton(
                    text = "导入",
                    onClick = { importSheet.show() },
                    navId = "configs.import",
                )
            },
        ) {
            if (state.profileNames.isEmpty()) {
                item {
                    MochiEmptyState(
                        title = "还没有配置",
                        message = "导入机场订阅链接后，即可选择节点并开启代理。",
                        icon = { MochiIonicon("cloud-download", size = 40.dp) },
                        action = {
                            MochiButton(onClick = { importSheet.show() }) { Text("导入订阅") }
                        },
                    )
                }
            } else {
                // One card for the whole group; rows are recycled by the lazy section.
                mochiListSection("configs", header = "订阅") {
                    rows(state.profileNames, key = { it }) { profileName ->
                        MochiListRow(
                            title = profileName,
                            subtitle = if (profileName == state.configName) "当前使用" else "点按启用",
                            checked = profileName == state.configName,
                            onClick = {
                                state.selectProfile(profileName)
                                nav.pop()
                            },
                        )
                    }
                }
            }
        }
    }

    MochiSheet(state = importSheet, onDismiss = { }) {
        MochiSheetHeader(
            title = "导入订阅",
            navigationIcon = {
                MochiBarIconButton(onClick = { importSheet.hide() }) {
                    MochiIonicon("close", contentDescription = "关闭")
                }
            },
            actions = {
                MochiBarButton(text = "导入", onClick = { submit() }, navId = "configs.submit")
            },
        )
        MochiSheetContent {
            MochiTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = "名称，例如「主力机场」",
            )
            MochiTextField(
                value = url,
                onValueChange = { url = it },
                placeholder = "订阅地址 https://…",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
        }
    }
}

@Composable
fun LogsPage(state: AppState, nav: MochiNavigator) {
    LiteLazyScaffold(
        title = "日志",
        subtitle = "最近运行事件",
        navigationIcon = { MochiBackButton() },
        actions = {
            MochiBarButton(
                text = "清空",
                onClick = { state.clearLogs() },
                navId = "logs.clear",
            )
        },
    ) {
        if (state.logs.isEmpty()) {
            item {
                MochiEmptyState(
                    title = "暂无日志",
                    message = "开启代理后，这里会记录连接与配置事件。",
                )
            }
        } else {
            mochiListSection("logs", header = "事件") {
                rows(state.logs, key = { it.id }) { entry ->
                    MochiListRow(
                        title = entry.level,
                        subtitle = entry.message,
                        value = entry.time,
                    )
                }
            }
        }
    }
}

@Composable
fun HelpPage(nav: MochiNavigator) {
    MochiCompactTitleScaffold(
        title = "帮助",
        navigationIcon = { MochiBackButton() },
    ) {
        MochiListSection(header = "常见问题") {
            MochiListRow(
                title = "如何导入配置？",
                subtitle = "在配置页点右上角「导入」，填写订阅名称和地址。",
            )
            MochiListRow(
                title = "如何开启代理？",
                subtitle = "回到主页，点中间的圆形按钮即可开启或停止。",
            )
        }
        MochiListSection(
            header = "TUN 模式",
            footer = "TUN 依赖系统的 VPN 授权，首次开启时系统会请求确认。",
        ) {
            MochiListRow(
                title = "为什么需要 TUN",
                subtitle = "Android 没有系统级代理，只有 TUN 能接管其他应用的流量。",
            )
        }
        MochiListSection(header = "排查") {
            MochiListRow(
                title = "查看运行日志",
                subtitle = "连接异常时，先看最近的事件记录。",
                chevron = true,
                onClick = { nav.push(Routes.Logs) },
            )
        }
    }
}

@Composable
fun AboutPage(nav: MochiNavigator) {
    MochiCompactTitleScaffold(
        title = "关于",
        navigationIcon = { MochiBackButton() },
    ) {
        MochiListSection(header = "应用") {
            MochiListRow(title = "名称", value = "AegisX")
            MochiListRow(title = "版本", value = "2.11.37")
            MochiListRow(title = "内核", value = "Clash Meta")
            MochiListRow(title = "包名", subtitle = "com.github.metacubex.clash.mochi")
        }
        MochiListSection(header = "界面") {
            MochiListRow(title = "组件库", subtitle = "Mochi Compose 0.3.0")
            MochiListRow(title = "布局", subtitle = "两标签栏，主页单一主操作舞台")
        }
    }
}
