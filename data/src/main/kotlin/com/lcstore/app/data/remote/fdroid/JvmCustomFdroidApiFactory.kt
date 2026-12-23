package com.lcstore.app.data.remote.fdroid

import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.repository.CustomFdroidRepository
import io.ktor.client.HttpClient
import java.io.File
import java.security.MessageDigest

internal class JvmCustomFdroidApiFactory(private val client: HttpClient, private val cacheRoot: File) : CustomFdroidApiFactory {
    override fun create(repository: CustomFdroidRepository): CustomFdroidApi {
        val config = FdroidApiConfig(
            repoBase = repository.url,
            source = AppSource.FDROID_CUSTOM,
            indexedSearch = true,
            repositoryId = customFdroidRepositoryId(repository),
        )
        val storageKey = MessageDigest.getInstance("SHA-256").digest((repository.url + '#' + repository.fingerprint).encodeToByteArray()).toHexString()
        val cache = JvmFdroidIndexCache(File(cacheRoot, storageKey), client, config, signingFingerprint = repository.fingerprint)
        return CustomFdroidApi(FdroidApi(client, config, cache), cache::sync)
    }
}
