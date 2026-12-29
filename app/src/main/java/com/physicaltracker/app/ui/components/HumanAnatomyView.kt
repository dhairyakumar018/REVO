package com.physicaltracker.app.ui.components

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.physicaltracker.app.ui.theme.TrackerTheme
import com.physicaltracker.core.gym.MuscleRegion

private class ParsedAtlasPart(
    val key: String,
    val isInert: Boolean,
    val paths: List<Path>,
    val bounds: List<RectF>
)

private fun parseAtlas(isFront: Boolean): List<ParsedAtlasPart> {
    val source = if (isFront) MuscleAtlasPaths.frontPaths else MuscleAtlasPaths.backPaths
    return source.map { (key, dList) ->
        val parsed = dList.mapNotNull { d ->
            runCatching { PathParser().parsePathString(d).toPath() }.getOrNull()
        }
        val rects = parsed.map { p ->
            val r = RectF()
            p.asAndroidPath().computeBounds(r, true)
            r
        }
        ParsedAtlasPart(
            key = key,
            isInert = key in MuscleAtlasPaths.inertParts,
            paths = parsed,
            bounds = rects
        )
    }
}

/**
 * Interactive anatomical front or back human muscle map powered by MIT-licensed MuscleMap geometry
 * (Copyright (c) 2026 Melih Colpan; see NOTICE.md).
 *
 * Highlights reflect logged training distribution only — never claimed as physiological recovery,
 * soreness, or medical readiness.
 */
@Composable
fun HumanAnatomyView(
    isFront: Boolean,
    intensityByKey: Map<String, Float>,
    selectedRegion: MuscleRegion? = null,
    onSelectRegion: ((MuscleRegion) -> Unit)? = null,
    modifier: Modifier = Modifier,
    contentDescriptionText: String = if (isFront) "Front human anatomy map" else "Back human anatomy map"
) {
    val c = TrackerTheme.colors
    val parts = remember(isFront) { parseAtlas(isFront) }
    val vbX = if (isFront) MuscleAtlasPaths.FRONT_VB_X else MuscleAtlasPaths.BACK_VB_X
    val vbY = if (isFront) MuscleAtlasPaths.FRONT_VB_Y else MuscleAtlasPaths.BACK_VB_Y
    val vbW = if (isFront) MuscleAtlasPaths.FRONT_VB_W else MuscleAtlasPaths.BACK_VB_W
    val vbH = if (isFront) MuscleAtlasPaths.FRONT_VB_H else MuscleAtlasPaths.BACK_VB_H
    val selectedKeys = remember(selectedRegion) { selectedRegion?.atlasKeys?.toSet().orEmpty() }

    val basePointer = if (onSelectRegion != null) {
        Modifier.pointerInput(isFront, parts) {
            detectTapGestures { tap: Offset ->
                val scale = minOf(size.width / vbW, size.height / vbH)
                val offsetX = (size.width - vbW * scale) / 2f
                val offsetY = (size.height - vbH * scale) / 2f
                val vx = (tap.x - offsetX) / scale + vbX
                val vy = (tap.y - offsetY) / scale + vbY
                val hit = parts.firstOrNull { part ->
                    !part.isInert && part.bounds.any { it.contains(vx, vy) }
                }
                val region = hit?.let { MuscleRegion.forAtlasKey(it.key, isFront) }
                if (region != null) onSelectRegion(region)
            }
        }
    } else Modifier

    Canvas(
        modifier = modifier
            .aspectRatio(vbW / vbH)
            .then(basePointer)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val scale = minOf(size.width / vbW, size.height / vbH)
        val dx = (size.width - vbW * scale) / 2f - vbX * scale
        val dy = (size.height - vbH * scale) / 2f - vbY * scale
        val strokePx = 4f

        withTransform({
            translate(left = dx, top = dy)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            parts.forEach { part ->
                val isSelected = part.key in selectedKeys
                val intensity = (intensityByKey[part.key] ?: 0f).coerceIn(0f, 1f)
                val fillColor: Color = when {
                    part.isInert -> c.anatomyBody
                    isSelected -> c.accent
                    intensity > 0f -> lerp(c.anatomyMuscleBase, c.accent, (0.28f + intensity * 0.72f).coerceIn(0f, 1f))
                    else -> c.anatomyMuscleBase
                }
                part.paths.forEach { path ->
                    drawPath(path = path, color = fillColor)
                    drawPath(
                        path = path,
                        color = if (isSelected) c.label else c.anatomyOutline,
                        style = Stroke(width = if (isSelected) strokePx * 1.4f else strokePx)
                    )
                }
            }
        }
    }
}
