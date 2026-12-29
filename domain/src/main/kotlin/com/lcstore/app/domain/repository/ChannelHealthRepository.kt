package com.lcstore.app.domain.repository

import com.lcstore.app.domain.model.market.AppSource
import kotlinx.coroutines.flow.StateFlow

enum class ChannelHealthLevel {
    UNKNOWN,
    HEALTHY,
    SLOW,
    NEEDS_PROXY,
    RATE_LIMITED,
    DEGRADED,
    CIRCUIT_OPEN,
}

data class ChannelHealthStatus(
    val source: AppSource,
    val level: ChannelHealthLevel = ChannelHealthLevel.UNKNOWN,
    val lastLatencyMs: Long = 0L,
    val consecutiveFailures: Int = 0,
    val lastError: String? = null,
    val lastCheckedAtMs: Long = 0L,
    val cooldownUntilMs: Long = 0L,
) {
    fun isCircuitOpen(nowMs: Long = System.currentTimeMillis()): Boolean =
        level == ChannelHealthLevel.CIRCUIT_OPEN && cooldownUntilMs > nowMs
}

interface ChannelHealthRepository {
    val states: StateFlow<Map<AppSource, ChannelHealthStatus>>
    val isProbing: StateFlow<Boolean>

    fun statusOf(source: AppSource): ChannelHealthStatus
    fun recordSuccess(source: AppSource, latencyMs: Long)
    fun recordFailure(source: AppSource, error: Throwable)
    fun resetCircuit(source: AppSource)
    fun resetAllCircuits()
    suspend fun probeSource(source: AppSource): ChannelHealthStatus
    suspend fun probeSources(sources: List<AppSource>): Map<AppSource, ChannelHealthStatus>
}
