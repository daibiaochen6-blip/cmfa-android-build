package com.example.cmfamochi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.Text
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.theme.MochiTheme

/**
 * Tool home built as a single action stage followed by two grouped lists: no card around
 * the stage, one visual focus (the power control), everything else reads as supporting
 * information.
 */
@Composable
fun HomePage(state: AppState, nav: MochiNavigator) {
    LiteLazyScaffold(title = "AegisX", subtitle = "探索未知") {
        // Primary stage: sits directly on the grouped background, not inside a card.
        item { PowerStage(state) }

        item {
            MochiListSection(header = "连接") {
                MochiListRow(
                    title = "配置",
                    subtitle = if (state.configName.isBlank()) "尚未导入订阅" else state.configName,
                    leading = { AegisIcon(AegisIcons.File) },
                    chevron = true,
                    onClick = { nav.push(Routes.Configs) },
                )
                MochiListRow(
                    title = "节点",
                    subtitle = currentNode(state),
                    leading = { AegisIcon(AegisIcons.Branch) },
                    chevron = true,
                    onClick = { nav.push(Routes.Proxies) },
                )
            }
        }

        item {
            MochiListSection(
                header = "状态",
                footer = "流量为本次内核会话的累计值。",
            ) {
                MochiListRow(
                    title = "累计流量",
                    leading = { AegisIcon(AegisIcons.Transfer) },
                    // Monospaced digits keep the reading from shifting as the value grows.
                    trailing = {
                        NumericValue(formatTraffic(state.trafficTotal), width = 92.dp)
                    },
                )
                MochiListRow(
                    title = "访问控制",
                    value = state.accessModeLabel,
                    leading = { AegisIcon(AegisIcons.Shield) },
                )
            }
        }
    }
}

/** One primary control, with the world outline sitting behind it as a quiet backdrop. */
@Composable
private fun PowerStage(state: AppState) {
    val cs = MochiTheme.colorScheme
    val running = state.running

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = AegisLayout.Section),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(264.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Drawn first so it stays behind the button and never takes pointer input.
            WorldMapBackground(Modifier.matchParentSize())

            MochiIconButton(
                onClick = { state.toggleRunning() },
                style = if (running) MochiButtonStyle.Filled else MochiButtonStyle.Tonal,
                size = 96.dp,
                modifier = Modifier.semantics {
                    contentDescription = if (running) "停止代理" else "开启代理"
                },
            ) {
                AegisIcon(
                    icon = if (running) AegisIcons.Stop else AegisIcons.Power,
                    tint = if (running) cs.onPrimary else cs.onSecondaryContainer,
                    size = 40.dp,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = if (running) "代理已开启" else "代理已关闭",
                style = MochiTheme.textStyles.titleLarge,
                color = cs.onSurface,
            )
            Text(
                text = if (running) "点按停止，恢复直连" else "点按开启，自动接管全局流量",
                style = MochiTheme.textStyles.subhead,
                color = cs.onSurfaceVariant,
            )
        }

        NodeConnectionStatus(state)
    }
}

/** Node and connection state, one short fact per line instead of a joined range. */
@Composable
private fun NodeConnectionStatus(state: AppState) {
    val cs = MochiTheme.colorScheme
    val running = state.running

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "节点 ${currentNode(state)}",
            style = MochiTheme.textStyles.footnote,
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = when {
                running && state.tunMode -> "已连接，全局流量由 TUN 接管"
                running -> "已连接，仅本机代理端口可用"
                else -> "未连接"
            },
            style = MochiTheme.textStyles.footnote,
            color = if (running) cs.primary else cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** First group that already has a selected node, otherwise the selector's own label. */
private fun currentNode(state: AppState): String =
    state.proxyGroups.firstOrNull { it.now.isNotBlank() }?.now ?: "自动选择"

/**
 * The core packs upload (high 32 bits) and download (low 32 bits) into one Long, and
 * each half stores a 30-bit magnitude plus a 2-bit unit selector.
 */
private fun formatTraffic(packed: Long): String {
    if (packed == 0L) return "0 B"
    val upload = decodeTrafficHalf((packed ushr 32) and 0xFFFFFFFFL)
    val download = decodeTrafficHalf(packed and 0xFFFFFFFFL)
    return formatBytes(upload + download)
}

private fun decodeTrafficHalf(value: Long): Long {
    val unit = (value ushr 30) and 0x3
    val magnitude = value and 0x3FFFFFFFL
    return when (unit) {
        0L -> magnitude
        1L -> magnitude shl 10
        2L -> magnitude shl 20
        else -> magnitude shl 30
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val gb = bytes.toDouble() / 1024 / 1024 / 1024
    if (gb >= 1) return "%.2f GB".format(gb)
    val mb = bytes.toDouble() / 1024 / 1024
    if (mb >= 1) return "%.1f MB".format(mb)
    val kb = bytes.toDouble() / 1024
    if (kb >= 1) return "%.1f KB".format(kb)
    return "$bytes B"
}
