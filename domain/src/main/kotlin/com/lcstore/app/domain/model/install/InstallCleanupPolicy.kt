package com.lcstore.app.domain.model.install

/** Controls automatic APK cleanup after installation is confirmed on the device. */
object InstallCleanupPolicy {
    /**
     * When auto-delete is enabled and the task was started with installAfterDownload,
     * delete the staged/saved APK after installation is confirmed — for fresh installs,
     * reinstalls, and upgrades alike.
     */
    fun deleteAfterUpdate(
        enabled: Boolean,
        installAfterDownload: Boolean,
        installedVersionCode: Long?,
        targetVersionCode: Long,
    ): Boolean = enabled && installAfterDownload

    /** Package broadcasts alone do not prove that this task's target version was installed. */
    fun installationConfirmed(targetVersionCode: Long, installedVersionCode: Long?): Boolean =
        installedVersionCode != null && installedVersionCode > 0L &&
            (targetVersionCode <= 0L || installedVersionCode >= targetVersionCode)
}
