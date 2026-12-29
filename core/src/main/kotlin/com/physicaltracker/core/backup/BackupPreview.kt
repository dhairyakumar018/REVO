package com.physicaltracker.core.backup

sealed interface RestorePreview {
    data class JsonBackup(
        val workouts: Int,
        val bodyweight: Int,
        val routines: Int,
        val customExercises: Int,
        val stepDays: Int,
        val hourlySlots: Int,
        val adjustments: Int,
        val droppedRows: Int,
        val decoded: DecodeResult
    ) : RestorePreview

    data class StepsCsv(
        val stepDays: Int,
        val failedRows: Int,
        val decoded: StepCsvImportResult
    ) : RestorePreview
}

object BackupPreview {
    fun inspect(rawText: String): RestorePreview {
        val trimmed = rawText.trimStart()
        return if (trimmed.startsWith("{")) {
            val res = JsonBackupCodec.decodeAndSanitize(trimmed)
            val s = res.snapshot
            RestorePreview.JsonBackup(
                workouts = s.gym.workouts.size,
                bodyweight = s.gym.bodyweight.size,
                routines = s.gym.routines.size,
                customExercises = s.gym.customExercises.size,
                stepDays = s.steps.days.size,
                hourlySlots = s.steps.slots.size,
                adjustments = s.steps.adjustments.size,
                droppedRows = res.droppedRows,
                decoded = res
            )
        } else {
            val res = CsvCodec.importStepsCsv(rawText)
            RestorePreview.StepsCsv(
                stepDays = res.days.size,
                failedRows = res.failedRows,
                decoded = res
            )
        }
    }
}
