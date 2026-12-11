package com.example.cmfamochi

import androidx.compose.ui.unit.dp

/**
 * Layout rhythm taken from the Mochi design spec.
 *
 * mochi-compose 0.3.0 exposes colour tokens through `MochiDefaults` but not the spacing
 * tokens documented for later versions, so the values are kept here instead of being
 * scattered as magic numbers across pages.
 */
object AegisLayout {
    /** Page, title, card and top-bar horizontal baseline. */
    val PageHorizontal = 16.dp

    /** Gap between ordinary sections. */
    val Section = 28.dp

    /** Gap around the primary action stage. */
    val Stage = 36.dp

    /** Larger gap used for readable detail pages. */
    val Reading = 20.dp
}
