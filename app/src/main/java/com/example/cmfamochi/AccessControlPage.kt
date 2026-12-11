package com.example.cmfamochi

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiSearchBar
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.list.MochiListPickerRow
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.basic.Text

@Composable
fun AccessControlPage(state: AppState, nav: MochiNavigator) {
    // Installed apps are loaded once in AppState (off the UI thread). If the cold-start
    // scan has not finished yet (or returned nothing), load them when this page opens.
    LaunchedEffect(Unit) { state.ensureAppsLoaded() }

    val filtered = remember(state.accessQuery, state.accessApps) {
        val query = state.accessQuery.trim()
        if (query.isEmpty()) {
            state.accessApps
        } else {
            state.accessApps.filter {
                it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    val modeOptions = remember { persistentListOf("关闭", "白名单", "黑名单") }

    LiteLazyScaffold(
        title = "访问控制",
        subtitle = "白名单 / 黑名单",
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
        item {
            MochiListSection(header = "模式") {
                MochiListPickerRow(
                    title = "访问控制模式",
                    options = modeOptions,
                    selectedIndex = state.accessMode,
                    onSelect = { state.changeAccessMode(it) },
                )
                MochiListRow(
                    title = "模式说明",
                    subtitle = when (state.accessMode) {
                        0 -> "所有应用均通过代理"
                        1 -> "仅选中的应用通过代理"
                        else -> "选中的应用不走代理"
                    },
                )
            }
        }

        item {
            MochiListRow(
                title = "全选 / 取消全选",
                subtitle = "已启用 ${state.enabledAppCount} 个应用",
                onClick = { state.selectAllApps(state.enabledAppCount != state.accessApps.size) },
            )
        }

        item {
            Text(
                text = when {
                    state.accessLoading && filtered.isEmpty() -> "正在读取应用列表…"
                    else -> "应用包列表 · ${filtered.size} 个"
                },
                style = MochiTheme.textStyles.footnote,
                color = MochiTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (filtered.isEmpty() && !state.accessLoading) {
            item {
                MochiListRow(
                    title = if (state.accessError != null) "无法读取应用列表" else "没有可显示的应用",
                    subtitle = state.accessError ?: "点按重新读取设备上已安装的应用",
                    onClick = { state.ensureAppsLoaded(force = true) },
                )
            }
        }

        // Lazy items with stable keys: only visible rows are composed and reused.
        // The previous implementation put every app into a single item{} via forEach,
        // composing hundreds of rows at once (huge CPU cost + OOM crashes).
        items(filtered, key = { it.packageName }) { app ->
            MochiListRow(
                title = app.label,
                subtitle = app.packageName,
                enabled = state.accessMode != 0,
                trailing = {
                    MochiSwitch(
                        checked = app.enabled,
                        onCheckedChange = { state.toggleApp(app.packageName) },
                    )
                },
            )
        }
    }
}
