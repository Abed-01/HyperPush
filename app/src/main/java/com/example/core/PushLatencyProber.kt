package com.example.core

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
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
 * Measures real TCP handshake latency to Google's official FCM/MCS endpoints with IPv4 priority
 * and official fallback ports (5228 -> 5229 -> 5230 -> 443) so IPv6-broken carriers/ISPs never
 * trigger false "Offline · 5228" or "5228 BLOCK" states.
 */
object PushLatencyProber {

    const val HOST_IPV4 = "mtalk4.google.com"
    const val HOST = "mtalk.google.com"
    const val DEFAULT_PORT = 5228
    const val PORT = DEFAULT_PORT
    const val DEFAULT_TIMEOUT_MS = 2_200

    val FCM_PORTS: List<Int> = listOf(5228, 5229, 5230, 443)

    suspend fun probeMtalk5228(timeoutMs: Int = DEFAULT_TIMEOUT_MS): LatencyProbeResult =
        withContext(Dispatchers.IO) {
            val candidates = resolveCandidateAddresses()
            if (candidates.isEmpty()) {
                // Direct hostname fallback if DNS lookup threw before connect
                for (port in FCM_PORTS) {
                    val elapsed = tryTcpConnect(InetSocketAddress(HOST, port), timeoutMs)
                    if (elapsed != null) {
                        return@withContext LatencyProbeResult(
                            reachable = true,
                            latencyMs = elapsed,
                            port = port,
                            timestampMs = System.currentTimeMillis()
                        )
                    }
                }
                return@withContext LatencyProbeResult(
                    reachable = false,
                    latencyMs = null,
                    port = DEFAULT_PORT,
                    timestampMs = System.currentTimeMillis()
                )
            }

            // Try each official FCM port in priority order using IPv4-first candidate addresses
            for (port in FCM_PORTS) {
                for (address in candidates) {
                    val elapsed = tryTcpConnect(InetSocketAddress(address, port), timeoutMs)
                    if (elapsed != null) {
                        return@withContext LatencyProbeResult(
                            reachable = true,
                            latencyMs = elapsed,
                            port = port,
                            timestampMs = System.currentTimeMillis()
                        )
                    }
                }
            }

            LatencyProbeResult(
                reachable = false,
                latencyMs = null,
                port = DEFAULT_PORT,
                timestampMs = System.currentTimeMillis()
            )
        }

    private fun resolveCandidateAddresses(): List<InetAddress> {
        val seenHosts = LinkedHashSet<String>()
        val ipv4 = mutableListOf<InetAddress>()
        val other = mutableListOf<InetAddress>()

        fun collect(host: String) {
            val resolved = runCatching { InetAddress.getAllByName(host) }.getOrNull() ?: return
            for (addr in resolved) {
                val key = addr.hostAddress ?: continue
                if (!seenHosts.add(key)) continue
                if (addr is Inet4Address) {
                    ipv4.add(addr)
                } else {
                    other.add(addr)
                }
            }
        }

        // Resolve IPv4-only mtalk4.google.com first, then mtalk.google.com
        collect(HOST_IPV4)
        collect(HOST)

        // Keep probe snappy: up to 2 IPv4 endpoints first, then at most 1 non-IPv4 fallback
        val prioritized = mutableListOf<InetAddress>()
        prioritized.addAll(ipv4.take(2))
        if (other.isNotEmpty()) {
            prioritized.add(other.first())
        }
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
