package com.lcstore.app.install

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/**
 * Built-in InstallerX-Revived inspired system installer takeover & privileged Root installer.
 * Supports:
 * - Scoped LC Store-only mode vs System-wide APK installer takeover (Root)
 * - Safe OEM installer disable/restore with persisted rollback
 * - Privileged pm install flags (-r, -d, --bypass-low-target-sdk-block, -g)
 */
object SystemInstallerTakeover {
    private const val PREFS_NAME = "lcstore_ui_prefs"
    private const val KEY_SYSTEM_TAKEOVER = "system_installer_takeover"
    private const val KEY_DISABLED_OEM_PKG = "disabled_oem_installer_pkg"

    private val oemInstallerPackages = listOf(
        "com.miui.packageinstaller",
        "com.oplus.appdetail",
        "com.vivo.appfilter",
        "com.samsung.android.packageinstaller",
    )

    fun isSystemTakeoverActive(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SYSTEM_TAKEOVER, false)

    fun setExternalActivityEnabled(context: Context, enabled: Boolean) {
        val component = ComponentName(context, ExternalApkInstallActivity::class.java)
        val state = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        runCatching {
            context.packageManager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
        }
    }

    suspend fun enableSystemTakeoverWithRoot(context: Context): Result<String> = withContext(Dispatchers.IO) {
        val hasRoot = runSu("id").let { it.first == 0 && it.second.contains("uid=0") }
        if (!hasRoot) {
            return@withContext Result.failure(IllegalStateException("未获取到 Root 权限，无法接管系统安装器"))
        }

        setExternalActivityEnabled(context, true)

        // Optionally disable OEM wrapper installer (never disable AOSP core if it's the only one)
        val installedOem = oemInstallerPackages.firstOrNull { pkg ->
            runCatching { context.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)
        }
        if (installedOem != null) {
            val (code, _) = runSu("pm disable-user --user 0 $installedOem")
            if (code == 0) {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_DISABLED_OEM_PKG, installedOem)
                    .apply()
            }
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SYSTEM_TAKEOVER, true)
            .apply()

        val msg = if (installedOem != null) {
            "已接管系统安装器（已停用 $installedOem，可随时在设置中一键恢复）"
        } else {
            "已启用 LC Store 外部 APK 接管（点击任意 APK 即可选择 LC Store 增强安装器）"
        }
        Result.success(msg)
    }

    suspend fun restoreSystemInstaller(context: Context): Result<String> = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val disabledOem = prefs.getString(KEY_DISABLED_OEM_PKG, null)
        if (!disabledOem.isNullOrBlank()) {
            runSu("pm enable $disabledOem")
        }
        setExternalActivityEnabled(context, false)
        prefs.edit()
            .putBoolean(KEY_SYSTEM_TAKEOVER, false)
            .remove(KEY_DISABLED_OEM_PKG)
            .apply()
        Result.success("已恢复系统原版安装器")
    }

    suspend fun installApkWithRoot(
        apkFile: File,
        allowDowngrade: Boolean,
        bypassLowTargetSdk: Boolean,
        grantAllPermissions: Boolean,
    ): Result<String> = withContext(Dispatchers.IO) {
        val flags = buildList {
            add("-r")
            if (allowDowngrade) add("-d")
            if (bypassLowTargetSdk) add("--bypass-low-target-sdk-block")
            if (grantAllPermissions) add("-g")
        }.joinToString(" ")
        val size = apkFile.length()
        val escapedPath = apkFile.absolutePath.replace("'", "'\\''")
        val cmd = "pm install $flags -S $size < '$escapedPath'"
        val (code, output) = runSu(cmd, timeoutMs = 90_000L)
        if (code == 0 && output.contains("Success", ignoreCase = true)) {
            Result.success("安装成功")
        } else {
            Result.failure(IllegalStateException(output.trim().ifBlank { "Root 安装失败（退出码 $code）" }))
        }
    }

    private suspend fun runSu(command: String, timeoutMs: Long = 5000L): Pair<Int, String> =
        withTimeoutOrNull(timeoutMs) {
            runCatching {
                val proc = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
                val out = proc.inputStream.bufferedReader().use { it.readText() }
                proc.waitFor() to out
            }.getOrElse { -1 to (it.message ?: "su failed") }
        } ?: (-1 to "执行超时")
}
