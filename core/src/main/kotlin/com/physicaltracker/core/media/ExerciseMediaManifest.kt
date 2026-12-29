package com.physicaltracker.core.media

import kotlinx.serialization.Serializable

@Serializable
enum class MediaAssetStatus(val label: String) {
    BUNDLED_VERIFIED("Verified asset"),
    LOCAL_USER_ATTACHED("User-attached media"),
    TEXT_GUIDE_ONLY("Text guide & anatomy map")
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
    val version: Int = 1,
    val entries: List<ExerciseMediaEntry>
) {
    fun entryFor(exerciseId: String): ExerciseMediaEntry? = entries.firstOrNull { it.exerciseId == exerciseId }

    companion object {
        fun defaultManifest(exerciseIds: List<String>): ExerciseMediaManifest = ExerciseMediaManifest(
            version = 1,
            entries = exerciseIds.map { id ->
                ExerciseMediaEntry(
                    exerciseId = id,
                    assetId = "revo-text-$id",
                    format = "vector-anatomy+text",
                    sourceUrl = "https://github.com/dhairyakumar018/REVO",
                    author = "REVO Contributors & Melih Colpan (MuscleMap MIT anatomy)",
                    license = "AGPL-3.0-or-later / MIT (MuscleMap geometry)",
                    attribution = "Interactive muscle highlights derived from MuscleMap (MIT). No proprietary Gym visual media bundled.",
                    bundledLicenseVerified = false,
                    status = MediaAssetStatus.TEXT_GUIDE_ONLY
                )
            }
        )

        fun availablePacks(): List<MediaPackInfo> = listOf(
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
                statusLabel = "Bring your own local media",
                licenseNote = "REVO excludes copyrighted Gym visual animations. Attach your own licensed photo/video on any Exercise Detail screen.",
                downloadedBytes = 0L
            )
        )
    }
}
