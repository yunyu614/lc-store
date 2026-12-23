package com.lcstore.app.data.repository

import com.lcstore.app.data.install.platform.SavedPackageInstallLauncher
import com.lcstore.app.data.install.storage.MediaStorePackageStore
import com.lcstore.app.domain.model.installer.SavedPackage
import com.lcstore.app.domain.repository.SavedPackageRepository

internal class SavedPackageRepositoryImpl(
    private val store: MediaStorePackageStore,
    private val installLauncher: SavedPackageInstallLauncher,
) : SavedPackageRepository {
    override suspend fun list(): List<SavedPackage> = store.list()

    override suspend fun install(id: String) {
        installLauncher.installSavedPackage(id)
    }

    override suspend fun delete(id: String) = store.delete(id)
}
