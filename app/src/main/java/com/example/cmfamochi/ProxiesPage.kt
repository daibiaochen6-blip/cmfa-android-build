package com.example.cmfamochi

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiBarButton
import ui.feice.mochi.basic.MochiChip
import ui.feice.mochi.basic.MochiChipGroup
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiSearchBar
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.mochiListSection
import ui.feice.mochi.list.rows
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiNavigator

@Composable
fun ProxiesPage(state: AppState, nav: MochiNavigator) {
    var selectedGroup by remember { mutableIntStateOf(0) }

    val groupCount = state.proxyGroups.size
    val groupIndex = selectedGroup.coerceIn(0, (groupCount - 1).coerceAtLeast(0))
    val group = state.proxyGroups.getOrNull(groupIndex)
    val testing = group != null && group.name in state.testingGroups
    val query = state.nodeQuery.trim()

    // Derived on every recomposition instead of being remembered: a finished delay test
    // replaces the node list, and the order has to follow it without an extra request.
    val visibleNodes = group?.nodes.orEmpty()
        .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
        .let { nodes ->
            if (state.sortNodesByDelay) {
                // Stable sort, so equally fast nodes keep the group's own order. Untested and
                // timed-out nodes (delay 0) are pushed to the end instead of the front.
                nodes.sortedBy { if (it.delay in 1..60000) it.delay else Int.MAX_VALUE }
            } else {
                nodes
            }
        }

    // The snapshot is not loaded eagerly at start; fetch it when this page opens.
    LaunchedEffect(Unit) {
        if (state.proxyGroups.isEmpty() && state.running) state.loadProxies()
    }

    LiteLazyScaffold(
        title = "节点",
        subtitle = "选择代理节点",
        navigationIcon = { MochiBackButton() },
        // Pull down to re-read the snapshot from the core; the list re-sorts itself after.
        onRefresh = { state.loadProxiesNow() },
        searchBar = {
            MochiSearchBar(
                query = state.nodeQuery,
                onQueryChange = { state.nodeQuery = it },
                placeholder = "搜索节点",
            )
        },
        actions = {
            MochiBarButton(
                text = if (testing) "测试中" else "测试延迟",
                navId = "proxies.testdelay",
                onClick = { group?.let { state.testDelay(it.name) } },
            )
        },
    ) {
        if (group == null) {
            item {
                MochiEmptyState(
                    title = if (state.running) "未读取到节点" else "代理未开启",
                    message = if (state.running) {
                        "确认配置已加载，然后下拉刷新本页。"
                    } else {
                        "先在主页开启代理，节点列表才会出现。"
                    },
                )
            }
        } else {
            item {
                // Filter chips scroll horizontally; the scaffold already applies the 16.dp
                // page padding, so the group needs no extra content padding of its own.
                MochiChipGroup(contentPadding = PaddingValues(0.dp)) {
                    state.proxyGroups.forEachIndexed { index, proxyGroup ->
                        MochiChip(
                            label = proxyGroup.name,
                            selected = index == groupIndex,
                            onClick = { selectedGroup = index },
                        )
                    }
                }
            }

            if (visibleNodes.isEmpty()) {
                item {
                    MochiEmptyState(
                        title = "没有匹配的节点",
                        message = "当前分组里没有包含「$query」的节点，换个关键词试试。",
                    )
                }
            }

            mochiListSection(
                "nodes",
                header = if (query.isBlank()) {
                    "节点"
                } else {
                    "节点（${visibleNodes.size}/${group.nodes.size}）"
                },
                footer = when {
                    testing -> "正在测试延迟，完成后会自动刷新结果。"
                    visibleNodes.isEmpty() -> "清空搜索框可查看全部节点。"
                    state.sortNodesByDelay && group.name in state.testedGroups ->
                        "已按延迟从低到高排列。当前节点：${group.now.ifBlank { "未选择" }}"
                    group.name in state.testedGroups -> "当前节点：${group.now.ifBlank { "未选择" }}"
                    state.sortNodesByDelay -> "已按延迟从低到高排列，未测速的节点排在最后。"
                    else -> "点右上角「测试延迟」可测量每个节点的响应时间。"
                },
            ) {
                rows(visibleNodes, key = { "${group.name}/${it.name}" }) { node ->
                    MochiListRow(
                        title = node.name,
                        subtitle = nodeStateLabel(node, testing, group.name in state.testedGroups),
                        checked = node.name == group.now,
                        onClick = { state.selectProxy(group.name, node.name) },
                    )
                }
            }
        }
    }
}

/**
 * One clear state per node: a running test, a measured delay, a timeout, or untested.
 * The core reports both "never measured" and "probe failed" as 0, so the group's own
 * tested flag decides between the last two.
 */
private fun nodeStateLabel(node: NodeInfo, testing: Boolean, testedOnce: Boolean): String = when {
    testing -> "测试中…"
    node.delay in 1..60000 -> "${node.type}，${node.delay} 毫秒"
    testedOnce -> "${node.type}，超时"
    else -> "${node.type}，未测速"
}
