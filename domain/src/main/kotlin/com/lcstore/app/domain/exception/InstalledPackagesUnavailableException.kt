package com.lcstore.app.domain.exception

class InstalledPackagesUnavailableException(
    message: String = "Installed packages unavailable; app list permission required",
) : RuntimeException(message)
