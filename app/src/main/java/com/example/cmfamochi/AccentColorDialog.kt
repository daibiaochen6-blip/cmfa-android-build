package com.example.cmfamochi

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.Text
import ui.feice.mochi.shape.MochiCapsule
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.MochiTheme

/**
 * Accent colour picker rendered inside the library dialog.
 *
 * Only Compose primitives are used (a saturation/value plane plus a hue strip) because the
 * bundled colour sheet opens its own window and re-themes every frame while dragging, which
 * crashed on device. The value is committed once on 应用, so dragging never re-themes the app.
 */
@Composable
fun AccentColorDialog(
    initial: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit,
) {
    val hsv = remember(initial) {
        FloatArray(3).also { AndroidColor.colorToHSV(initial.toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var saturation by remember { mutableFloatStateOf(hsv[1]) }
    var brightness by remember { mutableFloatStateOf(hsv[2].coerceAtLeast(0.05f)) }

    val picked = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)))
    val outline = MochiTheme.colorScheme.outlineVariant

    MochiDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = "强调色",
        actions = persistentListOf(
            MochiDialogAction(
                label = "取消",
                role = MochiDialogActionRole.Cancel,
                onClick = onDismiss,
            ),
            MochiDialogAction(
                label = "应用",
                role = MochiDialogActionRole.Primary,
                onClick = { onConfirm(picked) },
            ),
        ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(MochiRoundedRectangle(14.dp))
                    .pointerInput(Unit) {
                        fun apply(position: Offset, width: Float, height: Float) {
                            if (width <= 0f || height <= 0f) return
                            saturation = (position.x / width).coerceIn(0f, 1f)
                            brightness = (1f - position.y / height).coerceIn(0f, 1f)
                        }

                        awaitEachGesture {
                            val down = awaitFirstDown()
                            apply(down.position, size.width.toFloat(), size.height.toFloat())
                            down.consume()
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                apply(change.position, size.width.toFloat(), size.height.toFloat())
                                change.consume()
                            }
                        }
                    },
            ) {
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.White, Color.hsv(hue, 1f, 1f))
                    )
                )
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black)
                    )
                )
                val thumb = Offset(saturation * size.width, (1f - brightness) * size.height)
                drawCircle(
                    color = Color.White,
                    radius = 9.dp.toPx(),
                    center = thumb,
                    style = Stroke(width = 3.dp.toPx()),
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.25f),
                    radius = 11.dp.toPx(),
                    center = thumb,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .clip(MochiCapsule)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            hue = (down.position.x / size.width.toFloat() * 360f).coerceIn(0f, 359.9f)
                            down.consume()
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                hue = (change.position.x / size.width.toFloat() * 360f).coerceIn(0f, 359.9f)
                                change.consume()
                            }
                        }
                    },
            ) {
                drawRect(
                    Brush.horizontalGradient(
                        (0..6).map { Color.hsv(it * 60f, 1f, 1f) }
                    )
                )
                val x = (hue / 360f) * size.width
                drawCircle(
                    color = Color.White,
                    radius = 8.dp.toPx(),
                    center = Offset(
                        x.coerceIn(8.dp.toPx(), size.width - 8.dp.toPx()),
                        size.height / 2f,
                    ),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(picked)
                        .border(1.dp, outline, CircleShape),
                )
                Column {
                    Text(
                        text = String.format("#%06X", 0xFFFFFF and picked.toArgb()),
                        style = MochiTheme.textStyles.body,
                        color = MochiTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "饱和度 ${(saturation * 100).toInt()}%，亮度 ${(brightness * 100).toInt()}%",
                        style = MochiTheme.textStyles.footnote,
                        color = MochiTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Small circular swatch used as the row trailing element; truly disabled when off. */
@Composable
fun AccentColorSwatch(color: Color, enabled: Boolean, onClick: () -> Unit) {
    val cs = MochiTheme.colorScheme
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (enabled) color else cs.surfaceContainerHighest)
            .border(1.dp, cs.outlineVariant, CircleShape)
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { onClick() })
                        }
                } else {
                    Modifier
                }
            ),
    )
}
