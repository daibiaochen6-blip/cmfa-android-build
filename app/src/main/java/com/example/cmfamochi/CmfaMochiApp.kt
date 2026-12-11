package com.example.cmfamochi

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.navigation.MochiNavHost
import ui.feice.mochi.navigation.rememberMochiNavigator
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.ThemeController

@Composable
fun CmfaMochiApp(state: AppState) {
    // Navigation state lives above the theme so a theme change never resets the page stack.
    val nav = rememberMochiNavigator(Routes.Main)
    val toast = rememberMochiToastState()

    // One controller for the app's lifetime. The library controller exposes observable
    // properties, so updating them is the supported way to change look. Recreating the
    // controller on every switch (the previous approach) re-themed the whole tree and
    // dropped frames on dark/light and colour changes.
    val controller = remember {
        ThemeController(state.colorSchemeMode(), keyColor = state.customColor)
    }
    SideEffect {
        val mode = state.colorSchemeMode()
        if (controller.colorSchemeMode != mode) controller.colorSchemeMode = mode
        if (controller.keyColor != state.customColor) controller.keyColor = state.customColor
    }

    val isDark = when (state.appearance) {
        Appearance.System -> isSystemInDarkTheme()
        Appearance.Light -> false
        Appearance.Dark -> true
    }

    // Static scheme instead of the built-in 420ms colour tween: one recomposition per
    // switch, no per-frame invalidation of every composable while the user is dragging
    // the colour picker or flipping appearance.
    val scheme = controller.colorScheme(isDark)

    // Persist appearance changes once the user stops fiddling, not on every colour frame.
    LaunchedEffect(state.appearance, state.colorSource, state.customColor) {
        delay(500)
        state.saveAppearance()
    }

    MochiTheme(colors = scheme) {
        MochiNavHost(
            nav,
            Modifier,
            predictiveBack = false,
            windowGlass = false,
        ) { route ->
            when (route) {
                Routes.Main -> MainTabs(state, controller, nav)
                Routes.Configs -> ConfigsPage(state, nav)
                Routes.Proxies -> ProxiesPage(state, nav)
                Routes.Logs -> LogsPage(state, nav)
                Routes.Help -> HelpPage(nav)
                Routes.About -> AboutPage(nav)
                Routes.AccessControl -> AccessControlPage(state, nav)
                else -> MainTabs(state, controller, nav)
            }
        }
        MochiToastHost(toast)
    }
}
