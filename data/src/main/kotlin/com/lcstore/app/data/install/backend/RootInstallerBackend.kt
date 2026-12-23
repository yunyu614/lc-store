package com.lcstore.app.data.install.backend

import com.lcstore.app.data.install.backend.root.RootBinderBridge
import com.lcstore.app.domain.model.installer.InstallerMode

internal class RootInstallerBackend(
    private val factory: PrivilegedPackageInstallerFactory,
    private val rootBridge: RootBinderBridge,
) : InstallerBackend {
    override val mode: InstallerMode = InstallerMode.ROOT

    override suspend fun open(): PackageInstallerAccess {
        val bridge = rootBridge.open()
        return try {
            factory.create(
                wrapBinder = bridge::wrap,
                callerPackageName = XIAOMI_MARKET_PACKAGE_NAME,
                closeAction = bridge::close,
            )
        } catch (error: Throwable) {
            bridge.close()
            throw error
        }
    }
}
