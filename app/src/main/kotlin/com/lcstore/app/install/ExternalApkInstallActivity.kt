package com.lcstore.app.install

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.theme.EmeraldMint
import com.lcstore.app.ui.theme.LCStoreTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class ParsedApkInfo(
    val file: File,
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val installedVersionName: String?,
    val targetSdk: Int,
    val minSdk: Int,
    val sizeBytes: Long,
)

/**
 * Built-in InstallerX-Revived inspired Activity for installing external APK files
 * when LC Store takes over as the system package installer.
 */
class ExternalApkInstallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val uri = intent?.data
        setContent {
            LCStoreTheme {
                ExternalInstallerSheet(
                    uri = uri,
                    onClose = { finish() },
                    onParseApk = { parseUriToTempApk(it) },
                    onFallbackStandardInstall = { file -> launchStandardApkInstall(file) },
                )
            }
        }
    }

    private suspend fun parseUriToTempApk(uri: Uri): ParsedApkInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val stagingDir = File(cacheDir, "external_apk").apply { mkdirs() }
            val tempFile = File(stagingDir, "incoming_${System.currentTimeMillis()}.apk")
            contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null

            val pm = packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(tempFile.absolutePath, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(tempFile.absolutePath, 0)
            } ?: return@withContext null

            info.applicationInfo?.let {
                it.sourceDir = tempFile.absolutePath
                it.publicSourceDir = tempFile.absolutePath
            }
            val label = info.applicationInfo?.loadLabel(pm)?.toString().orEmpty().ifBlank { info.packageName }
            val installedVer = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(info.packageName, PackageManager.PackageInfoFlags.of(0)).versionName
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(info.packageName, 0).versionName
                }
            }.getOrNull()
            val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            ParsedApkInfo(
                file = tempFile,
                appName = label,
                packageName = info.packageName,
                versionName = info.versionName.orEmpty().ifBlank { "未知" },
                versionCode = vCode,
                installedVersionName = installedVer,
                targetSdk = info.applicationInfo?.targetSdkVersion ?: 0,
                minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) info.applicationInfo?.minSdkVersion ?: 0 else 0,
                sizeBytes = tempFile.length(),
            )
        }.getOrNull()
    }

    private fun launchStandardApkInstall(file: File) {
        val contentUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(intent) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExternalInstallerSheet(
    uri: Uri?,
    onClose: () -> Unit,
    onParseApk: suspend (Uri) -> ParsedApkInfo?,
    onFallbackStandardInstall: (File) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var parsed by remember { mutableStateOf<ParsedApkInfo?>(null) }
    var isParsing by remember { mutableStateOf(true) }
    var isInstalling by remember { mutableStateOf(false) }
    var installSuccess by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var allowDowngrade by remember { mutableStateOf(false) }
    var bypassLowSdk by remember { mutableStateOf(true) }
    var grantPermissions by remember { mutableStateOf(false) }

    LaunchedEffect(uri) {
        if (uri == null) {
            isParsing = false
            statusMessage = "无效的 APK 文件链接"
            return@LaunchedEffect
        }
        parsed = onParseApk(uri)
        isParsing = false
        if (parsed == null) statusMessage = "无法解析该 APK 安装包"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.InstallMobile, null, tint = MaterialTheme.colorScheme.primary)
                        Text("LC Store 增强安装器", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭")
                    }
                }

                when {
                    isParsing -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("正在解析 APK 安装包信息…")
                        }
                    }

                    parsed == null -> {
                        Text(statusMessage ?: "解析失败", color = MaterialTheme.colorScheme.error)
                        Button(onClick = onClose, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                            Text("关闭")
                        }
                    }

                    installSuccess -> {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldMint, modifier = Modifier.size(44.dp))
                            Text("${parsed!!.appName} 安装完成", style = MaterialTheme.typography.titleLarge)
                            Button(onClick = onClose, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                                Text("完成")
                            }
                        }
                    }

                    else -> {
                        val apk = parsed!!
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(apk.appName, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(apk.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val verText = if (apk.installedVersionName != null) {
                                "更新：v${apk.installedVersionName} → v${apk.versionName} (${apk.versionCode})"
                            } else {
                                "全新安装：v${apk.versionName} (${apk.versionCode})"
                            }
                            Text(verText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "体积 ${FormatUtils.formatSize(apk.sizeBytes)} · Target SDK ${apk.targetSdk} · Min SDK ${apk.minSdk}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // InstallerX-Revived inspired install flags
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = allowDowngrade,
                                onClick = { allowDowngrade = !allowDowngrade },
                                label = { Text("允许降级 (-d)", style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(999.dp),
                            )
                            FilterChip(
                                selected = bypassLowSdk,
                                onClick = { bypassLowSdk = !bypassLowSdk },
                                label = { Text("绕过低 SDK 限制", style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(999.dp),
                            )
                            FilterChip(
                                selected = grantPermissions,
                                onClick = { grantPermissions = !grantPermissions },
                                label = { Text("自动授予权限 (-g)", style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(999.dp),
                            )
                        }

                        statusMessage?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onFallbackStandardInstall(apk.file) },
                                enabled = !isInstalling,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("标准安装", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    isInstalling = true
                                    statusMessage = null
                                    scope.launch {
                                        val res = SystemInstallerTakeover.installApkWithRoot(
                                            apkFile = apk.file,
                                            allowDowngrade = allowDowngrade,
                                            bypassLowTargetSdk = bypassLowSdk,
                                            grantAllPermissions = grantPermissions,
                                        )
                                        isInstalling = false
                                        res.onSuccess {
                                            installSuccess = true
                                            runCatching { apk.file.delete() }
                                        }.onFailure { err ->
                                            statusMessage = err.message ?: "Root 安装失败，可尝试左侧「标准安装」"
                                        }
                                    }
                                },
                                enabled = !isInstalling,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1.4f),
                            ) {
                                if (isInstalling) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(if (isInstalling) "静默安装中…" else "Root 增强安装", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
