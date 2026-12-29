package com.physicaltracker.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.steps.SensorAvailability

@Composable
fun CardShell(
    modifier: Modifier = Modifier,
    raised: Boolean = false,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = TrackerTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(if (raised) c.surfaceRaised else c.surface)
        .border(0.75.dp, c.hairline, shape)
        .let { if (onClick != null) it.clickable(role = Role.Button, onClick = onClick) else it }
        .padding(padding)
    Column(modifier = base, content = content)
}

@Composable
fun MetricPill(
    label: String,
    icon: ImageVector? = null,
    tint: Color = TrackerTheme.colors.accent,
    container: Color = TrackerTheme.colors.surfaceRaised,
    onClick: (() -> Unit)? = null
) {
    val shape = CircleShape
    Row(
        modifier = Modifier
            .clip(shape)
            .background(container)
            .border(0.75.dp, TrackerTheme.colors.hairline, shape)
            .let { if (onClick != null) it.clickable(role = Role.Button, onClick = onClick) else it }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = TrackerTheme.colors.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SensorBanner(
    availability: SensorAvailability,
    onRequestPermission: () -> Unit
) {
    if (availability == SensorAvailability.AVAILABLE) return
    val c = TrackerTheme.colors
    val isPermission = availability == SensorAvailability.PERMISSION_DENIED
    val title = if (isPermission) "Activity permission needed" else "Step sensor unavailable"
    val detail = if (isPermission) {
        "Allow physical activity access to automatically count steps via your device sensor."
    } else {
        "This device has no hardware step counter. Automatic step tracking is unavailable; workout tracking works fully."
    }

    CardShell(raised = true, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.warning.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = c.warning, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = c.label)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = c.labelSecondary)
            }
            if (isPermission) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.accent)
                        .clickable(role = Role.Button, onClick = onRequestPermission)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Allow", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = c.onAccent)
                }
            }
        }
    }
}

@Composable
fun MiniBarChart(
    values: List<Float>,
    labels: List<String>,
    highlightIndex: Int = -1,
    goalLine: Float? = null,
    onBarClick: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
    description: String = "Activity bar chart"
) {
    val c = TrackerTheme.colors
    val maxVal = maxOf(values.maxOrNull() ?: 1f, goalLine ?: 0f, 1f)
    Column(modifier = modifier.semantics { contentDescription = description }) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .let { base ->
                    if (onBarClick != null && values.isNotEmpty()) {
                        base.pointerInput(values.size) {
                            detectTapGestures { offset ->
                                val idx = ((offset.x / size.width.coerceAtLeast(1)) * values.size)
                                    .toInt()
                                    .coerceIn(0, values.lastIndex)
                                onBarClick(idx)
                            }
                        }
                    } else {
                        base
                    }
                }
        ) {
            val count = values.size.coerceAtLeast(1)
            val gap = 4.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3.dp.toPx())

            if (goalLine != null && goalLine > 0f) {
                val y = size.height * (1f - (goalLine / maxVal).coerceIn(0f, 1f))
                drawLine(
                    color = c.labelMuted.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            values.forEachIndexed { idx, v ->
                val ratio = (v / maxVal).coerceIn(0f, 1f)
                val h = (size.height * ratio).coerceAtLeast(if (v > 0f) 4.dp.toPx() else 3.dp.toPx())
                val x = idx * (barWidth + gap)
                val highlightColor = if (c.isLight) c.accentText else c.accent
                val color = when {
                    idx == highlightIndex -> highlightColor
                    goalLine != null && v >= goalLine -> highlightColor.copy(alpha = 0.72f)
                    v > 0f -> c.labelSecondary.copy(alpha = 0.45f)
                    else -> c.surfaceRaised
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        if (labels.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (labels.size <= 7) {
                    labels.forEachIndexed { idx, lbl ->
                        Text(
                            lbl,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (idx == highlightIndex) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (idx == highlightIndex) c.accentText else c.labelMuted
                        )
                    }
                } else {
                    Text(labels.first(), style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                    Text(labels[labels.size / 2], style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                    Text(labels.last(), style = MaterialTheme.typography.labelSmall, color = c.labelMuted)
                }
            }
        }
    }
}

@Composable
fun LineTrendChart(
    points: List<Float>,
    modifier: Modifier = Modifier,
    description: String = "Trend line chart"
) {
    val c = TrackerTheme.colors
    if (points.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(100.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Log at least 2 entries to see your trend.", style = MaterialTheme.typography.bodyMedium, color = c.labelMuted)
        }
        return
    }
    val minV = points.minOrNull() ?: 0f
    val maxV = points.maxOrNull() ?: 1f
    val span = (maxV - minV).coerceAtLeast(0.5f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
            .semantics { contentDescription = description }
    ) {
        val padX = 8.dp.toPx()
        val padY = 10.dp.toPx()
        val w = size.width - padX * 2
        val h = size.height - padY * 2
        val step = w / (points.size - 1).coerceAtLeast(1)

        val path = Path()
        points.forEachIndexed { idx, value ->
            val x = padX + idx * step
            val norm = ((value - minV) / span).coerceIn(0f, 1f)
            val y = padY + h * (1f - norm)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val strokeColor = if (c.isLight) c.accentText else c.accent
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        points.forEachIndexed { idx, value ->
            val x = padX + idx * step
            val norm = ((value - minV) / span).coerceIn(0f, 1f)
            val y = padY + h * (1f - norm)
            drawCircle(
                color = if (idx == points.lastIndex) strokeColor else c.surface,
                radius = 4.dp.toPx(),
                center = Offset(x, y)
            )
            if (idx != points.lastIndex) {
                drawCircle(color = strokeColor, radius = 4.dp.toPx(), center = Offset(x, y), style = Stroke(2.dp.toPx()))
            }
        }
    }
}
