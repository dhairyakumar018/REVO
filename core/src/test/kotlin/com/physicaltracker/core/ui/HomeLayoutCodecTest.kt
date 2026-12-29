package com.physicaltracker.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLayoutCodecTest {

    @Test
    fun roundTripsCustomOrderAndModesAndFillsMissingCards() {
        val custom = listOf(
            HomeCardConfig(HomeCardId.STREAKS, HomeCardMode.COLLAPSED),
            HomeCardConfig(HomeCardId.WEEKLY_STEPS, HomeCardMode.HIDE)
        )
        val encoded = HomeLayoutCodec.encode(custom)
        val decoded = HomeLayoutCodec.decode(encoded)
        assertEquals(HomeCardId.entries.size, decoded.size)
        assertEquals(HomeCardId.STREAKS, decoded[0].id)
        assertEquals(HomeCardMode.COLLAPSED, decoded[0].mode)
        assertEquals(HomeCardId.WEEKLY_STEPS, decoded[1].id)
        assertEquals(HomeCardMode.HIDE, decoded[1].mode)
        assertEquals(HomeLayoutCodec.defaultLayout, HomeLayoutCodec.decode("{bad"))
    }
}
