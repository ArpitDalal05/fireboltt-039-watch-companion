package com.independent.smartwatch.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.independent.smartwatch.ui.theme.AppTokens

enum class WatchIconKind {
    HOME, ACTIVITY, DEVICE, INSIGHTS, PROFILE, RECORDS, SETTINGS,
    STEPS, DISTANCE, CALORIES, SLEEP, HEART, SPO2, BP, WEIGHT,
    DUMBBELL, WATER, TROPHY, BELL, CALENDAR, SYNC, TRASH, SEARCH,
    ALARM, CAMERA, CONTACTS, WATCH_FACE, CHECK, CLOCK, BRIGHTNESS,
    WEATHER, LANGUAGE, INFO, VIBRATION, UNITS, SHIELD
}

@Composable
fun TintedIconBox(
    kind: WatchIconKind,
    tintBg: Color = AppTokens.TintPink,
    iconColor: Color = AppTokens.Secondary,
    boxSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = AppTokens.RadiusIconBox,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(boxSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(tintBg),
        contentAlignment = Alignment.Center
    ) {
        WatchVectorIcon(kind = kind, color = iconColor, size = iconSize)
    }
}

@Composable
fun WatchVectorIcon(
    kind: WatchIconKind,
    color: Color,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = 1.9.dp.toPx()
        val stroke = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (kind) {
            WatchIconKind.HOME -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.46f)
                    lineTo(w * 0.86f, h * 0.86f)
                    lineTo(w * 0.62f, h * 0.86f)
                    lineTo(w * 0.62f, h * 0.58f)
                    lineTo(w * 0.38f, h * 0.58f)
                    lineTo(w * 0.38f, h * 0.86f)
                    lineTo(w * 0.14f, h * 0.86f)
                    close()
                }
                drawPath(p, color = color, style = stroke)
            }
            WatchIconKind.ACTIVITY, WatchIconKind.STEPS -> {
                drawCircle(color = color, radius = w * 0.10f, center = Offset(w * 0.58f, h * 0.18f))
                val p = Path().apply {
                    moveTo(w * 0.32f, h * 0.40f)
                    lineTo(w * 0.54f, h * 0.34f)
                    lineTo(w * 0.72f, h * 0.44f)
                    moveTo(w * 0.52f, h * 0.36f)
                    lineTo(w * 0.44f, h * 0.60f)
                    lineTo(w * 0.24f, h * 0.84f)
                    moveTo(w * 0.48f, h * 0.58f)
                    lineTo(w * 0.68f, h * 0.68f)
                    lineTo(w * 0.74f, h * 0.88f)
                }
                drawPath(p, color = color, style = stroke)
            }
            WatchIconKind.DEVICE, WatchIconKind.WATCH_FACE -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.24f, h * 0.22f),
                    size = Size(w * 0.52f, h * 0.56f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.34f, h * 0.10f), Offset(w * 0.66f, h * 0.10f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.34f, h * 0.90f), Offset(w * 0.66f, h * 0.90f), strokeWidth = s, cap = StrokeCap.Round)
                drawCircle(color, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.50f))
            }
            WatchIconKind.INSIGHTS -> {
                drawLine(color, Offset(w * 0.22f, h * 0.82f), Offset(w * 0.22f, h * 0.54f), strokeWidth = s * 1.4f, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.50f, h * 0.82f), Offset(w * 0.50f, h * 0.22f), strokeWidth = s * 1.4f, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.78f, h * 0.82f), Offset(w * 0.78f, h * 0.38f), strokeWidth = s * 1.4f, cap = StrokeCap.Round)
            }
            WatchIconKind.PROFILE, WatchIconKind.CONTACTS -> {
                drawCircle(color, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.30f), style = stroke)
                drawArc(
                    color = color,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.56f),
                    size = Size(w * 0.64f, h * 0.50f),
                    style = stroke
                )
            }
            WatchIconKind.RECORDS, WatchIconKind.TROPHY -> {
                val p = Path().apply {
                    moveTo(w * 0.28f, h * 0.20f)
                    lineTo(w * 0.72f, h * 0.20f)
                    lineTo(w * 0.66f, h * 0.52f)
                    lineTo(w * 0.34f, h * 0.52f)
                    close()
                    moveTo(w * 0.50f, h * 0.52f)
                    lineTo(w * 0.50f, h * 0.80f)
                    moveTo(w * 0.32f, h * 0.80f)
                    lineTo(w * 0.68f, h * 0.80f)
                }
                drawPath(p, color = color, style = stroke)
            }
            WatchIconKind.HEART -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.82f)
                    cubicTo(w * 0.12f, h * 0.56f, w * 0.14f, h * 0.20f, w * 0.36f, h * 0.22f)
                    cubicTo(w * 0.45f, h * 0.23f, w * 0.50f, h * 0.33f, w * 0.50f, h * 0.35f)
                    cubicTo(w * 0.50f, h * 0.33f, w * 0.55f, h * 0.23f, w * 0.64f, h * 0.22f)
                    cubicTo(w * 0.86f, h * 0.20f, w * 0.88f, h * 0.56f, w * 0.50f, h * 0.82f)
                }
                drawPath(p, color = color, style = Fill)
            }
            WatchIconKind.SPO2, WatchIconKind.BP -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    cubicTo(w * 0.80f, h * 0.52f, w * 0.78f, h * 0.84f, w * 0.50f, h * 0.84f)
                    cubicTo(w * 0.22f, h * 0.84f, w * 0.20f, h * 0.52f, w * 0.50f, h * 0.14f)
                }
                drawPath(p, color = color, style = Fill)
            }
            WatchIconKind.CALORIES -> {
                val p = Path().apply {
                    moveTo(w * 0.52f, h * 0.14f)
                    cubicTo(w * 0.76f, h * 0.36f, w * 0.80f, h * 0.82f, w * 0.50f, h * 0.84f)
                    cubicTo(w * 0.22f, h * 0.82f, w * 0.26f, h * 0.46f, w * 0.52f, h * 0.14f)
                }
                drawPath(p, color = color, style = Fill)
            }
            WatchIconKind.DISTANCE -> {
                drawCircle(color, radius = w * 0.22f, center = Offset(w * 0.50f, h * 0.36f), style = stroke)
                drawCircle(color, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.36f))
                drawLine(color, Offset(w * 0.35f, h * 0.52f), Offset(w * 0.50f, h * 0.84f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.65f, h * 0.52f), Offset(w * 0.50f, h * 0.84f), strokeWidth = s, cap = StrokeCap.Round)
            }
            WatchIconKind.SLEEP -> {
                drawArc(
                    color = color,
                    startAngle = 45f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.18f),
                    size = Size(w * 0.64f, h * 0.64f),
                    style = stroke
                )
            }
            WatchIconKind.WEIGHT, WatchIconKind.UNITS -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.16f, h * 0.20f),
                    size = Size(w * 0.68f, h * 0.64f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.50f, h * 0.46f), Offset(w * 0.62f, h * 0.34f), strokeWidth = s, cap = StrokeCap.Round)
            }
            WatchIconKind.DUMBBELL -> {
                drawLine(color, Offset(w * 0.22f, h * 0.50f), Offset(w * 0.78f, h * 0.50f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.22f, h * 0.30f), Offset(w * 0.22f, h * 0.70f), strokeWidth = s * 1.4f, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.78f, h * 0.30f), Offset(w * 0.78f, h * 0.70f), strokeWidth = s * 1.4f, cap = StrokeCap.Round)
            }
            WatchIconKind.WATER -> {
                val p = Path().apply {
                    moveTo(w * 0.26f, h * 0.20f)
                    lineTo(w * 0.74f, h * 0.20f)
                    lineTo(w * 0.66f, h * 0.84f)
                    lineTo(w * 0.34f, h * 0.84f)
                    close()
                }
                drawPath(p, color = color, style = stroke)
            }
            WatchIconKind.BELL -> {
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.68f)
                    lineTo(w * 0.78f, h * 0.68f)
                    lineTo(w * 0.70f, h * 0.40f)
                    cubicTo(w * 0.70f, h * 0.20f, w * 0.30f, h * 0.20f, w * 0.30f, h * 0.40f)
                    close()
                }
                drawPath(p, color = color, style = stroke)
                drawCircle(color, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.80f))
            }
            WatchIconKind.CALENDAR -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.16f, h * 0.24f),
                    size = Size(w * 0.68f, h * 0.60f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.16f, h * 0.42f), Offset(w * 0.84f, h * 0.42f), strokeWidth = s)
                drawLine(color, Offset(w * 0.34f, h * 0.14f), Offset(w * 0.34f, h * 0.30f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.66f, h * 0.14f), Offset(w * 0.66f, h * 0.30f), strokeWidth = s, cap = StrokeCap.Round)
            }
            WatchIconKind.SETTINGS, WatchIconKind.BRIGHTNESS -> {
                drawCircle(color, radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                for (i in 0 until 8) {
                    val rad = (i * 45.0) * kotlin.math.PI / 180.0
                    val x1 = w * 0.50f + (w * 0.25f * kotlin.math.cos(rad)).toFloat()
                    val y1 = h * 0.50f + (h * 0.25f * kotlin.math.sin(rad)).toFloat()
                    val x2 = w * 0.50f + (w * 0.36f * kotlin.math.cos(rad)).toFloat()
                    val y2 = h * 0.50f + (h * 0.36f * kotlin.math.sin(rad)).toFloat()
                    drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = s, cap = StrokeCap.Round)
                }
            }
            WatchIconKind.SYNC -> {
                drawArc(
                    color = color,
                    startAngle = 20f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.18f),
                    size = Size(w * 0.64f, h * 0.64f),
                    style = stroke
                )
            }
            WatchIconKind.SEARCH -> {
                drawCircle(color, radius = w * 0.26f, center = Offset(w * 0.44f, h * 0.44f), style = stroke)
                drawLine(color, Offset(w * 0.64f, h * 0.64f), Offset(w * 0.84f, h * 0.84f), strokeWidth = s, cap = StrokeCap.Round)
            }
            WatchIconKind.TRASH -> {
                drawLine(color, Offset(w * 0.22f, h * 0.26f), Offset(w * 0.78f, h * 0.26f), strokeWidth = s, cap = StrokeCap.Round)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.28f, h * 0.26f),
                    size = Size(w * 0.44f, h * 0.56f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    style = stroke
                )
            }
            WatchIconKind.ALARM, WatchIconKind.CLOCK -> {
                drawCircle(color, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.52f), style = stroke)
                drawLine(color, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.50f, h * 0.32f), strokeWidth = s, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.64f, h * 0.52f), strokeWidth = s, cap = StrokeCap.Round)
            }
            WatchIconKind.CAMERA -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.16f, h * 0.28f),
                    size = Size(w * 0.68f, h * 0.50f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = stroke
                )
                drawCircle(color, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.53f), style = stroke)
            }
            WatchIconKind.CHECK -> {
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.52f)
                    lineTo(w * 0.42f, h * 0.72f)
                    lineTo(w * 0.78f, h * 0.30f)
                }
                drawPath(p, color = color, style = stroke)
            }
            else -> {
                drawCircle(color, radius = w * 0.30f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
            }
        }
    }
}
