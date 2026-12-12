package com.example.cmfamochi

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import ui.feice.mochi.shape.MochiRoundedRectangle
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
                    subtitle = state.currentNodeName.ifBlank { "自动选择" },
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
                    // Monospaced digits keep the reading from shifting as the value grows.
                    trailing = {
                        NumericValue(formatTraffic(state.trafficTotal), width = 92.dp)
                    },
                )
                MochiListRow(
                    title = "访问控制",
                    value = state.accessModeLabel,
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
                .height(276.dp),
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

        Text(
            text = if (running) "代理已开启" else "代理已关闭",
            style = MochiTheme.textStyles.titleLarge,
            color = cs.onSurface,
        )

        NetworkStatusPanel(state)
    }
}

/**
 * Compact network panel: connection state and the node it runs through on the first line,
 * measured latency and the live transfer rates on the second. It stays one card at roughly
 * the height of the two text lines it replaced, and every value comes from the core.
 */
@Composable
private fun NetworkStatusPanel(state: AppState) {
    val cs = MochiTheme.colorScheme
    val running = state.running
    val node = state.currentNodeName.ifBlank { "自动选择" }
    val testing = state.testingGroups.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MochiRoundedRectangle(20.dp))
            .background(cs.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (running) cs.primary else cs.outline),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = when {
                    !running -> "未连接"
                    state.tunMode -> "已连接，全局代理"
                    else -> "已连接，本机端口"
                },
                modifier = Modifier.weight(1f),
                style = MochiTheme.textStyles.subhead,
                color = if (running) cs.primary else cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AegisIcon(AegisIcons.Activity, size = 13.dp, tint = cs.onSurfaceVariant)
            Spacer(Modifier.width(5.dp))
            Text(
                text = latencyLabel(state, testing),
                style = monospaced(MochiTheme.textStyles.footnote),
                color = cs.onSurfaceVariant,
                maxLines = 1,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = node,
                modifier = Modifier.weight(1f),
                style = MochiTheme.textStyles.footnote,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(10.dp))
            Rate(
                icon = AegisIcons.ArrowDown,
                value = state.downloadSpeed,
                tint = cs.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            Rate(
                icon = AegisIcons.ArrowUp,
                value = state.uploadSpeed,
                tint = cs.onSurfaceVariant,
            )
        }
    }
}

/** One direction of the live rate, arrow plus monospaced value so digits never jitter. */
@Composable
private fun Rate(
    icon: Int,
    value: Long,
    tint: androidx.compose.ui.graphics.Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AegisIcon(icon, size = 13.dp, tint = tint)
        Spacer(Modifier.width(4.dp))
        Text(
            text = formatRate(value),
            style = monospaced(MochiTheme.textStyles.footnote),
            color = tint,
            maxLines = 1,
        )
    }
}

/** Latency of the active node; a running test is reported instead of a stale number. */
private fun latencyLabel(state: AppState, testing: Boolean): String {
    if (!state.running) return "— ms"
    if (testing) return "测速中"
    val delay = state.currentNodeDelay
    // The core reports 65535 (and 0) for "no measurement yet"; only a real probe result
    // within the URL-test timeout counts as a delay.
    return if (delay in 1..60000) "$delay ms" else "— ms"
}
