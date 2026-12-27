package com.independent.smartwatch.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.independent.smartwatch.ui.theme.AppTokens

/**
 * Standard Warm White Card matching the reference screenshots:
 * #FFFFFF surface, 20.dp radius, 1.dp #E7DECD Bone border, soft shadow, 16.dp padding.
 */
@Composable
fun WarmCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AppTokens.SurfaceCard,
    onClick: (() -> Unit)? = null,
    contentDesc: String? = null,
    contentPadding: Dp = AppTokens.Space16,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "cardScale"
    )

    val isNeon = AppTokens.activePalette.isDark
    val borderBrush = if (isNeon) {
        Brush.linearGradient(
            listOf(
                AppTokens.Primary.copy(alpha = 0.85f),
                AppTokens.BorderHairline.copy(alpha = 0.75f),
                AppTokens.Secondary.copy(alpha = 0.85f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(AppTokens.BorderHairline.copy(alpha = 0.7f), AppTokens.BorderHairline.copy(alpha = 0.7f))
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .then(if (contentDesc != null) Modifier.semantics { contentDescription = contentDesc } else Modifier)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else Modifier
            ),
        shape = RoundedCornerShape(AppTokens.RadiusOuter),
        color = containerColor,
        border = BorderStroke(if (isNeon) 1.3.dp else 1.dp, borderBrush),
        shadowElevation = if (isNeon) 10.dp else 2.dp
    ) {
        Box(
            modifier = if (isNeon) {
                Modifier
                    .background(
                        Brush.radialGradient(
                            colors = listOf(AppTokens.Primary.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(100f, 0f),
                            radius = 520f
                        )
                    )
                    .padding(contentPadding)
            } else {
                Modifier.padding(contentPadding)
            },
            content = content
        )
    }
}

@Composable
fun CircularIconButton(
    icon: WatchIconKind,
    onClick: () -> Unit,
    contentDesc: String,
    showBadgeDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .size(44.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = contentDesc },
            shape = CircleShape,
            color = AppTokens.SurfaceCard,
            border = BorderStroke(1.dp, AppTokens.BorderHairline),
            shadowElevation = 1.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                WatchVectorIcon(kind = icon, color = AppTokens.Secondary, size = 20.dp)
            }
        }
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(AppTokens.Primary)
                    .border(1.5.dp, AppTokens.CanvasBg, CircleShape)
            )
        }
    }
}

@Composable
fun DateNavigatorBar(
    dateText: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppTokens.RadiusPill),
        color = AppTokens.SurfaceElevated,
        border = BorderStroke(1.dp, AppTokens.BorderHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTokens.Space8, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onPrev),
                contentAlignment = Alignment.Center
            ) {
                Text("<", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
            }
            Text(
                text = dateText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppTokens.TextPrimary
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onNext),
                contentAlignment = Alignment.Center
            ) {
                Text(">", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
            }
        }
    }
}

@Composable
fun CircularGoalRing(
    progress: Float?,
    valueText: String,
    subLabel: String? = null,
    accentColor: Color = AppTokens.Primary,
    size: Dp = 84.dp,
    strokeWidth: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "goalRing"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val s = strokeWidth.toPx()
            val inset = s / 2f
            val arcSize = Size(this.size.width - s, this.size.height - s)
            drawArc(
                color = AppTokens.SurfaceElevated,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = s, cap = StrokeCap.Round),
                topLeft = Offset(inset, inset),
                size = arcSize
            )
            if (progress != null && animated > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(accentColor, AppTokens.Secondary, accentColor)),
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    style = Stroke(width = s, cap = StrokeCap.Round),
                    topLeft = Offset(inset, inset),
                    size = arcSize
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valueText, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
            if (subLabel != null) {
                Text(subLabel, fontSize = 10.sp, color = AppTokens.TextSecondary)
            }
        }
    }
}

@Composable
fun HourlyBarChart(
    values: List<Float>,
    accentColor: Color = AppTokens.Primary,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            val count = values.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.48f).coerceAtLeast(3.dp.toPx())
            values.forEachIndexed { idx, v ->
                val x = idx * slotW + (slotW - barW) / 2f
                if (v > 0f) {
                    val norm = v.coerceIn(0.08f, 1f)
                    val barH = size.height * norm
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(x, size.height - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                } else {
                    val dotH = 2.dp.toPx()
                    drawRoundRect(
                        color = AppTokens.BorderHairline.copy(alpha = 0.65f),
                        topLeft = Offset(x, size.height - dotH),
                        size = Size(barW, dotH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("12AM", "6AM", "12PM", "6PM", "12AM").forEach { lbl ->
                Text(lbl, fontSize = 10.sp, color = AppTokens.TextMuted)
            }
        }
    }
}

@Composable
fun MiniTrendAreaChart(
    samples: List<Float>,
    lineColor: Color = AppTokens.Primary,
    height: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        if (samples.size < 2) {
            drawLine(
                color = AppTokens.BorderHairline,
                start = Offset(0f, size.height * 0.7f),
                end = Offset(size.width, size.height * 0.7f),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
            )
            return@Canvas
        }
        val min = (samples.minOrNull() ?: 0f) * 0.92f
        val max = (samples.maxOrNull() ?: 1f) * 1.05f
        val span = (max - min).coerceAtLeast(1f)
        val stepX = size.width / (samples.size - 1)
        val pts = samples.mapIndexed { idx, v ->
            val x = idx * stepX
            val y = size.height - ((v - min) / span) * (size.height - 6.dp.toPx()) - 3.dp.toPx()
            Offset(x, y)
        }
        val line = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) {
                val p0 = pts[i - 1]
                val p1 = pts[i]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(pts.last().x, size.height)
            lineTo(pts.first().x, size.height)
            close()
        }
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.25f), Color.Transparent))
        )
        drawPath(
            path = line,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun SleepStageBarcode(
    stages: List<Int>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(AppTokens.SurfaceElevated)
    ) {
        if (stages.isEmpty()) return@Canvas
        val w = size.width / stages.size
        stages.forEachIndexed { idx, st ->
            val c = when (st) {
                2 -> AppTokens.DimGreyColor
                1 -> AppTokens.DimGreyColor.copy(alpha = 0.55f)
                else -> AppTokens.BorderHairline
            }
            drawRect(color = c, topLeft = Offset(idx * w, 0f), size = Size(w + 0.5f, size.height))
        }
    }
}

private val AppTokens.DimGreyColor: Color get() = com.independent.smartwatch.ui.theme.PalettePrimitives.DimGrey

@Composable
fun LinearGoalBar(
    progress: Float,
    fillColor: Color = AppTokens.SemanticSuccess,
    height: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(AppTokens.RadiusPill))
            .background(AppTokens.SurfaceElevated)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(height)
                    .clip(RoundedCornerShape(AppTokens.RadiusPill))
                    .background(fillColor)
            )
        }
    }
}

@Composable
fun PrimaryPinkButton(
    text: String,
    icon: WatchIconKind? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = AppTokens.MinTouchTarget)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(AppTokens.RadiusPill),
        color = if (enabled) AppTokens.Primary else AppTokens.BorderHairline
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                WatchVectorIcon(kind = icon, color = Color.White, size = 16.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
    }
}

@Composable
fun SecondaryBoneButton(
    text: String,
    icon: WatchIconKind? = null,
    textColor: Color = AppTokens.Secondary,
    containerColor: Color = AppTokens.TintPink,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = AppTokens.MinTouchTarget)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(AppTokens.RadiusPill),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                WatchVectorIcon(kind = icon, color = textColor, size = 16.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        }
    }
}

@Composable
fun WarmToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = AppTokens.Primary,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = AppTokens.BorderHairline,
            uncheckedBorderColor = Color.Transparent
        )
    )
}

@Composable
fun FireBolttWatchGraphic(
    isConnected: Boolean,
    batteryPercent: Int?,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Watch straps
        drawRoundRect(
            color = Color(0xFF2D2A2E),
            topLeft = Offset(w * 0.28f, h * 0.02f),
            size = Size(w * 0.44f, h * 0.96f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        // Watch metallic bezel
        drawRoundRect(
            color = Color(0xFF1F1D21),
            topLeft = Offset(w * 0.14f, h * 0.16f),
            size = Size(w * 0.72f, h * 0.68f),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
        )
        // Inner screen gradient (Amaranth -> Hot Pink)
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(AppTokens.Secondary, AppTokens.Primary.copy(alpha = 0.85f), Color(0xFF25121B))
            ),
            topLeft = Offset(w * 0.20f, h * 0.22f),
            size = Size(w * 0.60f, h * 0.56f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        // Side button
        drawRoundRect(
            color = Color(0xFF4A464D),
            topLeft = Offset(w * 0.86f, h * 0.36f),
            size = Size(w * 0.05f, h * 0.24f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
        // Live status indicator dot on face
        drawCircle(
            color = if (isConnected) AppTokens.SemanticSuccess else AppTokens.BorderHairline,
            radius = 3.5.dp.toPx(),
            center = Offset(w * 0.70f, h * 0.32f)
        )
    }
}

@Composable
fun WarmBottomNavBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        "Home" to WatchIconKind.HOME,
        "Activity" to WatchIconKind.ACTIVITY,
        "Device" to WatchIconKind.DEVICE,
        "Insights" to WatchIconKind.INSIGHTS,
        "Profile" to WatchIconKind.PROFILE
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AppTokens.SurfaceCard,
        border = BorderStroke(1.dp, AppTokens.BorderHairline.copy(alpha = 0.8f)),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AppTokens.Space8, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, (label, iconKind) ->
                val selected = selectedIndex == idx
                val tint = if (selected) AppTokens.Primary else AppTokens.TextSecondary
                Column(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 56.dp, minHeight = AppTokens.MinTouchTarget)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Tab) { onSelect(idx) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(AppTokens.RadiusPill))
                                .background(AppTokens.Primary)
                        )
                        Spacer(Modifier.height(3.dp))
                    } else {
                        Spacer(Modifier.height(6.dp))
                    }
                    WatchVectorIcon(kind = iconKind, color = tint, size = 20.dp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint
                    )
                }
            }
        }
    }
}

@Composable
fun WatchCompanionLogo(modifier: Modifier = Modifier, size: Dp = 28.dp) {
    Canvas(modifier = modifier.size(size)) {
        drawRoundRect(
            color = AppTokens.Secondary,
            topLeft = Offset(this.size.width * 0.14f, this.size.height * 0.14f),
            size = Size(this.size.width * 0.72f, this.size.height * 0.72f),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
        )
        drawCircle(
            color = AppTokens.Primary,
            radius = this.size.minDimension * 0.24f,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}
