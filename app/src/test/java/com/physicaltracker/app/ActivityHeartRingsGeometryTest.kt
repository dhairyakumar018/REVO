package com.physicaltracker.app

import com.physicaltracker.app.ui.components.HeartRingGeometry
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityHeartRingsGeometryTest {

    @Test
    fun threeNestedHeartsHaveZeroOverlapAcrossDensities() {
        listOf(180f, 360f, 540f, 784f).forEach { px ->
            val (strokeWidth, rings) = HeartRingGeometry.buildThreeRings(px, segments = 140)
            val d01 = HeartRingGeometry.minCenterDistance(rings[0], rings[1])
            val d12 = HeartRingGeometry.minCenterDistance(rings[1], rings[2])
            assertTrue(
                "Outer/middle hearts overlap at size=$px: minDist=$d01 stroke=$strokeWidth",
                d01 > strokeWidth * 1.40f
            )
            assertTrue(
                "Middle/inner hearts overlap at size=$px: minDist=$d12 stroke=$strokeWidth",
                d12 > strokeWidth * 1.40f
            )
        }
    }
}
