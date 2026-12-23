package com.lcstore.app.data.download

import com.lcstore.app.domain.repository.DownloadRepository

/** Platform download implementation before data-layer history recording is applied. */
internal interface PlatformDownloadDataSource : DownloadRepository
