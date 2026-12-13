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
 *
 * `onRefresh` opts a page into the library's pull-to-refresh gesture; leaving it null keeps
 * the scaffold exactly as before (no spinner, no gesture).
 */
@Composable
fun LiteLazyScaffold(
    title: String,
    subtitle: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    searchBar: (@Composable () -> Unit)? = null,
    onRefresh: (suspend () -> Unit)? = null,
    compact: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    when {
        compact && onRefresh != null -> MochiLazyCompactTitleScaffold(
            title = title,
            subtitle = subtitle ?: "",
            navigationIcon = navigationIcon,
            actions = actions,
            searchBar = searchBar,
            onRefresh = onRefresh,
            content = content,
        )

        compact -> MochiLazyCompactTitleScaffold(
            title = title,
            subtitle = subtitle ?: "",
            navigationIcon = navigationIcon,
            actions = actions,
            searchBar = searchBar,
            content = content,
        )

        onRefresh != null -> MochiLazyLargeTitleScaffold(
            title = title,
            subtitle = subtitle ?: "",
            navigationIcon = navigationIcon,
            actions = actions,
            searchBar = searchBar,
            onRefresh = onRefresh,
            content = content,
        )

        else -> MochiLazyLargeTitleScaffold(
            title = title,
            subtitle = subtitle ?: "",
            navigationIcon = navigationIcon,
            actions = actions,
            searchBar = searchBar,
            content = content,
        )
    }
}
