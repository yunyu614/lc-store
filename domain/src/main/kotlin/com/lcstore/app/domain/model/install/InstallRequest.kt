package com.lcstore.app.domain.model.install

import com.lcstore.app.domain.model.market.AppSource

data class InstallRequest(
    val id: String,
    val packageName: String,
    val displayName: String,
    val versionName: String,
    val versionCode: Long,
    val artifacts: List<InstallArtifact>,
    val saveToDownloads: Boolean = true,
    val sourceSavedPackageId: String? = null,
    val icon: String = "",
    val marketSource: AppSource? = null,
    /** Snapshot at task creation: enabled only for an upgrade of an already installed app. */
    val deleteAfterUpdate: Boolean = false,
)
