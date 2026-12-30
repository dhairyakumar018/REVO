package com.physicaltracker.app

import com.physicaltracker.core.motion.*
import com.physicaltracker.app.motion.*
import com.physicaltracker.app.data.MotionRow
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class MotionTest {
    @Test fun cadenceNeedsSustainedEvidence() {
        val engine = Cadence()
        repeat(4) { assertNull(engine.sample(10000L+it*1000,1)) }
        assertEquals(Mode.WALK,engine.sample(14000,1)?.mode)
        assertNull(engine.sample(14000,1))
        assertNull(engine.sample(30000,1))
        repeat(10) { assertNull(engine.sample(31000L+it*1000,2,true)) }
        assertNull(engine.sample(42000,0))
        val run = (0..10).map { engine.sample(50000L+it*350,1) }.last()
        assertEquals(Mode.RUN,run?.mode)
    }

    @Test fun gpsRejectsNoiseAndTravel() {
        val a = Fix(10000,0.0,0.0,4f)
        val b = Fix(20000,0.0,0.0001,4f)
        assertEquals(11.12,Motion.segment(a,b,Mode.WALK)!!,0.02)
        for (bad in listOf(b.copy(accuracy=50f),b.copy(lon=0.0),b.copy(lon=0.1),b.copy(time=60000)))
            assertNull(Motion.segment(a,bad,Mode.WALK))
    }

    @Test fun activeEnergyExcludesRestAndDuplicates() {
        val walk = Span("auto",10000,3610000,Mode.WALK)
        val gym = walk.copy(id="gym",mode=Mode.GYM,source="Local workout")
        assertNull(Motion.energy(listOf(walk),0f))
        assertEquals(183.75,Motion.energy(listOf(walk,walk,gym),70f)!!,0.001)
    }

    @Test fun midnightAndStationaryGps() {
        val t = Instant.parse("2026-12-30T00:00:00Z").toEpochMilli()
        val row = MotionRow("test","record","WALK",t-5000,t+5000,10,0.0,"done")
        assertTrue(row.movement().isEmpty())
        val days = motionDays(listOf(row.copy(meters=null)),emptyList(),ZoneOffset.UTC)
        assertEquals(2,days.size)
        assertTrue(days.values.all { it.single().duration==5000L && it.single().steps==null })
    }
}
