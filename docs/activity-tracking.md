# Activity tracking

Skip onboarding integrations. In Settings → Activity Tracking allow physical activity on Android 10 or later. Enter optional calibration and goals. Unsupported step sensors leave manual timing and outdoor GPS available. No continuous accelerometer fallback is enabled. It would require device-specific validation and ongoing sampling. Google Play services transitions are outside the offline FOSS build. Cycling is explicitly selected.

Deferred WorkManager snapshots cannot reconstruct missing intervals. For screen-off observation start live tracking while visible. Android may stop the service after process death, reboot or battery restrictions. Check its status after returning. A notification accompanies foreground recording. Stop live observation when finished.

Record activity from Today. Choose GPS only for outdoor sessions. Pause, resume and finish to save or cancel to discard. Interrupted sessions reopen paused at the last checkpoint. Allow up to roughly ten seconds of unsaved activity. Inspect the daily timeline and Insights. Saving an exercise does not require Health Connect.
