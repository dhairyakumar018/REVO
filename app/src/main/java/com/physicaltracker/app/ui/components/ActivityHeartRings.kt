package com.physicaltracker.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.physicaltracker.app.ui.theme.TrackerTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

object ActivityRingColors {
    val Steps = Color(0xFF2EE67D)          // Outer heart — Steps (mint emerald)
    val ActiveTime = Color(0xFF38BDF8)     // Middle heart — Logged workout active time (sky cyan)
    val ActivityCalories = Color(0xFFFF4D8D) // Inner heart — Estimated activity calories (coral pink)

    fun stepsFor(isLight: Boolean): Color = if (isLight) Color(0xFF10B981) else Steps
    fun activeTimeFor(isLight: Boolean): Color = if (isLight) Color(0xFF0284C7) else ActiveTime
    fun caloriesFor(isLight: Boolean): Color = if (isLight) Color(0xFFE11D48) else ActivityCalories
}

/**
 * Three nested heart-shaped progress rings drawn with a smooth parametric curve
 * starting at the top cleft and sweeping clockwise around both lobes.
 */
@Composable
fun ActivityHeartRings(
    stepsProgress: Float,
    activeTimeProgress: Float,
    caloriesProgress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp,
    description: String = "Daily activity rings"
) {
    val isLight = TrackerTheme.colors.isLight
    val animSteps by animateFloatAsState(
        targetValue = stepsProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "heartSteps"
    )
    val animActive by animateFloatAsState(
        targetValue = activeTimeProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "heartActive"
    )
    val animCalories by animateFloatAsState(
        targetValue = caloriesProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "heartCalories"
    )

    val unitPoints = remember { buildUnitHeartPoints(segments = 160) }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = description }
    ) {
        val strokeWidth = (this.size.minDimension * 0.068f).coerceIn(10f, 22f)
        val ringGap = strokeWidth * 1.38f
        val centerX = this.size.width / 2f
        val centerY = this.size.height / 2f
        val maxRadius = (this.size.minDimension / 2f) - strokeWidth * 0.9f

        val rings = listOf(
            Triple(maxRadius, ActivityRingColors.stepsFor(isLight), animSteps),
            Triple(maxRadius - ringGap, ActivityRingColors.activeTimeFor(isLight), animActive),
            Triple(maxRadius - ringGap * 2f, ActivityRingColors.caloriesFor(isLight), animCalories)
        )

        val strokeStyle = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val trackAlpha = if (isLight) 0.22f else 0.16f
        rings.forEach { (radius, color, progress) ->
            if (radius <= 8f) return@forEach
            val fullPath = buildScaledHeartPath(unitPoints, centerX, centerY, radius)
            // Subtle colored track
            drawPath(
                path = fullPath,
                color = color.copy(alpha = trackAlpha),
                style = strokeStyle
            )
            if (progress > 0.005f) {
                val measure = PathMeasure()
                measure.setPath(fullPath, forceClosed = false)
                val partial = Path()
                measure.getSegment(
                    startDistance = 0f,
                    stopDistance = measure.length * progress.coerceIn(0f, 1f),
                    destination = partial,
                    startWithMoveTo = true
                )
                drawPath(
                    path = partial,
                    color = color,
                    style = strokeStyle
                )
            }
        }
    }
}

private fun buildUnitHeartPoints(segments: Int): List<Pair<Float, Float>> {
    // Raw parametric bounds: x in [-16, 16], y in [-17, 12] -> center Y offset +2.5
    val raw = (0..segments).map { i ->
        val t = (i.toDouble() / segments.toDouble()) * 2.0 * PI
        val x = 16.0 * sin(t).pow(3.0)
        val y = -(13.0 * cos(t) - 5.0 * cos(2.0 * t) - 2.0 * cos(3.0 * t) - cos(4.0 * t))
        x.toFloat() to y.toFloat()
    }
    val minX = raw.minOf { it.first }
    val maxX = raw.maxOf { it.first }
    val minY = raw.minOf { it.second }
    val maxY = raw.maxOf { it.second }
    val midX = (minX + maxX) / 2f
    val midY = (minY + maxY) / 2f
    val halfSpan = maxOf(maxX - minX, maxY - minY) / 2f
    return raw.map { (x, y) ->
        ((x - midX) / halfSpan) to ((y - midY) / halfSpan)
    }
}

private fun buildScaledHeartPath(
    unitPoints: List<Pair<Float, Float>>,
    cx: Float,
    cy: Float,
    radius: Float
): Path {
    val path = Path()
    unitPoints.forEachIndexed { idx, (ux, uy) ->
        val x = cx + ux * radius
        val y = cy + uy * radius
        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
