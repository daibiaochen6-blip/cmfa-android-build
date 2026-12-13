package com.example.cmfamochi

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import ui.feice.mochi.theme.MochiTheme

/**
 * Static icon set.
 *
 * The previous icons were drawn by the icon library at composition time (path decoding,
 * optical normalisation and a draw-on animation for every icon). With dozens of rows on
 * screen that per-icon work showed up as scroll jank, so the app now ships pre-compiled
 * vector drawables: Android decodes them once, Compose caches the painter, and tinting is
 * a colour filter instead of a redraw.
 *
 * Glyphs come from Lucide (ISC licence, free for commercial use) and are mirrored in
 * `res/drawable/ic_aegis_*.xml`. SF Symbols cannot be used here: Apple's licence limits
 * them to Apple platform interfaces, so they are not redistributable in an Android APK.
 */
object AegisIcons {
    @DrawableRes val Home = R.drawable.ic_aegis_home
    @DrawableRes val Settings = R.drawable.ic_aegis_settings

    @DrawableRes val File = R.drawable.ic_aegis_file
    @DrawableRes val Branch = R.drawable.ic_aegis_branch
    @DrawableRes val Transfer = R.drawable.ic_aegis_transfer
    @DrawableRes val Shield = R.drawable.ic_aegis_shield
    @DrawableRes val Contrast = R.drawable.ic_aegis_contrast
    @DrawableRes val Palette = R.drawable.ic_aegis_palette
    @DrawableRes val Brush = R.drawable.ic_aegis_brush
    @DrawableRes val Droplet = R.drawable.ic_aegis_droplet
    @DrawableRes val Gauge = R.drawable.ic_aegis_gauge
    @DrawableRes val Bolt = R.drawable.ic_aegis_bolt
    @DrawableRes val Power = R.drawable.ic_aegis_power
    @DrawableRes val Stop = R.drawable.ic_aegis_stop
    @DrawableRes val Wifi = R.drawable.ic_aegis_wifi
    @DrawableRes val Server = R.drawable.ic_aegis_server
    @DrawableRes val Link = R.drawable.ic_aegis_link
    @DrawableRes val Globe = R.drawable.ic_aegis_globe
    @DrawableRes val Help = R.drawable.ic_aegis_help
    @DrawableRes val Info = R.drawable.ic_aegis_info
    @DrawableRes val Close = R.drawable.ic_aegis_close
    @DrawableRes val Download = R.drawable.ic_aegis_download
    @DrawableRes val Chevron = R.drawable.ic_aegis_chevron
    @DrawableRes val More = R.drawable.ic_aegis_more
    @DrawableRes val Activity = R.drawable.ic_aegis_activity
    @DrawableRes val ArrowDown = R.drawable.ic_aegis_down
    @DrawableRes val ArrowUp = R.drawable.ic_aegis_up
}

/** Tinted static glyph; the painter is cached per resource id by Compose. */
@Composable
fun AegisIcon(
    @DrawableRes icon: Int,
    contentDescription: String? = null,
    tint: Color = MochiTheme.colorScheme.onSurfaceVariant,
    size: Dp = 22.dp,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = contentDescription,
        modifier = Modifier.size(size),
        tint = tint,
    )
}
