package com.example.cmfamochi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiSearchBar
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.Text
import ui.feice.mochi.list.MochiListPickerRow
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.mochiListSection
import ui.feice.mochi.list.rows
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiNavigator

@Composable
fun AccessControlPage(state: AppState, nav: MochiNavigator) {
    // The cold-start scan runs in the background; this also retries if it returned nothing.
    LaunchedEffect(Unit) { state.ensureAppsLoaded() }

    val filtered = remember(state.accessQuery, state.accessApps) {
        val query = state.accessQuery.trim()
        if (query.isEmpty()) {
            state.accessApps
        } else {
            state.accessApps.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    val modeOptions = remember { persistentListOf("关闭", "白名单", "黑名单") }
    val allSelected = state.accessApps.isNotEmpty() && state.enabledAppCount == state.accessApps.size

    LiteLazyScaffold(
        title = "访问控制",
        subtitle = "选择哪些应用走代理",
        compact = true,
        navigationIcon = { MochiBackButton() },
        searchBar = {
            MochiSearchBar(
                query = state.accessQuery,
                onQueryChange = { state.accessQuery = it },
                placeholder = "搜索应用名称或包名",
                cancelText = "取消",
            )
        },
    ) {
        mochiListSection(
            "mode",
            header = "模式",
            footer = when (state.accessMode) {
                0 -> "所有应用都直接连接，代理只对本机端口生效。"
                1 -> "只有开启开关的应用走代理。"
                else -> "开启开关的应用不走代理，其余走代理。"
            },
        ) {
            row {
                MochiListPickerRow(
                    title = "访问控制模式",
                    options = modeOptions,
                    selectedIndex = state.accessMode,
                    onSelect = { state.changeAccessMode(it) },
                )
            }
        }

        when {
            state.accessLoading && filtered.isEmpty() -> item {
                MochiEmptyState(
                    title = "正在读取应用",
                    message = "首次读取设备上已安装的应用需要几秒钟。",
                )
            }

            filtered.isEmpty() -> item {
                MochiEmptyState(
                    title = if (state.accessError != null) "无法读取应用列表" else "没有匹配的应用",
                    message = state.accessError
                        ?: if (state.accessQuery.isBlank()) {
                            "设备上暂无可显示的应用。"
                        } else {
                            "换个关键词，或清空搜索条件。"
                        },
                    action = {
                        MochiButton(onClick = {
                            if (state.accessQuery.isNotBlank()) {
                                state.accessQuery = ""
                            } else {
                                state.ensureAppsLoaded(force = true)
                            }
                        }) {
                            Text(if (state.accessQuery.isNotBlank()) "清空搜索" else "重新读取")
                        }
                    },
                )
            }

            else -> mochiListSection(
                "apps",
                header = if (state.accessQuery.isBlank()) {
                    "应用"
                } else {
                    "搜索结果"
                },
            ) {
                row {
                    MochiListRow(
                        title = if (allSelected) "取消全选" else "全选",
                        value = "${state.enabledAppCount} / ${state.accessApps.size}",
                        enabled = state.accessMode != 0,
                        onClick = { state.selectAllApps(!allSelected) },
                    )
                }
                rows(filtered, key = { it.packageName }) { app ->
                    MochiListRow(
                        title = app.label,
                        subtitle = app.packageName,
                        enabled = state.accessMode != 0,
                        trailing = {
                            MochiSwitch(
                                checked = app.enabled,
                                onCheckedChange = { state.toggleApp(app.packageName) },
                                enabled = state.accessMode != 0,
                            )
                        },
                    )
                }
            }
        }
    }
}
