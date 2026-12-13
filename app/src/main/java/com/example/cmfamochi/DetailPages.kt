package com.example.cmfamochi

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.github.kr328.clash.BuildConfig
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiBarButton
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.MochiSheetContent
import ui.feice.mochi.basic.MochiSheetHeader
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.mochiSheetBackdrop
import ui.feice.mochi.basic.rememberMochiSheetState
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.mochiListSection
import ui.feice.mochi.list.rows
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiCompactTitleScaffold
import ui.feice.mochi.navigation.MochiNavigator

/** What the single bottom sheet is currently showing. */
private enum class ConfigSheet { None, Import, Actions, Edit }

@Composable
fun ConfigsPage(state: AppState, nav: MochiNavigator) {
    val sheet = rememberMochiSheetState()
    var mode by remember { mutableStateOf(ConfigSheet.None) }
    var activeName by remember { mutableStateOf("") }
    var nameField by remember { mutableStateOf("") }
    var urlField by remember { mutableStateOf("") }
    var ageField by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<String?>(null) }

    fun openImport() {
        nameField = ""
        urlField = ""
        ageField = ""
        mode = ConfigSheet.Import
        sheet.show()
    }

    fun openActions(profile: String) {
        activeName = profile
        mode = ConfigSheet.Actions
        sheet.show()
    }

    fun openEdit() {
        val detail = state.profileDetail(activeName)
        if (detail == null) {
            sheet.hide()
            return
        }
        nameField = detail.name
        urlField = detail.source
        ageField = detail.ageKey
        mode = ConfigSheet.Edit
    }

    // Always re-read when the page opens: an import or rename finished elsewhere used to stay
    // invisible until the app itself was restarted.
    LaunchedEffect(Unit) { state.refreshProfiles() }

    Box(Modifier.mochiSheetBackdrop(sheet)) {
        LiteLazyScaffold(
            title = "配置",
            subtitle = "订阅与配置文件",
            navigationIcon = { MochiBackButton() },
            onRefresh = { state.refreshProfiles() },
            actions = {
                MochiBarButton(
                    text = "导入",
                    onClick = { openImport() },
                    navId = "configs.import",
                )
            },
        ) {
            if (state.profileNames.isEmpty()) {
                item {
                    MochiEmptyState(
                        title = "还没有配置",
                        message = "导入机场订阅链接后，即可选择节点并开启代理。",
                        action = {
                            MochiButton(onClick = { openImport() }) { Text("导入订阅") }
                        },
                    )
                }
            } else {
                // One card for the whole group; rows are recycled by the lazy section.
                mochiListSection("configs", header = "订阅") {
                    rows(state.profileNames, key = { it }) { profileName ->
                        MochiListRow(
                            title = profileName,
                            subtitle = if (profileName == state.configName) "当前使用" else "点按管理",
                            checked = profileName == state.configName,
                            chevron = true,
                            onClick = { openActions(profileName) },
                        )
                    }
                }
            }
        }
    }

    MochiSheet(state = sheet, onDismiss = { mode = ConfigSheet.None }) {
        MochiSheetHeader(
            title = when (mode) {
                ConfigSheet.Edit -> "编辑配置"
                ConfigSheet.Actions -> activeName
                else -> "导入订阅"
            },
            navigationIcon = {
                MochiBarIconButton(onClick = { sheet.hide() }) {
                    AegisIcon(AegisIcons.Close, contentDescription = "关闭")
                }
            },
            actions = {
                if (mode != ConfigSheet.Actions) {
                    MochiBarButton(
                        text = if (mode == ConfigSheet.Edit) "保存" else "导入",
                        navId = "configs.submit",
                        onClick = {
                            if (nameField.isBlank()) return@MochiBarButton
                            if (mode == ConfigSheet.Edit) {
                                if (urlField.isBlank()) return@MochiBarButton
                                state.updateProfile(
                                    oldName = activeName,
                                    newName = nameField.trim(),
                                    source = urlField.trim(),
                                    ageKey = ageField,
                                )
                            } else {
                                if (urlField.isBlank()) return@MochiBarButton
                                state.createProfileFromUrl(
                                    name = nameField.trim(),
                                    url = urlField.trim(),
                                    ageKey = ageField,
                                )
                            }
                            sheet.hide()
                        },
                    )
                }
            },
        )
        MochiSheetContent {
            when (mode) {
                ConfigSheet.Actions -> MochiListSection(header = "") {
                    MochiListRow(
                        title = "设为当前配置",
                        subtitle = if (activeName == state.configName) "正在使用" else "立即切换并重载内核",
                        checked = activeName == state.configName,
                        onClick = {
                            state.selectProfile(activeName)
                            sheet.hide()
                        },
                    )
                    MochiListRow(
                        title = "编辑配置",
                        subtitle = "修改名称、订阅地址或私钥",
                        chevron = true,
                        onClick = { openEdit() },
                    )
                    MochiListRow(
                        title = "删除配置",
                        subtitle = "同时删除已下载的节点文件",
                        onClick = {
                            pendingDelete = activeName
                            sheet.hide()
                        },
                    )
                }

                else -> {
                    MochiTextField(
                        value = nameField,
                        onValueChange = { nameField = it },
                        placeholder = "名称，例如「主力机场」",
                    )
                    MochiTextField(
                        value = urlField,
                        onValueChange = { urlField = it },
                        placeholder = "订阅地址 https://…",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    )
                    MochiTextField(
                        value = ageField,
                        onValueChange = { ageField = it },
                        placeholder = "AGE 私钥（选填，加密订阅才需要）",
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        MochiDialog(
            visible = true,
            onDismissRequest = { pendingDelete = null },
            title = "删除配置",
            message = "「$target」及其已下载的节点文件会被移除，此操作不可撤销。",
            actions = persistentListOf(
                MochiDialogAction(
                    label = "取消",
                    role = MochiDialogActionRole.Cancel,
                    onClick = { pendingDelete = null },
                ),
                MochiDialogAction(
                    label = "删除",
                    role = MochiDialogActionRole.Destructive,
                    onClick = {
                        state.deleteProfile(target)
                        pendingDelete = null
                    },
                ),
            ),
        )
    }

    // Any import failure surfaced after the import sheet has closed: the sheet's own error
    // line is gone by then, so the reason has to be a dialog. This covers both "host
    // unreachable" and "the core could not parse what the host returned" (expired links
    // usually answer with an HTML error page).
    state.importError?.let { message ->
        MochiDialog(
            visible = true,
            onDismissRequest = { state.importError = null },
            title = if (message.startsWith("订阅链接无法访问")) "订阅无法访问" else "导入失败",
            message = message,
            actions = persistentListOf(
                MochiDialogAction(
                    label = "知道了",
                    role = MochiDialogActionRole.Cancel,
                    onClick = { state.importError = null },
                ),
                // The probe only tests what this process can reach; the core downloads
                // through its own stack, so allow the import to proceed regardless.
                MochiDialogAction(
                    label = "仍然导入",
                    role = MochiDialogActionRole.Primary,
                    onClick = { state.importPendingProfileAnyway() },
                ),
            ),
        )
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
            MochiListRow(
                title = "AGE 私钥是什么？",
                subtitle = "部分机场用 age 加密订阅内容，填上私钥才能解密；普通订阅留空即可。",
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
            // The debug variant appends ".debug" to the version; the About page shows the
            // release number only.
            MochiListRow(
                title = "版本",
                value = BuildConfig.VERSION_NAME.removeSuffix(".debug"),
            )
            MochiListRow(title = "内核", value = "Clash Meta")
            MochiListRow(title = "包名", subtitle = BuildConfig.APPLICATION_ID)
        }
        MochiListSection(header = "界面") {
            MochiListRow(title = "组件库", subtitle = "Mochi Compose 0.3.0")
            MochiListRow(title = "布局", subtitle = "两标签栏，主页单一主操作舞台")
        }
    }
}
