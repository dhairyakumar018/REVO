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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.Exercise

private enum class MovementPattern {
    BENCH_PRESS,
    PUSH_UP,
    OVERHEAD_PRESS,
    LAT_PULL,
    ROW,
    SQUAT,
    HINGE,
    LUNGE,
    CURL,
    LATERAL_RAISE,
    PLANK,
    HANG,
    CALF_RAISE,
    CARDIO_WALK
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

/**
 * Original offline geometric form-guide diagram with a smooth 2-phase animation loop.
 * Uses only original vector geometry — no third-party copyrighted exercise media.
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
                .background(c.surfaceRaised)
                .border(0.75.dp, c.hairline, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(36.dp)) {
                drawPattern(pattern, 0.35f, c.label, c.accentText, c.labelMuted, strokeScale = 0.55f)
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.bg)
            .border(0.75.dp, c.hairline, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (t < 0.5f) "Phase: Start" else "Phase: Finish",
                style = MaterialTheme.typography.labelSmall,
                color = c.accentText
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.surfaceRaised)
                    .clickable(role = Role.Button) { playing = !playing }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "Pause form animation" else "Play form animation",
                        tint = c.label,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(if (playing) "Pause" else "Play", style = MaterialTheme.typography.labelSmall, color = c.label)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .semantics { contentDescription = "Form guide diagram for ${exercise.name}" }
        ) {
            // Subtle floor/reference line
            drawLine(
                color = c.labelMuted.copy(alpha = 0.28f),
                start = Offset(size.width * 0.12f, size.height * 0.86f),
                end = Offset(size.width * 0.88f, size.height * 0.86f),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
            drawPattern(pattern, t, c.label, c.accentText, c.labelMuted, strokeScale = 1f)
        }
    }
}

private fun DrawScope.drawPattern(
    pattern: MovementPattern,
    t: Float,
    bodyColor: Color,
    accent: Color,
    propColor: Color,
    strokeScale: Float
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val limb = (minOf(w, h) * 0.052f * strokeScale).coerceAtLeast(2.2f)
    val headR = (minOf(w, h) * 0.072f).coerceAtLeast(3f)

    fun bone(a: Offset, b: Offset, color: Color = bodyColor) {
        drawLine(color = color, start = a, end = b, strokeWidth = limb, cap = StrokeCap.Round)
    }

    fun joint(p: Offset, color: Color = accent, r: Float = limb * 0.55f) {
        drawCircle(color = color, radius = r, center = p)
    }

    fun bar(p: Offset, halfLen: Float = w * 0.14f) {
        drawLine(accent, Offset(p.x - halfLen, p.y), Offset(p.x + halfLen, p.y), limb * 0.9f, StrokeCap.Round)
        drawCircle(accent, limb * 1.1f, Offset(p.x - halfLen, p.y))
        drawCircle(accent, limb * 1.1f, Offset(p.x + halfLen, p.y))
    }

    fun motionArrow(from: Offset, to: Offset) {
        if (strokeScale < 0.8f) return
        drawLine(accent.copy(alpha = 0.5f), from, to, strokeWidth = 2.5f, cap = StrokeCap.Round)
        drawCircle(accent.copy(alpha = 0.7f), radius = 3.5f, center = to)
    }

    when (pattern) {
        MovementPattern.SQUAT -> {
            val ankle = Offset(cx, h * 0.84f)
            val knee = lerpOffset(Offset(cx + w * 0.03f, h * 0.62f), Offset(cx + w * 0.10f, h * 0.66f), t)
            val hip = lerpOffset(Offset(cx - w * 0.01f, h * 0.44f), Offset(cx - w * 0.12f, h * 0.64f), t)
            val shoulder = lerpOffset(Offset(cx, h * 0.24f), Offset(cx + w * 0.03f, h * 0.42f), t)
            val head = Offset(shoulder.x, shoulder.y - headR * 1.45f)
            bone(ankle, knee)
            bone(knee, hip)
            bone(hip, shoulder)
            drawCircle(bodyColor, headR, head)
            bar(Offset(shoulder.x - w * 0.02f, shoulder.y), w * 0.11f)
            joint(hip)
            motionArrow(Offset(cx - w * 0.24f, h * 0.30f), Offset(cx - w * 0.24f, h * 0.56f))
        }

        MovementPattern.HINGE -> {
            val ankle = Offset(cx, h * 0.84f)
            val knee = lerpOffset(Offset(cx + w * 0.02f, h * 0.62f), Offset(cx - w * 0.02f, h * 0.64f), t)
            val hip = lerpOffset(Offset(cx, h * 0.44f), Offset(cx - w * 0.14f, h * 0.48f), t)
            val shoulder = lerpOffset(Offset(cx + w * 0.01f, h * 0.24f), Offset(cx + w * 0.16f, h * 0.44f), t)
            val head = lerpOffset(Offset(shoulder.x, shoulder.y - headR * 1.4f), Offset(shoulder.x + headR * 1.1f, shoulder.y - headR * 0.7f), t)
            val hand = lerpOffset(Offset(hip.x + w * 0.05f, h * 0.46f), Offset(shoulder.x - w * 0.02f, h * 0.70f), t)
            bone(ankle, knee)
            bone(knee, hip)
            bone(hip, shoulder)
            bone(shoulder, hand)
            drawCircle(bodyColor, headR, head)
            bar(hand, w * 0.10f)
            joint(hip)
        }

        MovementPattern.LUNGE -> {
            val hip = lerpOffset(Offset(cx, h * 0.44f), Offset(cx, h * 0.58f), t)
            val shoulder = Offset(hip.x, hip.y - h * 0.22f)
            val frontKnee = lerpOffset(Offset(cx + w * 0.09f, h * 0.62f), Offset(cx + w * 0.14f, h * 0.64f), t)
            val frontFoot = Offset(cx + w * 0.15f, h * 0.84f)
            val backKnee = lerpOffset(Offset(cx - w * 0.09f, h * 0.64f), Offset(cx - w * 0.08f, h * 0.82f), t)
            val backFoot = Offset(cx - w * 0.18f, h * 0.84f)
            bone(hip, frontKnee); bone(frontKnee, frontFoot)
            bone(hip, backKnee); bone(backKnee, backFoot)
            bone(hip, shoulder)
            drawCircle(bodyColor, headR, Offset(shoulder.x, shoulder.y - headR * 1.4f))
            joint(frontKnee)
        }

        MovementPattern.BENCH_PRESS -> {
            // Bench
            drawRoundRect(propColor.copy(alpha = 0.5f), Offset(cx - w * 0.24f, h * 0.66f), Size(w * 0.48f, limb * 1.1f), androidx.compose.ui.geometry.CornerRadius(6f, 6f))
            drawLine(propColor.copy(alpha = 0.5f), Offset(cx - w * 0.18f, h * 0.66f), Offset(cx - w * 0.18f, h * 0.84f), limb * 0.9f)
            drawLine(propColor.copy(alpha = 0.5f), Offset(cx + w * 0.18f, h * 0.66f), Offset(cx + w * 0.18f, h * 0.84f), limb * 0.9f)
            val head = Offset(cx - w * 0.19f, h * 0.56f)
            val shoulder = Offset(cx - w * 0.10f, h * 0.60f)
            val hip = Offset(cx + w * 0.12f, h * 0.60f)
            val foot = Offset(cx + w * 0.24f, h * 0.84f)
            val hand = lerpOffset(Offset(shoulder.x, h * 0.46f), Offset(shoulder.x, h * 0.20f), t)
            bone(shoulder, hip); bone(hip, Offset(cx + w * 0.22f, h * 0.62f)); bone(Offset(cx + w * 0.22f, h * 0.62f), foot)
            bone(shoulder, hand)
            drawCircle(bodyColor, headR, head)
            bar(hand, w * 0.12f)
            motionArrow(Offset(cx - w * 0.28f, h * 0.48f), Offset(cx - w * 0.28f, h * 0.22f))
        }

        MovementPattern.PUSH_UP -> {
            val ankle = Offset(cx - w * 0.26f, h * 0.82f)
            val shoulder = lerpOffset(Offset(cx + w * 0.18f, h * 0.54f), Offset(cx + w * 0.18f, h * 0.72f), t)
            val hip = lerpOffset(Offset(cx - w * 0.04f, h * 0.68f), Offset(cx - w * 0.04f, h * 0.76f), t)
            val hand = Offset(cx + w * 0.18f, h * 0.84f)
            bone(ankle, hip); bone(hip, shoulder); bone(shoulder, hand)
            drawCircle(bodyColor, headR, Offset(shoulder.x + headR * 1.3f, shoulder.y - headR * 0.3f))
            joint(shoulder)
        }

        MovementPattern.OVERHEAD_PRESS -> {
            val foot = Offset(cx, h * 0.84f)
            val hip = Offset(cx, h * 0.56f)
            val shoulder = Offset(cx, h * 0.34f)
            val hand = lerpOffset(Offset(cx + w * 0.02f, h * 0.30f), Offset(cx, h * 0.10f), t)
            bone(foot, hip); bone(hip, shoulder); bone(shoulder, hand)
            drawCircle(bodyColor, headR, Offset(cx, h * 0.22f))
            bar(hand, w * 0.12f)
            motionArrow(Offset(cx + w * 0.24f, h * 0.32f), Offset(cx + w * 0.24f, h * 0.12f))
        }

        MovementPattern.LAT_PULL -> {
            // Overhead bar frame
            drawLine(propColor.copy(alpha = 0.5f), Offset(cx - w * 0.20f, h * 0.10f), Offset(cx + w * 0.20f, h * 0.10f), limb * 0.7f)
            val hand = lerpOffset(Offset(cx, h * 0.16f), Offset(cx, h * 0.42f), t)
            drawLine(propColor.copy(alpha = 0.6f), Offset(cx, h * 0.10f), hand, 2.5f)
            val hip = Offset(cx, h * 0.68f)
            val shoulder = Offset(cx, h * 0.46f)
            bone(hip, shoulder); bone(shoulder, hand)
            bone(hip, Offset(cx + w * 0.10f, h * 0.72f)); bone(Offset(cx + w * 0.10f, h * 0.72f), Offset(cx + w * 0.12f, h * 0.84f))
            drawCircle(bodyColor, headR, Offset(cx, h * 0.35f))
            bar(hand, w * 0.14f)
        }

        MovementPattern.ROW -> {
            val foot = Offset(cx - w * 0.06f, h * 0.84f)
            val hip = Offset(cx - w * 0.08f, h * 0.50f)
            val shoulder = Offset(cx + w * 0.12f, h * 0.36f)
            val elbow = lerpOffset(Offset(shoulder.x + w * 0.02f, h * 0.56f), Offset(shoulder.x - w * 0.04f, h * 0.36f), t)
            val hand = lerpOffset(Offset(shoulder.x + w * 0.03f, h * 0.70f), Offset(cx + w * 0.04f, h * 0.48f), t)
            bone(foot, hip); bone(hip, shoulder); bone(shoulder, elbow); bone(elbow, hand)
            drawCircle(bodyColor, headR, Offset(shoulder.x + headR * 1.2f, shoulder.y - headR * 0.6f))
            bar(hand, w * 0.09f)
            joint(elbow)
        }

        MovementPattern.CURL -> {
            val foot = Offset(cx, h * 0.84f)
            val hip = Offset(cx, h * 0.54f)
            val shoulder = Offset(cx, h * 0.30f)
            val elbow = Offset(cx + w * 0.02f, h * 0.48f)
            val hand = lerpOffset(Offset(elbow.x + w * 0.01f, h * 0.66f), Offset(elbow.x + w * 0.07f, h * 0.34f), t)
            bone(foot, hip); bone(hip, shoulder); bone(shoulder, elbow); bone(elbow, hand)
            drawCircle(bodyColor, headR, Offset(cx, h * 0.19f))
            drawCircle(accent, limb * 0.95f, hand)
            joint(elbow)
        }

        MovementPattern.LATERAL_RAISE -> {
            val footL = Offset(cx - w * 0.06f, h * 0.84f)
            val footR = Offset(cx + w * 0.06f, h * 0.84f)
            val hip = Offset(cx, h * 0.54f)
            val shoulderL = Offset(cx - w * 0.07f, h * 0.30f)
            val shoulderR = Offset(cx + w * 0.07f, h * 0.30f)
            val handL = lerpOffset(Offset(cx - w * 0.10f, h * 0.56f), Offset(cx - w * 0.28f, h * 0.32f), t)
            val handR = lerpOffset(Offset(cx + w * 0.10f, h * 0.56f), Offset(cx + w * 0.28f, h * 0.32f), t)
            bone(footL, hip); bone(footR, hip); bone(hip, Offset(cx, h * 0.30f))
            bone(shoulderL, shoulderR); bone(shoulderL, handL); bone(shoulderR, handR)
            drawCircle(bodyColor, headR, Offset(cx, h * 0.18f))
            drawCircle(accent, limb * 0.85f, handL); drawCircle(accent, limb * 0.85f, handR)
        }

        MovementPattern.PLANK -> {
            val ankle = Offset(cx - w * 0.26f, h * 0.78f)
            val hip = Offset(cx, h * 0.68f)
            val shoulder = Offset(cx + w * 0.20f, h * 0.64f)
            val elbow = Offset(cx + w * 0.20f, h * 0.80f)
            val hand = Offset(cx + w * 0.28f, h * 0.80f)
            bone(ankle, hip); bone(hip, shoulder); bone(shoulder, elbow); bone(elbow, hand)
            drawCircle(bodyColor, headR, Offset(shoulder.x + headR * 1.2f, shoulder.y - headR * 0.2f))
            val pulse = lerp(0.4f, 1f, t)
            joint(hip, accent.copy(alpha = pulse), limb * 0.9f)
        }

        MovementPattern.HANG -> {
            drawLine(propColor.copy(alpha = 0.65f), Offset(cx - w * 0.22f, h * 0.14f), Offset(cx + w * 0.22f, h * 0.14f), limb * 0.9f, StrokeCap.Round)
            val sway = lerp(-w * 0.02f, w * 0.02f, t)
            val handL = Offset(cx - w * 0.08f, h * 0.14f)
            val handR = Offset(cx + w * 0.08f, h * 0.14f)
            val shoulder = Offset(cx + sway, h * 0.34f)
            val hip = Offset(cx + sway, h * 0.56f)
            bone(handL, shoulder); bone(handR, shoulder); bone(shoulder, hip); bone(hip, Offset(cx + sway, h * 0.82f))
            drawCircle(bodyColor, headR, Offset(shoulder.x, shoulder.y - headR * 1.1f))
        }

        MovementPattern.CALF_RAISE -> {
            val lift = lerp(0f, -h * 0.08f, t)
            val toe = Offset(cx + w * 0.06f, h * 0.84f)
            val ankle = Offset(cx, h * 0.78f + lift)
            val hip = Offset(cx, h * 0.48f + lift)
            val shoulder = Offset(cx, h * 0.24f + lift)
            bone(toe, ankle); bone(ankle, hip); bone(hip, shoulder)
            drawCircle(bodyColor, headR, Offset(cx, shoulder.y - headR * 1.4f))
            joint(ankle)
        }

        MovementPattern.CARDIO_WALK -> {
            val stride = lerp(-w * 0.12f, w * 0.12f, t)
            val hip = Offset(cx, h * 0.50f)
            val shoulder = Offset(cx + w * 0.02f, h * 0.28f)
            bone(hip, shoulder)
            bone(hip, Offset(cx + stride, h * 0.84f))
            bone(hip, Offset(cx - stride, h * 0.84f))
            bone(shoulder, Offset(cx - stride * 0.7f, h * 0.48f))
            bone(shoulder, Offset(cx + stride * 0.7f, h * 0.48f))
            drawCircle(bodyColor, headR, Offset(shoulder.x, shoulder.y - headR * 1.4f))
        }
    }
}
