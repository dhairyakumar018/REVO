package com.physicaltracker.core.ui

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class HomeCardId(val title: String) {
    ACTIVITY_RINGS("Daily movement"),
    HUMAN_OVERVIEW("Human muscle overview"),
    TODAYS_SESSION("Today's training"),
    HEALTH_SNAPSHOT("Health snapshot"),
    WEEKLY_STEPS("Weekly movement"),
    STREAKS("Streaks")
}

@Serializable
enum class HomeCardMode(val label: String) {
    SHOW("Show"),
    COLLAPSED("Collapsed"),
    HIDE("Hide")
}

@Serializable
data class HomeCardConfig(
    val id: HomeCardId,
    val mode: HomeCardMode = HomeCardMode.SHOW
)

object HomeLayoutCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val defaultLayout: List<HomeCardConfig> = listOf(
        HomeCardConfig(HomeCardId.HUMAN_OVERVIEW, HomeCardMode.SHOW),
        HomeCardConfig(HomeCardId.ACTIVITY_RINGS, HomeCardMode.SHOW),
        HomeCardConfig(HomeCardId.TODAYS_SESSION, HomeCardMode.SHOW),
        HomeCardConfig(HomeCardId.HEALTH_SNAPSHOT, HomeCardMode.SHOW),
        HomeCardConfig(HomeCardId.WEEKLY_STEPS, HomeCardMode.SHOW),
        HomeCardConfig(HomeCardId.STREAKS, HomeCardMode.SHOW)
    )

    fun encode(items: List<HomeCardConfig>): String = json.encodeToString(items)

    fun decode(raw: String): List<HomeCardConfig> {
        if (raw.isBlank()) return defaultLayout
        val parsed = runCatching { json.decodeFromString<List<HomeCardConfig>>(raw) }.getOrNull()
            ?: return defaultLayout
        val seen = parsed.map { it.id }.toSet()
        val missing = defaultLayout.filterNot { seen.contains(it.id) }
        return (parsed.distinctBy { it.id } + missing)
    }
}
