package com.example.cmfamochi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiTabBarDefaults
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.navigation.MochiTabScaffold
import ui.feice.mochi.navigation.rememberMochiTabScaffoldState
import ui.feice.mochi.theme.ThemeController

@Composable
fun MainTabs(state: AppState, controller: ThemeController, nav: MochiNavigator) {
    val tabs = remember {
        persistentListOf(
            MochiTabItem(
                label = "主页",
                selectedIcon = { tint -> AegisIcon(AegisIcons.Home, tint = tint) },
            ) { tint -> AegisIcon(AegisIcons.Home, tint = tint) },
            MochiTabItem(
                label = "设置",
                selectedIcon = { tint -> AegisIcon(AegisIcons.Settings, tint = tint) },
            ) { tint -> AegisIcon(AegisIcons.Settings, tint = tint) },
        )
    }
    val tabState = rememberMochiTabScaffoldState()

    // Icon-only switches the bar to the library's compact 52dp capsule; the labelled
    // behaviour keeps the 64dp bar with its caption under each glyph.
    val behavior = if (state.tabBarLabels) {
        MochiTabBarDefaults.behavior()
    } else {
        MochiTabBarDefaults.iconOnlyBehavior()
    }

    MochiTabScaffold(
        items = tabs,
        state = tabState,
        behavior = behavior,
        // Library-native scroll behaviour: the bar morphs into its round capsule while
        // the page scrolls up and expands again on the way back. Opt-in per the setting.
        collapseOnScroll = state.collapseBarOnScroll,
    ) { index ->
        when (index) {
            0 -> HomePage(state, nav)
            else -> SettingsPage(state, controller, nav)
        }
    }
}
