package com.lcstore.app.install

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.rosan.dhizuku.api.Dhizuku
import com.lcstore.app.domain.model.installer.InstallerMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

sealed interface InstallerCheckResult {
    data object Ready : InstallerCheckResult
    data object NeedsUnknownSources : InstallerCheckResult
    data object NeedsShizukuGrant : InstallerCheckResult
    data class Unavailable(val title: String, val reason: String) : InstallerCheckResult
}

object InstallerPermissionChecker {

    suspend fun check(context: Context, mode: InstallerMode): InstallerCheckResult = when (mode) {
        InstallerMode.STANDARD -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                InstallerCheckResult.NeedsUnknownSources
            } else {
                InstallerCheckResult.Ready
            }
        }

        InstallerMode.SHIZUKU -> {
            val running = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
            if (!running) {
                InstallerCheckResult.Unavailable(
                    title = "Shizuku 服务未运行",
                    reason = "未检测到正在运行的 Shizuku 服务。请先安装并启动 Shizuku（通过无线调试或 Root 激活），然后再切换为 Shizuku 静默安装。",
                )
            } else {
                val granted = runCatching {
                    Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                }.getOrDefault(false)
                if (granted) {
                    InstallerCheckResult.Ready
                } else {
                    InstallerCheckResult.NeedsShizukuGrant
                }
            }
        }

        InstallerMode.DHIZUKU -> {
            val installed = isPackageInstalled(context, "com.rosan.dhizuku")
            if (!installed) {
                InstallerCheckResult.Unavailable(
                    title = "未安装 Dhizuku",
                    reason = "当前设备未安装 Dhizuku 应用。请先安装并激活 Dhizuku 设备所有者权限后再切换此模式。",
                )
            } else {
                val active = withContext(Dispatchers.IO) {
                    runCatching {
                        Dhizuku.init(context.applicationContext) &&
                            Dhizuku.getOwnerPackageName().isNotBlank()
                    }.getOrDefault(false)
                }
                if (active) {
                    InstallerCheckResult.Ready
                } else {
                    InstallerCheckResult.Unavailable(
                        title = "Dhizuku 未激活",
                        reason = "已安装 Dhizuku，但未检测到设备所有者/资料所有者服务。请先在 Dhizuku 中完成激活，再切换此模式。",
                    )
                }
            }
        }

        InstallerMode.ROOT -> {
            val hasRoot = checkRootAccess()
            if (hasRoot) {
                InstallerCheckResult.Ready
            } else {
                InstallerCheckResult.Unavailable(
                    title = "未检测到 Root 权限",
                    reason = "尝试调用 su 失败或被权限管理器拒绝。请确认设备已获取 Root（Magisk / KernelSU / APatch）并已对 LC Store 放行超级用户授权。",
                )
            }
        }

        InstallerMode.THIRD_PARTY -> InstallerCheckResult.Ready
    }

    fun requestShizukuPermission(requestCode: Int = 2026) {
        runCatching {
            if (Shizuku.pingBinder() && !Shizuku.isPreV11()) {
                Shizuku.requestPermission(requestCode)
            }
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)

    private suspend fun checkRootAccess(): Boolean = withContext(Dispatchers.IO) {
        val process = runCatching {
            ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
        }.getOrNull() ?: return@withContext false
        try {
            val output = CompletableDeferred<String>()
            Thread({
                try {
                    val text = process.inputStream.bufferedReader().use { it.readText() }
                    output.complete(text)
                } catch (error: Throwable) {
                    output.completeExceptionally(error)
                }
            }, "lcstore-root-check").apply {
                isDaemon = true
                start()
            }
            val text = withTimeoutOrNull(ROOT_CHECK_TIMEOUT_MS) {
                try {
                    output.await()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Throwable) {
                    null
                }
            } ?: return@withContext false
            val exited = process.waitFor(ROOT_EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            exited && text.contains("uid=0")
        } finally {
            process.destroy()
        }
    }

    private const val ROOT_CHECK_TIMEOUT_MS = 3_000L
    private const val ROOT_EXIT_TIMEOUT_MS = 500L
}
