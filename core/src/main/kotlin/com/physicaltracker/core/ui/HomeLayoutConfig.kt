package com.physicaltracker.core.ui

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class HomeCardId(val title: String) {
    ACTIVITY_RINGS("Daily activity"),
    WEEKLY_STEPS("Weekly steps"),
    TODAYS_SESSION("Today's session"),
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

    val defaultLayout: List<HomeCardConfig> = HomeCardId.entries.map { HomeCardConfig(it, HomeCardMode.SHOW) }

    fun encode(items: List<HomeCardConfig>): String = json.encodeToString(items)

    fun decode(raw: String): List<HomeCardConfig> {
        if (raw.isBlank()) return defaultLayout
        val parsed = runCatching { json.decodeFromString<List<HomeCardConfig>>(raw) }.getOrNull()
            ?: return defaultLayout
        val seen = parsed.map { it.id }.toSet()
        val missing = HomeCardId.entries.filterNot { seen.contains(it) }.map { HomeCardConfig(it, HomeCardMode.SHOW) }
        return (parsed.distinctBy { it.id } + missing)
    }
}
