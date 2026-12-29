package com.physicaltracker.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.ui.theme.TrackerTheme
import kotlinx.coroutines.delay

/**
 * Minimal REVO Human splash transition (`revo.` on deep navy `#10151D`).
 * Skippable on tap and skips animation immediately when reduced motion is enabled.
 */
@Composable
fun AppLaunchSplash(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val reducedMotion = TrackerTheme.reducedMotion
    var started by remember { mutableStateOf(false) }

    val wordAlpha by animateFloatAsState(
        targetValue = if (started || reducedMotion) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 280, easing = FastOutSlowInEasing),
        label = "revoSplashAlpha"
    )

    LaunchedEffect(visible, reducedMotion) {
        if (!visible) return@LaunchedEffect
        started = true
        delay(if (reducedMotion) 120L else 480L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = if (reducedMotion) 0 else 200))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF10151D))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFinished
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .alpha(wordAlpha)
                    .offset(y = ((1f - wordAlpha) * 6f).dp)
            ) {
                RevoWordmark(fontSize = 46.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Understand your body.",
                    style = MaterialTheme.typography.bodyMedium.copy(letterSpacing = 0.4.sp),
                    color = Color(0xFF8794A5)
                )
            }
        }
    }
}
