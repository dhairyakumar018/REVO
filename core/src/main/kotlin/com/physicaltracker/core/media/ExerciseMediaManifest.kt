package com.physicaltracker.core.media

import kotlinx.serialization.Serializable

@Serializable
enum class MediaAssetStatus(val label: String) {
    BUNDLED_VERIFIED("Verified asset"),
    LOCAL_USER_ATTACHED("User-attached media"),
    TEXT_GUIDE_ONLY("Text guide & anatomy map")
}

@Serializable
enum class MediaQuality(
    val key: String,
    val label: String,
    val resolutionPx: Int,
    val note: String
) {
    STANDARD_180("standard_180", "Standard (180 px)", 180, "Smallest storage footprint for older devices."),
    PLUS_240("plus_240", "Plus (240 px · Recommended)", 240, "Balanced anatomical detail and storage."),
    HD_360("hd_360", "HD (360 px)", 360, "Highest clarity where native 360 px assets exist (never upscaled).");

    companion object {
        fun fromKey(key: String?): MediaQuality =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PLUS_240
    }
}

@Serializable
data class ExerciseMediaEntry(
    val exerciseId: String,
    val assetId: String,
    val format: String,
    val sourceUrl: String,
    val author: String,
    val license: String,
    val attribution: String,
    val bundledLicenseVerified: Boolean,
    val status: MediaAssetStatus
)

@Serializable
data class MediaPackInfo(
    val id: String,
    val title: String,
    val category: String,
    val statusLabel: String,
    val licenseNote: String,
    val downloadedBytes: Long = 0L
)

/**
 * Structured exercise media attribution manifest.
 *
 * Proprietary Gym visual illustrations/animations from openGym are intentionally EXCLUDED because
 * their license does not permit redistribution in independent apps. Exercises without a separately
 * licensed, verified animation honestly report [MediaAssetStatus.TEXT_GUIDE_ONLY] alongside REVO's
 * interactive MIT MuscleMap anatomy highlight and optional user-attached local photo/video.
 */
@Serializable
data class ExerciseMediaManifest(
    val version: Int = 2,
    val entries: List<ExerciseMediaEntry>
) {
    fun entryFor(exerciseId: String): ExerciseMediaEntry? = entries.firstOrNull { it.exerciseId == exerciseId }

    companion object {
        fun defaultManifest(exerciseIds: List<String>): ExerciseMediaManifest = ExerciseMediaManifest(
            version = 2,
            entries = exerciseIds.map { id ->
                ExerciseMediaEntry(
                    exerciseId = id,
                    assetId = "revo-text-$id",
                    format = "vector-anatomy+text",
                    sourceUrl = "https://github.com/dhairyakumar018/REVO",
                    author = "REVO Contributors, openGym (AGPL-3.0), ExerciseDB v1 (MIT), Melih Colpan (MuscleMap MIT)",
                    license = "AGPL-3.0-or-later / MIT",
                    attribution = "Interactive muscle highlights derived from MuscleMap (MIT). Zero proprietary Gym visual media bundled.",
                    bundledLicenseVerified = false,
                    status = MediaAssetStatus.TEXT_GUIDE_ONLY
                )
            }
        )

        fun availablePacks(): List<MediaPackInfo> = listOf(
            MediaPackInfo(
                id = "pack-core-catalogue",
                title = "Exercise Encyclopedia Text & Cues",
                category = "Built-in · MIT + AGPL-3.0",
                statusLabel = "Included offline",
                licenseNote = "Full canonical openGym text catalogue (MIT ExerciseDB v1 + AGPL-3.0 openGym community). Zero download required.",
                downloadedBytes = 0L
            ),
            MediaPackInfo(
                id = "pack-core-anatomy",
                title = "Human Atlas Muscle Highlights",
                category = "Built-in · MIT Vector",
                statusLabel = "Included offline",
                licenseNote = "Derived from MuscleMap by Melih Colpan (MIT License). Zero download required.",
                downloadedBytes = 0L
            ),
            MediaPackInfo(
                id = "pack-licensed-demos",
                title = "Animated Exercise Demonstrations",
                category = "External · Not yet hosted",
                statusLabel = "Local media attachable",
                licenseNote = "openGym's 13,108 Gym visual stills/clips (~199 MB) are strictly excluded for copyright reasons. Attach your own licensed local photo/video on any Exercise Detail screen.",
                downloadedBytes = 0L
            )
        )
    }
}
