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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.physicaltracker.app.R
import com.physicaltracker.app.ui.theme.TrackerTheme
import kotlinx.coroutines.delay

/**
 * Lightweight, skippable Compose app-open reveal animation.
 * Unfolds the triple heart rings and glides the app wordmark in before dissolving to Today.
 */
@Composable
fun AppLaunchSplash(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val c = TrackerTheme.colors
    var started by remember { mutableStateOf(false) }

    val ringProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "splashRings"
    )
    val wordAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "splashWordAlpha"
    )
    val wordScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.94f,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "splashWordScale"
    )

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        started = true
        delay(920L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bg)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFinished
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ActivityHeartRings(
                    stepsProgress = ringProgress,
                    activeTimeProgress = (ringProgress * 0.92f).coerceIn(0f, 1f),
                    caloriesProgress = (ringProgress * 0.84f).coerceIn(0f, 1f),
                    size = 148.dp,
                    description = "App opening animation"
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    ),
                    color = c.label,
                    modifier = Modifier
                        .alpha(wordAlpha)
                        .scale(wordScale)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Move & lift · offline-first",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.labelMuted,
                    modifier = Modifier
                        .alpha(wordAlpha)
                        .offset(y = ((1f - wordAlpha) * 8f).dp)
                )
            }
        }
    }
}
