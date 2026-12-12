package com.example.cmfamochi

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.ios.iosColorScheme
import ui.feice.mochi.ios.iosMaterials
import ui.feice.mochi.navigation.MochiNavHost
import ui.feice.mochi.navigation.rememberMochiNavigator
import ui.feice.mochi.theme.MochiMaterials
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.ThemeController
import ui.feice.mochi.theme.defaultTextStyles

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
    // the colour picker or flipping appearance. The iOS option bypasses the seed palette
    // and uses the UIKit semantic colours from mochi-ios.
    val scheme = if (state.colorSource == ColorSource.Ios) {
        iosColorScheme(isDark)
    } else {
        controller.colorScheme(isDark)
    }

    // Mochi's default material table renders solid surfaces; the iOS table switches the
    // liquid glass pipeline on for bars, menus, sheets and alerts.
    val materials = remember(state.liquidGlass) {
        if (state.liquidGlass) iosMaterials(glass = true, blur = true) else MochiMaterials()
    }

    // Heavier word mark for the large title, applied through the shared type scale.
    val textStyles = remember {
        val base = defaultTextStyles()
        base.copy(largeTitle = base.largeTitle.copy(fontWeight = FontWeight.W800))
    }

    // Swapping solid surfaces for glass would otherwise repaint the whole screen in one
    // frame. Blur the tree, then resolve back to sharp so the change reads as deliberate.
    val blurRadius = remember { Animatable(0f) }
    var previousGlass by remember { mutableStateOf(state.liquidGlass) }
    LaunchedEffect(state.liquidGlass) {
        if (previousGlass == state.liquidGlass) return@LaunchedEffect
        previousGlass = state.liquidGlass
        blurRadius.snapTo(28f)
        blurRadius.animateTo(0f, tween(durationMillis = 460, easing = FastOutSlowInEasing))
    }
    val blurModifier =
        if (blurRadius.value > 0.4f) Modifier.blur(blurRadius.value.dp) else Modifier

    // Persist appearance changes once the user stops fiddling, not on every colour frame.
    LaunchedEffect(state.appearance, state.colorSource, state.customColor, state.liquidGlass) {
        delay(500)
        state.saveAppearance()
    }

    MochiTheme(
        colors = scheme,
        materials = materials,
        textStyles = textStyles,
    ) {
        Box(blurModifier) {
            MochiNavHost(
                nav,
                Modifier,
                predictiveBack = state.predictiveBack,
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
        }
        MochiToastHost(toast)
    }
}
