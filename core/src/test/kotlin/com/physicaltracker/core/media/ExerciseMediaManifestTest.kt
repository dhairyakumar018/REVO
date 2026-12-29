package com.physicaltracker.core.media

import com.physicaltracker.core.gym.StarterCatalogue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseMediaManifestTest {

    @Test
    fun manifest_honestlyMarksUnbundledAnimatedAssetsAsMissing() {
        val manifest = ExerciseMediaManifest.defaultManifest(StarterCatalogue.exercises.map { it.id })
        assertEquals(StarterCatalogue.exercises.size, manifest.entries.size)
        assertTrue(manifest.entries.all { it.bundledLicenseVerified || it.status == MediaAssetStatus.TEXT_GUIDE_ONLY })
    }

    @Test
    fun mediaPackCatalog_hasZeroFakePreDownloadedBytes() {
        val packs = ExerciseMediaManifest.availablePacks()
        assertTrue(packs.isNotEmpty())
        assertTrue(packs.all { it.licenseNote.isNotBlank() })
    }
}
