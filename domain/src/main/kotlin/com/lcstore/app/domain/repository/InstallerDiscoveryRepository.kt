package com.lcstore.app.domain.repository

import com.lcstore.app.domain.model.installer.InstallerCandidate

interface InstallerDiscoveryRepository {
    suspend fun listCandidates(): List<InstallerCandidate>
}
