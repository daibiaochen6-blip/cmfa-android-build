package com.example.cmfamochi

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import ui.feice.mochi.basic.MochiBarButton
import ui.feice.mochi.basic.Text
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiCompactTitleScaffold
import ui.feice.mochi.navigation.MochiLargeTitleScaffold
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.theme.MochiTheme

@Composable
fun ConfigsPage(state: AppState, nav: MochiNavigator) {
    var showImport by remember { mutableStateOf(false) }
    var importName by remember { mutableStateOf("") }
    var importUrl by remember { mutableStateOf("") }

    LiteLazyScaffold(
        title = "配置",
        navigationIcon = { MochiBackButton() },
        actions = {
            MochiBarButton(
                text = "导入",
                onClick = { showImport = true },
                navId = "configs.import",
            )
        },
    ) {
        if (state.profileNames.isEmpty()) {
            item {
                Text(
                    text = "暂无配置，请点击右上角「导入」填写订阅名称和地址。",
                    style = MochiTheme.textStyles.body,
                    color = MochiTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // Do NOT key by name: duplicate import names would produce duplicate keys and crash LazyColumn.
        items(state.profileNames) { name ->
            MochiListCard {
                MochiListRow(
                    title = name,
                    subtitle = if (name == state.configName) "当前使用" else "点击启用",
                    checked = name == state.configName,
                    onClick = {
                        state.selectProfile(name)
                        nav.pop()
                    },
                )
            }
        }
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text(text = "导入订阅") },
            text = {
                androidx.compose.foundation.layout.Column {
                    OutlinedTextField(
                        value = importName,
                        onValueChange = { importName = it },
                        label = { Text("名称") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = importUrl,
                        onValueChange = { importUrl = it },
                        label = { Text("订阅地址") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (importName.isNotBlank() && importUrl.isNotBlank()) {
                        state.createProfileFromUrl(importName.trim(), importUrl.trim())
                        showImport = false
                        importName = ""
                        importUrl = ""
                    }
                }) { Text("导入") }
            },
            dismissButton = {
                TextButton(onClick = { showImport = false }) { Text("取消") }
            },
        )
    }
}

@Composable
fun LogsPage(state: AppState, nav: MochiNavigator) {
    LiteLazyScaffold(
        title = "日志",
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
                Text(
                    text = "暂无日志",
                    style = MochiTheme.textStyles.body,
                    color = MochiTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(state.logs, key = { it.id }) { entry ->
            MochiListCard {
                MochiListRow(
                    title = entry.level,
                    subtitle = entry.message,
                    value = entry.time,
                )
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
                subtitle = "在配置页点击右上角“导入”，填写订阅名称和地址。",
            )
            MochiListRow(
                title = "如何开启代理？",
                subtitle = "回到主页，点击中央的圆形按钮即可开启或停止服务。",
            )
            MochiListRow(
                title = "TUN 模式是什么？",
                subtitle = "TUN 模式会接管设备全局流量，适合不支持代理设置的应用。",
            )
        }
        MochiListSection(header = "排查") {
            MochiListRow(
                title = "查看运行日志",
                subtitle = "若连接异常，可在日志页查看最近事件。",
                chevron = true,
                onClick = { nav.push(Routes.Logs) },
            )
        }
    }
}

@Composable
fun AboutPage(nav: MochiNavigator) {
    MochiLargeTitleScaffold(
        title = "关于",
        navigationIcon = { MochiBackButton() },
    ) {
        MochiListSection(header = "应用") {
            MochiListRow(title = "名称", subtitle = "AegisX")
            MochiListRow(title = "版本", subtitle = "2.11.37")
            MochiListRow(title = "内核", subtitle = "Clash Meta")
            MochiListRow(title = "包名", subtitle = "com.github.metacubex.clash.mochi")
        }
        MochiListSection(header = "界面") {
            MochiListRow(title = "组件库", subtitle = "Mochi Compose 0.3.0")
            MochiListRow(title = "设计", subtitle = "双标签栏 · 圆形开启按钮")
        }
    }
}
