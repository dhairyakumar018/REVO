package com.physicaltracker.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.Exercise

private enum class MovementPattern {
    BENCH_PRESS, PUSH_UP, OVERHEAD_PRESS, LAT_PULL, ROW, SQUAT, HINGE, LUNGE, CURL, LATERAL_RAISE, PLANK, HANG, CALF_RAISE, CARDIO_WALK
}

private fun classifyPattern(ex: Exercise): MovementPattern {
    val n = ex.name.lowercase()
    return when {
        n.contains("push-up") || n.contains("pushup") -> MovementPattern.PUSH_UP
        n.contains("bench") || n.contains("chest fly") || n.contains("incline dumbbell") -> MovementPattern.BENCH_PRESS
        n.contains("overhead press") -> MovementPattern.OVERHEAD_PRESS
        n.contains("pulldown") || n.contains("pull-up") -> MovementPattern.LAT_PULL
        n.contains("row") || n.contains("face pull") -> MovementPattern.ROW
        n.contains("squat") || n.contains("leg press") -> MovementPattern.SQUAT
        n.contains("deadlift") || n.contains("leg curl") -> MovementPattern.HINGE
        n.contains("lunge") -> MovementPattern.LUNGE
        n.contains("lateral raise") -> MovementPattern.LATERAL_RAISE
        n.contains("curl") || n.contains("triceps") || n.contains("extension") -> MovementPattern.CURL
        n.contains("plank") -> MovementPattern.PLANK
        n.contains("hang") -> MovementPattern.HANG
        n.contains("calf") -> MovementPattern.CALF_RAISE
        n.contains("walk") || ex.bodyPart.equals("Cardio", ignoreCase = true) -> MovementPattern.CARDIO_WALK
        else -> MovementPattern.OVERHEAD_PRESS
    }
}

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset = Offset(lerp(a.x, b.x, t), lerp(a.y, b.y, t))

private val MuscleHighlightRed = Color(0xFFDC2626)
private val FigureSlate = Color(0xFF334155)
private val FigureShade = Color(0xFF94A3B8)
private val EquipmentGray = Color(0xFF64748B)

/**
 * Clean-room original anatomical-style vector form guide displayed on a crisp light plate
 * with highlighted primary target muscles and a tap-anywhere `|| tap to pause` pill.
 * Contains NO proprietary Gym visual media assets.
 */
@Composable
fun ExerciseFormGuide(
    exercise: Exercise,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val c = TrackerTheme.colors
    val pattern = remember(exercise.id, exercise.name) { classifyPattern(exercise) }
    var playing by remember { mutableStateOf(!compact) }

    val transition = rememberInfiniteTransition(label = "formLoop")
    val animPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "formPhase"
    )
    val t = if (playing) animPhase else 0.5f

    if (compact) {
        Box(
            modifier = modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(0.75.dp, c.hairline, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(36.dp)) {
                drawAnatomicalPattern(pattern, 0.35f, strokeScale = 0.58f)
            }
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(0.75.dp, Color(0x1A0F172A), RoundedCornerShape(20.dp))
            .clickable(role = Role.Button) { playing = !playing }
            .semantics { contentDescription = "Form diagram for ${exercise.name}; tap to ${if (playing) "pause" else "play"}" }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            drawLine(
                color = Color(0xFFE2E8F0),
                start = Offset(size.width * 0.10f, size.height * 0.85f),
                end = Offset(size.width * 0.90f, size.height * 0.85f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            drawAnatomicalPattern(pattern, t, strokeScale = 1f)
        }

        // Bottom-right floating "|| tap to pause" pill matching clean minimal UX
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .clip(CircleShape)
                .background(Color(0xB30F172A))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = if (playing) "tap to pause" else "tap to play",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = Color.White
            )
        }
    }
}

private fun DrawScope.drawAnatomicalPattern(
    pattern: MovementPattern,
    t: Float,
    strokeScale: Float
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val limb = (minOf(w, h) * 0.068f * strokeScale).coerceAtLeast(2.8f)
    val headR = (minOf(w, h) * 0.072f).coerceAtLeast(3.2f)

    fun segment(a: Offset, b: Offset, width: Float = limb, color: Color = FigureSlate) {
        drawLine(color = color, start = a, end = b, strokeWidth = width, cap = StrokeCap.Round)
    }

    fun muscle(a: Offset, b: Offset, width: Float = limb * 1.15f) {
        drawLine(color = FigureSlate, start = a, end = b, strokeWidth = width * 1.08f, cap = StrokeCap.Round)
        drawLine(color = MuscleHighlightRed.copy(alpha = 0.88f), start = lerpOffset(a, b, 0.14f), end = lerpOffset(a, b, 0.86f), strokeWidth = width * 0.78f, cap = StrokeCap.Round)
    }

    fun head(p: Offset) {
        drawCircle(FigureSlate, headR, p)
        drawCircle(Color(0xFF475569), headR * 0.72f, Offset(p.x, p.y - headR * 0.1f))
    }

    fun barbell(center: Offset, halfLen: Float = w * 0.16f) {
        drawLine(EquipmentGray, Offset(center.x - halfLen, center.y), Offset(center.x + halfLen, center.y), limb * 0.45f, StrokeCap.Round)
        drawRoundRect(FigureSlate, Offset(center.x - halfLen - limb * 0.4f, center.y - limb * 1.15f), Size(limb * 0.8f, limb * 2.3f), CornerRadius(4f, 4f))
        drawRoundRect(FigureSlate, Offset(center.x + halfLen - limb * 0.4f, center.y - limb * 1.15f), Size(limb * 0.8f, limb * 2.3f), CornerRadius(4f, 4f))
    }

    fun dumbbell(p: Offset) {
        drawCircle(EquipmentGray, limb * 0.72f, p)
        drawCircle(FigureSlate, limb * 0.42f, p)
    }

    fun torso(hip: Offset, shoulder: Offset, highlighted: Boolean = false) {
        if (highlighted) muscle(hip, shoulder, limb * 1.55f)
        else segment(hip, shoulder, limb * 1.55f, FigureSlate)
        // Subtle rib/core line
        drawLine(Color.White.copy(alpha = 0.25f), lerpOffset(hip, shoulder, 0.25f), lerpOffset(hip, shoulder, 0.78f), strokeWidth = 1.6f * strokeScale)
    }

    when (pattern) {
        MovementPattern.SQUAT -> {
            val ankle = Offset(cx + w * 0.02f, h * 0.83f)
            val knee = lerpOffset(Offset(cx + w * 0.05f, h * 0.60f), Offset(cx + w * 0.12f, h * 0.65f), t)
            val hip = lerpOffset(Offset(cx - w * 0.02f, h * 0.43f), Offset(cx - w * 0.11f, h * 0.63f), t)
            val shoulder = lerpOffset(Offset(cx, h * 0.23f), Offset(cx + w * 0.03f, h * 0.40f), t)
            torso(hip, shoulder)
            segment(ankle, knee, limb * 0.92f)
            muscle(knee, hip, limb * 1.25f) // Quads & glutes highlighted
            head(Offset(shoulder.x, shoulder.y - headR * 1.38f))
            barbell(Offset(shoulder.x - w * 0.02f, shoulder.y), w * 0.12f)
            drawCircle(FigureShade, limb * 0.35f, knee)
        }

        MovementPattern.HINGE -> {
            val ankle = Offset(cx, h * 0.83f)
            val knee = lerpOffset(Offset(cx + w * 0.02f, h * 0.61f), Offset(cx - w * 0.02f, h * 0.63f), t)
            val hip = lerpOffset(Offset(cx, h * 0.44f), Offset(cx - w * 0.14f, h * 0.47f), t)
            val shoulder = lerpOffset(Offset(cx + w * 0.01f, h * 0.24f), Offset(cx + w * 0.15f, h * 0.42f), t)
            val hand = lerpOffset(Offset(hip.x + w * 0.05f, h * 0.47f), Offset(shoulder.x - w * 0.01f, h * 0.69f), t)
            segment(ankle, knee, limb * 0.9f)
            muscle(knee, hip, limb * 1.2f) // Hamstrings
            muscle(hip, shoulder, limb * 1.45f) // Posterior chain
            segment(shoulder, hand, limb * 0.85f)
            head(lerpOffset(Offset(shoulder.x, shoulder.y - headR * 1.35f), Offset(shoulder.x + headR * 1.05f, shoulder.y - headR * 0.65f), t))
            barbell(hand, w * 0.11f)
        }

        MovementPattern.LUNGE -> {
            val hip = lerpOffset(Offset(cx, h * 0.44f), Offset(cx, h * 0.58f), t)
            val shoulder = Offset(hip.x, hip.y - h * 0.22f)
            val frontKnee = lerpOffset(Offset(cx + w * 0.09f, h * 0.62f), Offset(cx + w * 0.14f, h * 0.65f), t)
            val frontFoot = Offset(cx + w * 0.15f, h * 0.83f)
            val backKnee = lerpOffset(Offset(cx - w * 0.09f, h * 0.64f), Offset(cx - w * 0.08f, h * 0.81f), t)
            val backFoot = Offset(cx - w * 0.18f, h * 0.83f)
            muscle(hip, frontKnee, limb * 1.18f)
            segment(frontKnee, frontFoot, limb * 0.88f)
            muscle(hip, backKnee, limb * 1.1f)
            segment(backKnee, backFoot, limb * 0.82f)
            torso(hip, shoulder)
            head(Offset(shoulder.x, shoulder.y - headR * 1.35f))
        }

        MovementPattern.BENCH_PRESS -> {
            drawRoundRect(Color(0xFFCBD5E1), Offset(cx - w * 0.25f, h * 0.66f), Size(w * 0.50f, limb * 0.9f), CornerRadius(6f, 6f))
            segment(Offset(cx - w * 0.18f, h * 0.67f), Offset(cx - w * 0.18f, h * 0.83f), limb * 0.55f, EquipmentGray)
            segment(Offset(cx + w * 0.18f, h * 0.67f), Offset(cx + w * 0.18f, h * 0.83f), limb * 0.55f, EquipmentGray)
            val shoulder = Offset(cx - w * 0.10f, h * 0.60f)
            val hip = Offset(cx + w * 0.12f, h * 0.60f)
            val hand = lerpOffset(Offset(shoulder.x, h * 0.45f), Offset(shoulder.x, h * 0.20f), t)
            torso(hip, shoulder, highlighted = true)
            segment(hip, Offset(cx + w * 0.22f, h * 0.62f), limb)
            segment(Offset(cx + w * 0.22f, h * 0.62f), Offset(cx + w * 0.24f, h * 0.83f), limb * 0.85f)
            muscle(shoulder, hand, limb * 0.95f)
            head(Offset(cx - w * 0.19f, h * 0.57f))
            barbell(hand, w * 0.12f)
        }

        MovementPattern.PUSH_UP -> {
            val ankle = Offset(cx - w * 0.26f, h * 0.81f)
            val shoulder = lerpOffset(Offset(cx + w * 0.18f, h * 0.53f), Offset(cx + w * 0.18f, h * 0.71f), t)
            val hip = lerpOffset(Offset(cx - w * 0.04f, h * 0.67f), Offset(cx - w * 0.04f, h * 0.75f), t)
            val hand = Offset(cx + w * 0.18f, h * 0.83f)
            segment(ankle, hip, limb * 0.95f)
            torso(hip, shoulder, highlighted = true)
            muscle(shoulder, hand, limb * 0.88f)
            head(Offset(shoulder.x + headR * 1.25f, shoulder.y - headR * 0.25f))
        }

        MovementPattern.OVERHEAD_PRESS -> {
            val hip = Offset(cx, h * 0.55f)
            val shoulder = Offset(cx, h * 0.34f)
            val hand = lerpOffset(Offset(cx + w * 0.02f, h * 0.31f), Offset(cx, h * 0.10f), t)
            segment(Offset(cx, h * 0.83f), hip, limb * 1.05f)
            torso(hip, shoulder)
            muscle(shoulder, hand, limb * 0.95f)
            head(Offset(cx, h * 0.22f))
            barbell(hand, w * 0.13f)
        }

        MovementPattern.LAT_PULL -> {
            segment(Offset(cx - w * 0.20f, h * 0.10f), Offset(cx + w * 0.20f, h * 0.10f), limb * 0.5f, EquipmentGray)
            val hand = lerpOffset(Offset(cx, h * 0.16f), Offset(cx, h * 0.43f), t)
            drawLine(EquipmentGray, Offset(cx, h * 0.10f), hand, strokeWidth = 3f)
            val hip = Offset(cx, h * 0.68f)
            val shoulder = Offset(cx, h * 0.46f)
            torso(hip, shoulder, highlighted = true)
            muscle(shoulder, hand, limb * 0.92f)
            segment(hip, Offset(cx + w * 0.11f, h * 0.72f), limb)
            segment(Offset(cx + w * 0.11f, h * 0.72f), Offset(cx + w * 0.13f, h * 0.83f), limb * 0.85f)
            head(Offset(cx, h * 0.35f))
            barbell(hand, w * 0.14f)
        }

        MovementPattern.ROW -> {
            val foot = Offset(cx - w * 0.06f, h * 0.83f)
            val hip = Offset(cx - w * 0.08f, h * 0.50f)
            val shoulder = Offset(cx + w * 0.12f, h * 0.36f)
            val elbow = lerpOffset(Offset(shoulder.x + w * 0.02f, h * 0.55f), Offset(shoulder.x - w * 0.04f, h * 0.35f), t)
            val hand = lerpOffset(Offset(shoulder.x + w * 0.03f, h * 0.69f), Offset(cx + w * 0.05f, h * 0.47f), t)
            segment(foot, hip, limb * 1.05f)
            torso(hip, shoulder, highlighted = true)
            muscle(shoulder, elbow, limb * 0.95f)
            segment(elbow, hand, limb * 0.82f)
            head(Offset(shoulder.x + headR * 1.2f, shoulder.y - headR * 0.55f))
            barbell(hand, w * 0.09f)
        }

        MovementPattern.CURL -> {
            val hip = Offset(cx, h * 0.54f)
            val shoulder = Offset(cx, h * 0.31f)
            val elbow = Offset(cx + w * 0.02f, h * 0.48f)
            val hand = lerpOffset(Offset(elbow.x + w * 0.01f, h * 0.66f), Offset(elbow.x + w * 0.07f, h * 0.35f), t)
            segment(Offset(cx, h * 0.83f), hip, limb * 1.05f)
            torso(hip, shoulder)
            muscle(shoulder, elbow, limb * 1.0f)
            segment(elbow, hand, limb * 0.82f)
            head(Offset(cx, h * 0.19f))
            dumbbell(hand)
        }

        MovementPattern.LATERAL_RAISE -> {
            val hip = Offset(cx, h * 0.54f)
            val shoulderL = Offset(cx - w * 0.07f, h * 0.30f)
            val shoulderR = Offset(cx + w * 0.07f, h * 0.30f)
            val handL = lerpOffset(Offset(cx - w * 0.10f, h * 0.56f), Offset(cx - w * 0.27f, h * 0.31f), t)
            val handR = lerpOffset(Offset(cx + w * 0.10f, h * 0.56f), Offset(cx + w * 0.27f, h * 0.31f), t)
            segment(Offset(cx - w * 0.05f, h * 0.83f), hip, limb * 0.95f)
            segment(Offset(cx + w * 0.05f, h * 0.83f), hip, limb * 0.95f)
            torso(hip, Offset(cx, h * 0.30f))
            segment(shoulderL, shoulderR, limb * 1.15f)
            muscle(shoulderL, handL, limb * 0.88f)
            muscle(shoulderR, handR, limb * 0.88f)
            head(Offset(cx, h * 0.18f))
            dumbbell(handL); dumbbell(handR)
        }

        MovementPattern.PLANK -> {
            val ankle = Offset(cx - w * 0.26f, h * 0.77f)
            val hip = Offset(cx, h * 0.67f)
            val shoulder = Offset(cx + w * 0.20f, h * 0.63f)
            val elbow = Offset(cx + w * 0.20f, h * 0.79f)
            segment(ankle, hip, limb * 0.95f)
            torso(hip, shoulder, highlighted = true)
            segment(shoulder, elbow, limb * 0.85f)
            segment(elbow, Offset(cx + w * 0.27f, h * 0.79f), limb * 0.78f)
            head(Offset(shoulder.x + headR * 1.2f, shoulder.y - headR * 0.2f))
        }

        MovementPattern.HANG -> {
            segment(Offset(cx - w * 0.22f, h * 0.13f), Offset(cx + w * 0.22f, h * 0.13f), limb * 0.55f, EquipmentGray)
            val sway = lerp(-w * 0.02f, w * 0.02f, t)
            val shoulder = Offset(cx + sway, h * 0.34f)
            val hip = Offset(cx + sway, h * 0.56f)
            muscle(Offset(cx - w * 0.08f, h * 0.13f), shoulder, limb * 0.82f)
            muscle(Offset(cx + w * 0.08f, h * 0.13f), shoulder, limb * 0.82f)
            torso(hip, shoulder)
            segment(hip, Offset(cx + sway, h * 0.81f), limb * 0.98f)
            head(Offset(shoulder.x, shoulder.y - headR * 1.15f))
        }

        MovementPattern.CALF_RAISE -> {
            val lift = lerp(0f, -h * 0.08f, t)
            val toe = Offset(cx + w * 0.06f, h * 0.83f)
            val ankle = Offset(cx, h * 0.77f + lift)
            val hip = Offset(cx, h * 0.48f + lift)
            val shoulder = Offset(cx, h * 0.24f + lift)
            muscle(toe, Offset(cx, h * 0.62f + lift), limb * 1.05f)
            segment(Offset(cx, h * 0.62f + lift), hip, limb * 1.1f)
            torso(hip, shoulder)
            head(Offset(cx, shoulder.y - headR * 1.35f))
        }

        MovementPattern.CARDIO_WALK -> {
            val stride = lerp(-w * 0.12f, w * 0.12f, t)
            val hip = Offset(cx, h * 0.50f)
            val shoulder = Offset(cx + w * 0.02f, h * 0.28f)
            torso(hip, shoulder)
            muscle(hip, Offset(cx + stride, h * 0.83f), limb * 0.98f)
            segment(hip, Offset(cx - stride, h * 0.83f), limb * 0.92f)
            segment(shoulder, Offset(cx - stride * 0.7f, h * 0.48f), limb * 0.78f)
            segment(shoulder, Offset(cx + stride * 0.7f, h * 0.48f), limb * 0.78f)
            head(Offset(shoulder.x, shoulder.y - headR * 1.35f))
        }
    }
}
