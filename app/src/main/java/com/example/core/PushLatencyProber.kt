package com.example.core

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class LatencyProbeResult(
    val reachable: Boolean,
    val latencyMs: Long?,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Measures real TCP handshake latency to Google's FCM/MCS endpoint (mtalk.google.com:5228).
 */
object PushLatencyProber {

    const val HOST = "mtalk.google.com"
    const val PORT = 5228
    const val DEFAULT_TIMEOUT_MS = 2_500

    suspend fun probeMtalk5228(timeoutMs: Int = DEFAULT_TIMEOUT_MS): LatencyProbeResult =
        withContext(Dispatchers.IO) {
            val socket = Socket()
            val startElapsed = SystemClock.elapsedRealtime()
            try {
                socket.connect(InetSocketAddress(HOST, PORT), timeoutMs)
                val elapsedMs = (SystemClock.elapsedRealtime() - startElapsed).coerceAtLeast(1L)
                if (socket.isConnected) {
                    LatencyProbeResult(
                        reachable = true,
                        latencyMs = elapsedMs,
                        timestampMs = System.currentTimeMillis()
                    )
                } else {
                    LatencyProbeResult(
                        reachable = false,
                        latencyMs = null,
                        timestampMs = System.currentTimeMillis()
                    )
                }
            } catch (_: Throwable) {
                LatencyProbeResult(
                    reachable = false,
                    latencyMs = null,
                    timestampMs = System.currentTimeMillis()
                )
            } finally {
                runCatching { socket.close() }
            }
        }
}
