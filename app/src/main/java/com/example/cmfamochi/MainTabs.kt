package com.example.cmfamochi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon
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
                selectedIcon = { tint -> MochiIonicon("home", tint = tint, style = MochiIconStyle.Filled) },
            ) { tint -> MochiIonicon("home", tint = tint, style = MochiIconStyle.Outline) },
            MochiTabItem(
                label = "设置",
                selectedIcon = { tint -> MochiIonicon("settings", tint = tint, style = MochiIconStyle.Filled) },
            ) { tint -> MochiIonicon("settings", tint = tint, style = MochiIconStyle.Outline) },
        )
    }
    val tabState = rememberMochiTabScaffoldState()

    MochiTabScaffold(items = tabs, state = tabState) { index ->
        when (index) {
            0 -> HomePage(state, nav)
            else -> SettingsPage(state, controller, nav)
        }
    }
}
