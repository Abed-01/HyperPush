package com.example.core

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

data class LatencyProbeResult(
    val reachable: Boolean,
    val latencyMs: Long?,
    val port: Int = PushLatencyProber.DEFAULT_PORT,
    val timestampMs: Long = System.currentTimeMillis()
)

typealias ProbeResult = LatencyProbeResult

/**
 * Measures real TCP handshake latency to Google's official FCM/MCS endpoints with Dual-Stack
 * IPv4-first priority and silent IPv6 port 5228 fallback (plus official fallback ports
 * 5228 -> 5229 -> 5230 -> 443) so both IPv6-broken ISPs and IPv6-only / NAT64 5G carriers
 * never trigger false "Offline · 5228" or "5228 BLOCK" states.
 */
object PushLatencyProber {

    const val HOST_IPV4 = "mtalk4.google.com"
    const val HOST = "mtalk.google.com"
    const val DEFAULT_PORT = 5228
    const val PORT = DEFAULT_PORT
    const val DEFAULT_TIMEOUT_MS = 1_200
    private const val TOTAL_PROBE_BUDGET_MS = 5_500L
    private const val IPV6_RESERVED_BUDGET_MS = 1_800L

    val FCM_PORTS: List<Int> = listOf(5228, 5229, 5230, 443)

    suspend fun probeMtalk5228(timeoutMs: Int = DEFAULT_TIMEOUT_MS): LatencyProbeResult =
        withContext(Dispatchers.IO) {
            val deadlineElapsedMs = SystemClock.elapsedRealtime() + TOTAL_PROBE_BUDGET_MS

            withTimeoutOrNull(TOTAL_PROBE_BUDGET_MS) {
                val candidates = resolveCandidateAddresses()
                if (candidates.isEmpty()) {
                    // Direct hostname fallback if DNS lookup threw before connect
                    for (port in FCM_PORTS) {
                        val remainingMs = (deadlineElapsedMs - SystemClock.elapsedRealtime()).toInt()
                        if (remainingMs <= 50) break
                        val effectiveTimeout = minOf(timeoutMs, remainingMs)
                        val elapsed = tryTcpConnect(InetSocketAddress(HOST, port), effectiveTimeout)
                        if (elapsed != null) {
                            return@withTimeoutOrNull LatencyProbeResult(
                                reachable = true,
                                latencyMs = elapsed,
                                port = port,
                                timestampMs = System.currentTimeMillis()
                            )
                        }
                    }
                    return@withTimeoutOrNull LatencyProbeResult(
                        reachable = false,
                        latencyMs = null,
                        port = DEFAULT_PORT,
                        timestampMs = System.currentTimeMillis()
                    )
                }

                val ipv4Candidates = candidates.filterIsInstance<Inet4Address>()
                val ipv6Candidates = candidates.filterIsInstance<Inet6Address>()

                // Phase 1: Try IPv4 endpoints first (reserving budget for IPv6 fallback if IPv6 exists)
                if (ipv4Candidates.isNotEmpty()) {
                    val ipv4DeadlineMs = if (ipv6Candidates.isNotEmpty()) {
                        deadlineElapsedMs - IPV6_RESERVED_BUDGET_MS
                    } else {
                        deadlineElapsedMs
                    }
                    for (port in FCM_PORTS) {
                        for (address in ipv4Candidates) {
                            val remainingMs = (ipv4DeadlineMs - SystemClock.elapsedRealtime()).toInt()
                            if (remainingMs <= 50) break
                            val effectiveTimeout = minOf(timeoutMs, remainingMs)
                            val elapsed = tryTcpConnect(InetSocketAddress(address, port), effectiveTimeout)
                            if (elapsed != null) {
                                return@withTimeoutOrNull LatencyProbeResult(
                                    reachable = true,
                                    latencyMs = elapsed,
                                    port = port,
                                    timestampMs = System.currentTimeMillis()
                                )
                            }
                        }
                        if (SystemClock.elapsedRealtime() >= ipv4DeadlineMs - 50) break
                    }
                }

                // Phase 2: All IPv4 attempts failed/timed out — silently fall back to IPv6 on port 5228 first
                if (ipv6Candidates.isNotEmpty()) {
                    for (port in FCM_PORTS) {
                        for (address in ipv6Candidates) {
                            val remainingMs = (deadlineElapsedMs - SystemClock.elapsedRealtime()).toInt()
                            if (remainingMs <= 50) break
                            val effectiveTimeout = minOf(timeoutMs, remainingMs)
                            val elapsed = tryTcpConnect(InetSocketAddress(address, port), effectiveTimeout)
                            if (elapsed != null) {
                                return@withTimeoutOrNull LatencyProbeResult(
                                    reachable = true,
                                    latencyMs = elapsed,
                                    port = port,
                                    timestampMs = System.currentTimeMillis()
                                )
                            }
                        }
                        if (SystemClock.elapsedRealtime() >= deadlineElapsedMs - 50) break
                    }
                }

                LatencyProbeResult(
                    reachable = false,
                    latencyMs = null,
                    port = DEFAULT_PORT,
                    timestampMs = System.currentTimeMillis()
                )
            } ?: LatencyProbeResult(
                reachable = false,
                latencyMs = null,
                port = DEFAULT_PORT,
                timestampMs = System.currentTimeMillis()
            )
        }

    private fun resolveCandidateAddresses(): List<InetAddress> {
        val seenHosts = LinkedHashSet<String>()
        val ipv4 = mutableListOf<Inet4Address>()
        val ipv6 = mutableListOf<Inet6Address>()

        fun collect(host: String) {
            val resolved = runCatching { InetAddress.getAllByName(host) }.getOrNull() ?: return
            for (addr in resolved) {
                val key = addr.hostAddress ?: continue
                if (!seenHosts.add(key)) continue
                when (addr) {
                    is Inet4Address -> ipv4.add(addr)
                    is Inet6Address -> ipv6.add(addr)
                }
            }
        }

        // Resolve IPv4-priority mtalk4.google.com first, then dual-stack mtalk.google.com
        collect(HOST_IPV4)
        collect(HOST)

        // Keep probe snappy: up to 2 IPv4 endpoints first, followed by up to 2 IPv6 endpoints
        val prioritized = mutableListOf<InetAddress>()
        prioritized.addAll(ipv4.take(2))
        prioritized.addAll(ipv6.take(2))
        return prioritized
    }

    private fun tryTcpConnect(endpoint: InetSocketAddress, timeoutMs: Int): Long? {
        val socket = Socket()
        val startElapsed = SystemClock.elapsedRealtime()
        return try {
            socket.connect(endpoint, timeoutMs)
            if (socket.isConnected) {
                (SystemClock.elapsedRealtime() - startElapsed).coerceAtLeast(1L)
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { socket.close() }
        }
    }
}
