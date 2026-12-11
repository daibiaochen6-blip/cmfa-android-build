package com.example.cmfamochi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.Text
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.theme.MochiTheme

@Composable
fun HomePage(state: AppState, nav: MochiNavigator) {
    LiteLazyScaffold(
        title = "AegisX",
        subtitle = "探索未知",
    ) {
        item { PowerDashboard(state) }

        item {
            MochiListCard {
                MochiListRow(
                    title = "配置",
                    subtitle = state.configName,
                    chevron = true,
                    onClick = { nav.push(Routes.Configs) },
                )
                MochiListRow(
                    title = "节点",
                    subtitle = state.proxyGroups.firstOrNull { it.now.isNotBlank() }?.now ?: "未选择",
                    chevron = true,
                    onClick = { nav.push(Routes.Proxies) },
                )
                MochiListRow(
                    title = "代理端口",
                    value = state.mixedPort,
                )
            }
        }

        item {
            MochiListCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "运行状态",
                        style = MochiTheme.textStyles.titleMedium,
                        color = MochiTheme.colorScheme.onSurface,
                    )
                    StatLine("累计流量", formatTraffic(state.trafficTotal))
                    StatLine("访问控制", state.accessModeLabel)
                }
            }
        }
    }
}

/**
 * Power dial built from the library's own button component instead of a hand-drawn
 * gradient ring: solid tonal when stopped, solid primary when running, with the
 * component's press feedback. No gradients, no decorative halo.
 */
@Composable
private fun PowerDashboard(state: AppState) {
    val cs = MochiTheme.colorScheme
    val running = state.running
    val label = if (running) "停止代理" else "开启代理"

    MochiListCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 26.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            MochiIconButton(
                onClick = { state.toggleRunning() },
                style = if (running) MochiButtonStyle.Filled else MochiButtonStyle.Tonal,
                size = 168.dp,
                modifier = Modifier.semantics { contentDescription = label },
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MochiIonicon(
                        if (running) "stop" else "power",
                        style = MochiIconStyle.Filled,
                        size = 46.dp,
                    )
                    Text(
                        text = if (running) "停止" else "开启",
                        style = MochiTheme.textStyles.labelLarge,
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (running) "运行中" else "已停止",
                    style = MochiTheme.textStyles.titleLarge,
                    color = cs.onSurface,
                )
                Text(
                    text = if (running) "流量已接管 · 点按停止" else "点按开启代理服务",
                    style = MochiTheme.textStyles.subhead,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MochiTheme.textStyles.body,
            color = MochiTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MochiTheme.textStyles.body,
            color = MochiTheme.colorScheme.onSurface,
        )
    }
}

/**
 * The core packs upload (high 32 bits) and download (low 32 bits) into one Long, and
 * each half stores a 30-bit magnitude plus a 2-bit unit selector. Treating that raw
 * Long as a byte count produced nonsense like "4194309.1 TB".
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
