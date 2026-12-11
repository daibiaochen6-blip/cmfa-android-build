package com.example.cmfamochi

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.theme.MochiTheme

/**
 * Numeric runs use a monospaced family so digits keep the same advance width. Values that
 * sit in a column (ports, counters) then line up exactly and stop jittering when they change.
 */
@Composable
fun numericStyle() = MochiTheme.textStyles.body.copy(fontFamily = FontFamily.Monospace)

/** Same monospaced treatment applied to another step of the type scale. */
fun monospaced(style: TextStyle) = style.copy(fontFamily = FontFamily.Monospace)

/** Right-aligned numeric value inside a fixed-width slot, so column edges stay put. */
@Composable
fun NumericValue(
    value: String,
    width: Dp = 58.dp,
    color: Color = MochiTheme.colorScheme.onSurface,
) {
    Text(
        text = value,
        modifier = Modifier.width(width),
        style = numericStyle(),
        color = color,
        maxLines = 1,
        textAlign = TextAlign.End,
    )
}
