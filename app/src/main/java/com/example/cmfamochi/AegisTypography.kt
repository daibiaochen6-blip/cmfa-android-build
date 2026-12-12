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
 * Numeric runs use the platform monospaced family so every digit keeps the same advance
 * width. Values that sit in a column (ports, counters) then line up and stop jittering
 * when they change. The system face is used on purpose — no font resource is bundled.
 */
private val MonoFamily = FontFamily.Monospace

/** Body step with tabular digits — used for values that sit in a column. */
@Composable
fun numericStyle() = MochiTheme.textStyles.body.copy(fontFamily = MonoFamily)

/** Same monospaced treatment applied to another step of the type scale. */
fun monospaced(style: TextStyle) = style.copy(fontFamily = MonoFamily)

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
