package com.lcstore.app.data.repository

import com.lcstore.app.data.platform.withProxySource
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.repository.ChannelHealthLevel
import com.lcstore.app.domain.repository.ChannelHealthRepository
import com.lcstore.app.domain.repository.ChannelHealthStatus
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

internal class ChannelHealthRepositoryImpl(
    private val http: HttpClient,
) : ChannelHealthRepository {

    private val _states = MutableStateFlow<Map<AppSource, ChannelHealthStatus>>(emptyMap())
    override val states: StateFlow<Map<AppSource, ChannelHealthStatus>> = _states.asStateFlow()

    private val _isProbing = MutableStateFlow(false)
    override val isProbing: StateFlow<Boolean> = _isProbing.asStateFlow()

    override fun statusOf(source: AppSource): ChannelHealthStatus =
        _states.value[source] ?: ChannelHealthStatus(source = source)

    override fun recordSuccess(source: AppSource, latencyMs: Long) {
        val now = System.currentTimeMillis()
        val level = if (latencyMs > SLOW_THRESHOLD_MS) ChannelHealthLevel.SLOW else ChannelHealthLevel.HEALTHY
        _states.update { map ->
            map + (
                source to ChannelHealthStatus(
                    source = source,
                    level = level,
                    lastLatencyMs = latencyMs,
                    consecutiveFailures = 0,
                    lastError = null,
                    lastCheckedAtMs = now,
                    cooldownUntilMs = 0L,
                )
            )
        }
    }

    override fun recordFailure(source: AppSource, error: Throwable) {
        val now = System.currentTimeMillis()
        val prev = statusOf(source)
        val failures = prev.consecutiveFailures + 1
        val classified = classifyFailure(error, failures)
        val cooldown = if (classified.first == ChannelHealthLevel.CIRCUIT_OPEN) {
            now + CIRCUIT_COOLDOWN_MS
        } else {
            0L
        }
        _states.update { map ->
            map + (
                source to ChannelHealthStatus(
                    source = source,
                    level = classified.first,
                    lastLatencyMs = prev.lastLatencyMs,
                    consecutiveFailures = failures,
                    lastError = classified.second,
                    lastCheckedAtMs = now,
                    cooldownUntilMs = cooldown,
                )
            )
        }
    }

    override fun resetCircuit(source: AppSource) {
        _states.update { map ->
            map + (source to ChannelHealthStatus(source = source))
        }
    }

    override fun resetAllCircuits() {
        _states.value = emptyMap()
    }

    override suspend fun probeSource(source: AppSource): ChannelHealthStatus = withContext(Dispatchers.IO) {
        val probeUrl = PROBE_URLS[source] ?: return@withContext statusOf(source)
        val start = System.currentTimeMillis()
        try {
            val statusCode = withTimeout(PROBE_TIMEOUT_MS) {
                withProxySource(source) {
                    val response = try {
                        http.head(probeUrl) {
                            header(HttpHeaders.UserAgent, PROBE_USER_AGENT)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        http.get(probeUrl) {
                            header(HttpHeaders.UserAgent, PROBE_USER_AGENT)
                        }
                    }
                    response.status.value
                }
            }
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            when {
                statusCode == 429 -> {
                    recordFailure(source, IllegalStateException("HTTP 429 请求限流"))
                }
                statusCode == 403 && source == AppSource.GITHUB -> {
                    recordFailure(source, IllegalStateException("HTTP 403 GitHub 匿名限流"))
                }
                statusCode in 200..499 -> {
                    recordSuccess(source, elapsed)
                }
                else -> {
                    recordFailure(source, IllegalStateException("HTTP $statusCode 服务端异常"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            recordFailure(source, e)
        }
        statusOf(source)
    }

    override suspend fun probeSources(sources: List<AppSource>): Map<AppSource, ChannelHealthStatus> {
        if (sources.isEmpty()) return _states.value
        _isProbing.value = true
        return try {
            val gate = Semaphore(MAX_CONCURRENT_PROBES)
            coroutineScope {
                sources.map { source ->
                    async {
                        gate.withPermit { probeSource(source) }
                    }
                }.awaitAll()
            }
            _states.value
        } finally {
            _isProbing.value = false
        }
    }

    private fun classifyFailure(error: Throwable, failures: Int): Pair<ChannelHealthLevel, String> {
        val msg = error.message.orEmpty()
        return when {
            msg.contains("429", ignoreCase = true) ||
                msg.contains("rate", ignoreCase = true) ||
                msg.contains("限流") ||
                msg.contains("上限") ->
                ChannelHealthLevel.RATE_LIMITED to "接口限流，建议登录或稍后重试"

            msg.contains("challenge", ignoreCase = true) ||
                msg.contains("Cloudflare", ignoreCase = true) ->
                ChannelHealthLevel.DEGRADED to "触发网站风控验证，建议切换源"

            error is SocketTimeoutException ||
                error is ConnectException ||
                error is UnknownHostException ||
                error is SSLHandshakeException ||
                msg.contains("timeout", ignoreCase = true) ||
                msg.contains("timed out", ignoreCase = true) ||
                msg.contains("reset", ignoreCase = true) -> {
                if (failures >= CIRCUIT_FAILURE_THRESHOLD) {
                    ChannelHealthLevel.CIRCUIT_OPEN to "连续连接超时，已暂时熔断（可配置代理或重测）"
                } else {
                    ChannelHealthLevel.NEEDS_PROXY to "连接超时或不可达，海外源建议开启代理"
                }
            }

            failures >= CIRCUIT_FAILURE_THRESHOLD ->
                ChannelHealthLevel.CIRCUIT_OPEN to (msg.ifBlank { "连续请求失败，已暂时熔断" })

            else ->
                ChannelHealthLevel.DEGRADED to (msg.ifBlank { "请求异常" })
        }
    }

    private companion object {
        const val SLOW_THRESHOLD_MS = 2_500L
        const val PROBE_TIMEOUT_MS = 6_000L
        const val CIRCUIT_FAILURE_THRESHOLD = 3
        const val CIRCUIT_COOLDOWN_MS = 3 * 60 * 1000L
        const val MAX_CONCURRENT_PROBES = 6
        const val PROBE_USER_AGENT = "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36"

        val PROBE_URLS: Map<AppSource, String> = mapOf(
            AppSource.XIAOMI to "https://app.mi.com/",
            AppSource.VIVO to "https://h5.appstore.vivo.com.cn/",
            AppSource.OPPO to "https://storedl.nearme.com.cn/",
            AppSource.HUAWEI to "https://hispace.hicloud.com/",
            AppSource.HONOR to "https://hihonorcloud.com/",
            AppSource.SAMSUNG to "https://galaxystore.samsung.com/",
            AppSource.WANDOUJIA to "https://www.wandoujia.com/",
            AppSource.COOLAPK to "https://api2.coolapk.com/",
            AppSource.TENCENT to "https://sj.qq.com/",
            AppSource.APPCHINA to "https://www.appchina.com/",
            AppSource.X360 to "https://m.app.so.com/",
            AppSource.SHOUDJI to "https://www.shouji.com.cn/",
            AppSource.HAIS to "https://apk.hais.pw/",
            AppSource.GITHUB to "https://api.github.com/rate_limit",
            AppSource.GITLAB to "https://gitlab.com/api/v4/version",
            AppSource.FDROID to "https://f-droid.org/",
            AppSource.IZZYONDROID to "https://apt.izzysoft.de/fdroid/",
            AppSource.FDROID_TUNA to "https://mirrors.tuna.tsinghua.edu.cn/fdroid/",
            AppSource.CODEBERG to "https://codeberg.org/api/v1/version",
            AppSource.GITEE to "https://gitee.com/",
            AppSource.LSPOSED to "https://modules.lsposed.org/modules.json",
            AppSource.GOOGLE to "https://play.google.com/",
            AppSource.UPTODOWN to "https://en.uptodown.com/android",
            AppSource.APTOIDE to "https://ws75.aptoide.com/",
            AppSource.APKPURE to "https://apkpure.com/",
            AppSource.TAPTAP to "https://www.taptap.cn/",
            AppSource.KUAIBAO to "https://www.3839.com/",
            AppSource.BOX7723 to "https://www.7723.cn/",
            AppSource.GAME4399 to "https://www.4399.cn/",
            AppSource.HULUXIA to "https://www.huluxia.com/",
            AppSource.CCPLAY to "https://www.ccplay.cc/",
            AppSource.GHZS to "https://www.ghzs.com/",
        )
    }
}
