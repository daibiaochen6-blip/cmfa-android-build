package com.example.cmfamochi

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiBarButton
import ui.feice.mochi.basic.Text
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.theme.MochiTheme

@Composable
fun ProxiesPage(state: AppState, nav: MochiNavigator) {
    var selectedGroup by remember { mutableIntStateOf(0) }

    val groupCount = state.proxyGroups.size
    val groupIndex = selectedGroup.coerceIn(0, (groupCount - 1).coerceAtLeast(0))
    val group = state.proxyGroups.getOrNull(groupIndex)

    // Lazy fetch: the snapshot is no longer loaded eagerly at app start.
    LaunchedEffect(Unit) {
        if (state.proxyGroups.isEmpty() && state.running) state.loadProxies()
    }

    LiteLazyScaffold(
        title = "节点",
        subtitle = "选择代理节点",
        navigationIcon = { MochiBackButton() },
        actions = {
            MochiBarButton(
                text = "测试延迟",
                navId = "proxies.testdelay",
                onClick = { group?.let { state.testDelay(it.name) } },
            )
        },
    ) {
        if (groupCount == 0) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (state.running) "未读取到节点，请确认配置已加载" else "启动代理后即可选择节点",
                        style = MochiTheme.textStyles.body,
                        color = MochiTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            // Horizontally scrollable pill bar for proxy groups (like a service-notice tab strip).
            // The previous segmented control squeezed every long emoji group name into one row.
            item {
                val listState = rememberLazyListState()
                LaunchedEffect(groupIndex) {
                    if (groupIndex in 0 until groupCount) {
                        listState.animateScrollToItem(groupIndex)
                    }
                }
                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    itemsIndexed(state.proxyGroups, key = { _, g -> g.name }) { index, g ->
                        GroupPill(
                            text = g.name,
                            selected = index == groupIndex,
                            onClick = { selectedGroup = index },
                        )
                    }
                }
            }

            if (group != null) {
                item {
                    Text(
                        text = "${group.type} · ${group.nodes.size} 个节点 · 当前 ${group.now.ifBlank { "未选择" }}",
                        style = MochiTheme.textStyles.footnote,
                        color = MochiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
                items(group.nodes, key = { "${group.name}/${it.name}" }) { node ->
                    MochiListCard {
                        MochiListRow(
                            title = node.name,
                            subtitle = buildString {
                                append(node.type)
                                if (node.delay in 1..60000) append(" · ${node.delay} ms")
                                else append(" · 未测速")
                            },
                            checked = node.name == group.now,
                            onClick = { state.selectProxy(group.name, node.name) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MochiTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) cs.primary else cs.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(
            text = text,
            style = MochiTheme.textStyles.subhead,
            color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
