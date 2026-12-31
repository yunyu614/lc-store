package com.lcstore.app.data.install

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.lcstore.app.data.install.network.ArtifactSourceReader
import com.lcstore.app.data.install.storage.ArtifactStagingStore
import com.lcstore.app.data.install.storage.addStagingBytes
import com.lcstore.app.domain.model.install.InstallFailureCode
import com.lcstore.app.domain.model.install.InstallRequest
import com.lcstore.app.domain.model.install.InstallSource
import com.lcstore.app.domain.model.market.AppSource
import java.io.File
import java.security.MessageDigest

/** 把请求的全部远端 artifact 断点续传暂存到本地，返回与 artifacts 对齐的暂存文件（本地源为 null）。 */
internal class PackageStagingDownloader(
    private val context: Context,
    private val sourceReader: ArtifactSourceReader,
    private val staging: ArtifactStagingStore,
) {
    suspend fun stage(
        request: InstallRequest,
        onProgress: suspend (completed: Long, total: Long) -> Unit,
        onFinalizing: suspend () -> Unit,
    ): List<File?> {
        val googleArtifacts = request.artifacts.filter { it.source is InstallSource.GooglePlay }
        if (googleArtifacts.isNotEmpty()) {
            val sources = googleArtifacts.map { it.source as InstallSource.GooglePlay }
            val valid = googleArtifacts.size == request.artifacts.size &&
                request.artifacts.firstOrNull()?.name == "base.apk" &&
                sources.firstOrNull()?.splitKey == "" &&
                sources.count { it.splitKey.isEmpty() } == 1 &&
                sources.map { it.splitKey }.toSet().size == sources.size &&
                sources.all { it.packageName == request.packageName && it.versionCode == request.versionCode && it.offerType > 0 } &&
                sources.drop(1).all { it.splitKey.startsWith("split:") }
            if (!valid) throw InstallPipelineException(InstallFailureCode.INTEGRITY, "Invalid Google Play install request")
        }
        val remoteBytes = request.artifacts.filter { it.source !is InstallSource.Local }
            .fold(0L) { total, artifact -> addStagingBytes(total, artifact.size) }
        // 增量合成期间旧产物可能与新文件共存，故只抵扣普通远端下载。
        val remoteArtifacts = request.artifacts.mapIndexedNotNull { index, artifact ->
            if (artifact.source is InstallSource.Remote) Triple(index, artifact.name, artifact.size) else null
        }
        // 本地源和未知大小沿用既有预检行为；保存副本按已知远端大小保守预留。
        staging.ensureSpaceFor(
            request.id,
            remoteBytes,
            remoteArtifacts,
            reserveSavedCopy = request.saveToDownloads && request.sourceSavedPackageId == null,
        )
        // 分母按 artifact 维护而非一次算死：增量降级为全量时对应项会从补丁大小切到整包大小
        val totals = LongArray(request.artifacts.size) { request.artifacts[it].transferSize }
        val transferred = LongArray(request.artifacts.size)
        var lastProgressMarker = -1L
        var lastReport = 0L
        val staged = request.artifacts.mapIndexed { index, artifact ->
            if (artifact.source is InstallSource.Local) return@mapIndexed null
            val target = staging.artifactFile(request.id, index, artifact.name)
            sourceReader.stage(request, artifact, target, staging.patchFile(request.id, index)) { bytes, artifactTotal ->
                transferred[index] = bytes
                totals[index] = artifactTotal
                val completed = transferred.sum()
                val total = if (totals.all { it > 0L }) totals.sum() else -1L
                val marker = if (total > 0L) {
                    (completed.coerceAtMost(total) * 100L) / total
                } else {
                    completed / PROGRESS_STEP_BYTES
                }
                val now = android.os.SystemClock.elapsedRealtime()
                if (marker != lastProgressMarker || now - lastReport >= 250L) {
                    lastProgressMarker = marker
                    lastReport = now
                    onProgress(completed, total)
                }
            }
            target
        }
        // 传输已结束：校验与调用方的落位阶段不再有下载进度，单独上报收尾态
        onFinalizing()
        verifyBaseApk(request, staged)
        return staged
    }

    private fun verifyBaseApk(request: InstallRequest, staged: List<File?>) {
        val baseIndex = request.artifacts.indexOfFirst { it.name.equals("base.apk", ignoreCase = true) }
        if (baseIndex < 0) return
        val file = staged.getOrNull(baseIndex)?.takeIf(File::isFile) ?: return
        val isSelfUpdate = request.packageName == context.packageName
        val info = readArchivePackageInfo(file.path, includeSignatures = isSelfUpdate)
            ?: throw InstallPipelineException(
                InstallFailureCode.INTEGRITY,
                "Downloaded base APK cannot be parsed",
            )
        val actualVersion = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        if (info.packageName != request.packageName) {
            throw InstallPipelineException(
                InstallFailureCode.INTEGRITY,
                "Downloaded package mismatch: expected ${request.packageName}, got ${info.packageName}",
            )
        }
        if (isSelfUpdate) {
            val expectedSigners = readInstalledSignerDigests(context.packageName)
            val archiveSigners = extractSignerDigests(info)
            if (expectedSigners.isEmpty() || archiveSigners.isEmpty() || archiveSigners != expectedSigners) {
                throw InstallPipelineException(
                    InstallFailureCode.INTEGRITY,
                    "Self-update APK signature does not match current app",
                )
            }
        }
        if (request.versionCode > 0L) {
            val strictVersionMatch = isSelfUpdate || request.marketSource == AppSource.GOOGLE
            val versionInvalid = if (strictVersionMatch) {
                actualVersion != request.versionCode
            } else {
                // 第三方市场 CDN 偶发比接口元信息略新，仅拦截降级/过期包，避免误杀正常可装新版
                actualVersion < request.versionCode
            }
            if (versionInvalid) {
                throw InstallPipelineException(
                    InstallFailureCode.INTEGRITY,
                    "Downloaded version mismatch: expected ${request.versionCode}, got $actualVersion",
                )
            }
        }
    }

    private fun readArchivePackageInfo(path: String, includeSignatures: Boolean): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val flags = if (includeSignatures) PackageManager.GET_SIGNING_CERTIFICATES.toLong() else 0L
            context.packageManager.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(flags))
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val flags = if (includeSignatures) PackageManager.GET_SIGNING_CERTIFICATES else 0
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(path, flags)
        } else {
            @Suppress("DEPRECATION")
            val flags = if (includeSignatures) PackageManager.GET_SIGNATURES else 0
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(path, flags)
        }
    }

    private fun readInstalledSignerDigests(packageName: String): Set<String> {
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            }
        }.getOrNull() ?: return emptySet()
        return extractSignerDigests(info)
    }

    private fun extractSignerDigests(info: PackageInfo): Set<String> {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        } ?: return emptySet()
        val digest = MessageDigest.getInstance("SHA-256")
        return raw.map { sig ->
            digest.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    fun clear(taskId: String) = staging.clear(taskId)

    private companion object {
        const val PROGRESS_STEP_BYTES = 1024L * 1024L
    }
}
