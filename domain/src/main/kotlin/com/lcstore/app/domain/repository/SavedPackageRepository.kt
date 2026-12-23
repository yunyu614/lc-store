package com.lcstore.app.domain.repository

import com.lcstore.app.domain.model.installer.SavedPackage

/** Locally saved APK files. */
interface SavedPackageRepository {
    suspend fun list(): List<SavedPackage>
    suspend fun install(id: String)
    suspend fun delete(id: String)
}
