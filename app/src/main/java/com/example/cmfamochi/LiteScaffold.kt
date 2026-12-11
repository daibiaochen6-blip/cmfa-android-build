package com.example.cmfamochi

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import ui.feice.mochi.navigation.MochiLazyCompactTitleScaffold
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold

/**
 * Thin wrapper over the Mochi lazy scaffolds. Using the library scaffold restores
 * the signature top-bar blur and, importantly, its system-window inset handling
 * (status bar + bottom navigation), so content is never hidden behind the bottom bar.
 */
@Composable
fun LiteLazyScaffold(
    title: String,
    subtitle: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    searchBar: (@Composable () -> Unit)? = null,
    compact: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    if (compact) {
        MochiLazyCompactTitleScaffold(
            title = title,
            subtitle = subtitle ?: "",
            navigationIcon = navigationIcon,
            actions = actions,
            searchBar = searchBar,
            content = content,
        )
    } else {
        MochiLazyLargeTitleScaffold(
            title = title,
            subtitle = subtitle ?: "",
            navigationIcon = navigationIcon,
            actions = actions,
            searchBar = searchBar,
            content = content,
        )
    }
}
